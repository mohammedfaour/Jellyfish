package View;

import Model.Board;
import Model.DoubleBlock;
import Model.Game;
import Model.HomeSquare;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.RollResult;
import View.board3d.Backdrop;
import View.board3d.Bake;
import View.board3d.People;
import View.board3d.PeopleLayer;
import View.board3d.Camera3D;
import View.board3d.DieThrow;
import View.board3d.MipTexture;
import View.board3d.PieceScenes;
import View.board3d.Sprite;
import View.board3d.TableScene;
import View.board3d.Warp;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

/**
 * The board as a real table (bonus): a lit wooden board on a wooden table, seen from the
 * side of the player whose turn it is. The camera turns smoothly to the next player, pieces
 * hop from square to square, dice are thrown and roll onto the table, captured pieces fly
 * back to their castle, and a piece that reaches home gets a tarboosh and its place number.
 * <p>
 * It draws the same game as {@link BoardView} (the same pieces, highlights, clicks and
 * explanations under the mouse) - only the picture is different. The player can switch
 * between this table and the flat board; the choice is kept in the settings file.
 * <p>
 * How it is fast enough: the light of the table and the board is worked out once (in the
 * background, the first time) and kept as pictures; every frame lays those pictures onto
 * the screen as seen by the camera, and draws the pieces and dice on top. See
 * {@link View.board3d}.
 */
public class Board3DView extends BoardView {

    private static final long serialVersionUID = 1L;
    static final String SETTING = "board3d";

    private static final double ELEVATION = 30;
    private static final double FOCAL = 2.3;
    /** Size of the board's light (it changes slowly) and of its picture (fine lines and letters). */
    private static final int BOARD_LIGHT = 1280;
    private static final int BOARD_PICTURE = 2560;
    private static final int TABLE_TEXTURE = 2048;
    private static final double SPRITE_SCALE = 700;
    private static final double EASY_CELL = 116.0 / 900.0;
    private static final double TURN_SECONDS = 1.4;
    private static final double HOP_SECONDS = 0.26;
    private static final int FOG = 0x030201;

    /** Linear colours of the pieces. */
    private static final Map<PlayerColor, double[]> PIECE_COLOURS = new EnumMap<>(PlayerColor.class);

    static {
        PIECE_COLOURS.put(PlayerColor.RED, new double[] {0.50, 0.035, 0.02});
        PIECE_COLOURS.put(PlayerColor.GREEN, new double[] {0.035, 0.22, 0.05});
        PIECE_COLOURS.put(PlayerColor.YELLOW, new double[] {0.72, 0.42, 0.02});
        PIECE_COLOURS.put(PlayerColor.BLUE, new double[] {0.02, 0.09, 0.38});
    }

    // ---- work kept between games (it does not depend on the game) ----
    private static final Map<String, Bake.BoardLight> LIGHTS = new ConcurrentHashMap<>();
    private static final Map<Integer, MipTexture> TABLES = new ConcurrentHashMap<>();
    private static final Map<String, Sprite> SPRITES = new ConcurrentHashMap<>();
    private static final Map<Integer, Backdrop> BACKDROPS = new ConcurrentHashMap<>();
    private static final ExecutorService PEOPLE_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "3D people");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "3D table");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private static final ExecutorService SPRITE_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "3D pieces");
        t.setDaemon(true);
        return t;
    });

    /** What the table needs for the game on the screen. */
    private static final class Prepared {
        final Game game;
        final String themeId;
        final TableScene scene;
        final MipTexture board;
        final MipTexture table;
        final Backdrop backdrop;
        final int themeIndex;

        Prepared(Game game, String themeId, TableScene scene, MipTexture board, MipTexture table, Backdrop backdrop,
                 int themeIndex) {
            this.game = game;
            this.themeId = themeId;
            this.scene = scene;
            this.board = board;
            this.table = table;
            this.backdrop = backdrop;
            this.themeIndex = themeIndex;
        }
    }

    /** Where a piece is drawn now, and where it is hopping to. */
    private static final class Shown {
        double x, y, lift, squash = 1;
        final ArrayDeque<double[]> path = new ArrayDeque<>();   // {x, y, arc, seconds, delay}
        double fromX, fromY, arc, seconds;
        long start = -1;
        long landed = -1;
        long fezStart = -1;
    }

    private final Path settingsFile;
    private boolean use3D;
    private volatile Prepared prepared;
    private volatile boolean preparing;
    private Predicate<Player> followed = player -> true;

    private double theta;
    private double turnFrom;
    private double turnTo;
    private long turnStart = -1;
    private Camera3D camera;
    private BufferedImage background;
    private double backgroundTheta = Double.NaN;
    private double backgroundZoom = Double.NaN;
    private boolean backgroundMoving;
    /** When the camera moves closer to a piece that has just finished (nanoseconds), or -1. */
    private long zoomStart = -1;

    private final Map<Piece, Shown> shown = new IdentityHashMap<>();
    private final Map<PlayerColor, List<Piece>> finishOrder = new EnumMap<>(PlayerColor.class);
    private final List<Piece> lastHighlighted = new ArrayList<>();
    private DieThrow die;
    private DieThrow boostDie;
    private long dieStart = -1;
    private BufferedImage dieSprite;
    private final Random random = new Random();
    private final Timer ticker = new Timer(16, e -> tick());
    private static final BufferedImage BLOB = blob();
    /** The controls over the table (bonus): players, time, help, settings, statistics, Roll. */
    final Hud3D hud = new Hud3D();
    private final Map<PlayerColor, int[]> captures = new EnumMap<>(PlayerColor.class);
    private final Map<PlayerColor, int[]> questions = new EnumMap<>(PlayerColor.class);

    /** A fixed clock for tests and films (nanoseconds), or -1 for the real time. */
    private long fixedClock = -1;

    private long clock() {
        return fixedClock >= 0 ? fixedClock : System.nanoTime();
    }

    /** Sets the clock (tests and films); -1 for the real time. */
    void setClock(long nanos) {
        fixedClock = nanos;
    }

    public Board3DView() {
        this(ThemeManager.get(), ThemeManager.defaultFile());
    }

    Board3DView(ThemeManager themes, Path settingsFile) {
        super(themes);
        this.settingsFile = settingsFile;
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean hand = use3D && isReady() && hud.over(e.getX(), e.getY());
                setCursor(java.awt.Cursor.getPredefinedCursor(hand ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        });
        Properties p = SettingsFile.load(settingsFile);
        use3D = Boolean.parseBoolean(p.getProperty(SETTING, "true").trim());
        themes.addListener(theme -> {
            prepared = null;     // the board's picture changes with the theme
            background = null;
        });
    }

    private java.util.function.BooleanSupplier canRoll = () -> false;

    /** @param check tells if a person may press Roll now (the button glows then) */
    void setCanRoll(java.util.function.BooleanSupplier check) {
        canRoll = check;
    }

    private boolean hudCanRoll() {
        return canRoll.getAsBoolean();
    }

    /** @return true if the table is shown in 3D, false for the flat board */
    public boolean isThreeD() {
        return use3D;
    }

    /** Switches between the 3D table and the flat board, and remembers the choice. */
    private Runnable viewListener = () -> { };

    /** @param listener told when the player switches between the 3D table and the flat board */
    void setViewListener(Runnable listener) {
        viewListener = listener;
    }

    public void setThreeD(boolean on) {
        use3D = on;
        viewListener.run();
        SettingsFile.save(settingsFile, SETTING, Boolean.toString(on));
        background = null;
        repaint();
    }

    /** @param check the players the camera turns to (people, not computers) */
    public void setFollowedPlayers(Predicate<Player> check) {
        followed = check == null ? p -> true : check;
    }

    /** @return true once the table is ready to be drawn in 3D for the current game */
    public boolean isReady() {
        Prepared p = prepared;
        return p != null && p.game == game;
    }

    @Override
    public void showGame(Game newGame) {
        super.showGame(newGame);
        shown.clear();
        peopleLayers.clear();
        peopleWanted.clear();
        finishOrder.clear();
        captures.clear();
        questions.clear();
        die = null;
        boostDie = null;
        dieSprite = null;
        background = null;
        for (Piece piece : pieces) {
            if (isFinished(piece)) {   // finished before this view saw the game
                finishOrder.computeIfAbsent(piece.getColor(), c -> new ArrayList<>()).add(piece);
            }
        }
        Player first = newGame.getCurrentPlayer();
        theta = thetaFor(first.getColor());
        turnStart = -1;
        prepared = null;
    }

    @Override
    boolean animatesMovesItself() {
        return use3D;
    }

    // ------------------------------------------------------------------ events

    @Override
    public void diceRolled(Game g, RollResult roll) {
        super.diceRolled(g, roll);
        if (!use3D) {
            return;
        }
        // the dice always land in front of the camera, where the player looks
        double side = turnStart >= 0 ? turnTo : theta;
        die = throwDie(side, roll.value(), false, 0);
        boostDie = roll.hasMultiplier() ? throwDie(side, roll.multiplierValue(), true, 1) : null;
        dieStart = clock();
        dieSprite = null;
        start();
    }

    /**
     * Throws a die from the right, along the table's edge in front of the board, so it rolls
     * and stops in the dice tray in front of the player ({@link Camera3D#DICE_TRAY}).
     *
     * @param side the side of the table the camera looks from (degrees)
     */
    private DieThrow throwDie(double side, int value, boolean second, int n) {
        double s = Math.sin(Math.toRadians(side)), c = Math.cos(Math.toRadians(side));
        double lx = 1.8 + random.nextDouble() * 0.2, ly = second ? 1.33 : 1.27;
        double vx = -1.6 - random.nextDouble() * 0.35, vy = -0.02;
        double[] start = {lx * c - ly * s, lx * s + ly * c, 0.42};
        double[] velocity = {vx * c - vy * s, vx * s + vy * c, 0.9};
        double[] spin = {random.nextGaussian() * 12, random.nextGaussian() * 12, random.nextGaussian() * 8};
        DieThrow d = new DieThrow(start, velocity, spin, value, 2.2, random.nextLong() + n);
        double ex = second ? 0.08 : 0.5, ey = second ? 1.32 : 1.27;
        d.endAt(ex * c - ey * s, ex * s + ey * c);
        return d;
    }

    /** Counts the questions each player answered (for the statistics). */
    @Override
    public void questionEffectApplied(Game g, Model.QuestionEffectResult result) {
        super.questionEffectApplied(g, result);
        int[] q = questions.computeIfAbsent(result.piece().getColor(), c -> new int[2]);
        q[1]++;
        if (result.correct()) {
            q[0]++;
        }
        if (!result.captured().isEmpty()) {
            captures.computeIfAbsent(result.piece().getColor(), c -> new int[2])[0] += result.captured().size();
        }
    }

    @Override
    public void pieceMoved(Game g, Player mover, MoveResult result) {
        super.pieceMoved(g, mover, result);
        if (!use3D || board == null) {
            return;
        }
        Piece piece = result.piece();
        if (!result.captured().isEmpty()) {
            captures.computeIfAbsent(piece.getColor(), c -> new int[2])[0] += result.captured().size();
            for (Piece lost : result.captured()) {
                captures.computeIfAbsent(lost.getColor(), c -> new int[2])[1]++;
            }
        }
        Shown s = shownFor(piece);
        s.path.clear();
        s.start = -1;
        s.lift = 0;
        List<Integer> frames = MoveAnimation.frames(Math.max(0, result.fromProgress()), result.toProgress(),
                MoveAnimation.MAX_FRAMES);
        double total = 0;
        double[] last = {s.x, s.y};
        boolean fromCastle = result.fromProgress() == Piece.IN_CASTLE;
        for (int i = 0; i < frames.size(); i++) {
            if (i == 0 && !fromCastle) {
                continue;          // the piece is already there
            }
            Point cell = cellAtProgress(piece, frames.get(i));
            double[] w = centre(cell);
            double dist = Math.hypot(w[0] - last[0], w[1] - last[1]);
            double secs = fromCastle && i == 0 ? 0.5 : HOP_SECONDS;
            s.path.add(new double[] {w[0], w[1], Math.min(0.22, 0.05 + 0.35 * dist), secs, 0});
            total += secs;
            last = w;
        }
        if (result.finished()) {
            finishOrder.computeIfAbsent(piece.getColor(), c -> new ArrayList<>()).add(piece);
            requestSprite(piece.getColor(), true, bucket(theta), spriteResolution);
        }
        // captured pieces fly home after the mover lands
        for (Piece captured : result.captured()) {
            Shown c = shownFor(captured);
            double[] home = target(captured);
            c.path.clear();
            c.start = -1;
            c.path.add(new double[] {home[0], home[1], 0.35, 0.7, clock() + (total + 0.1) * 1e9});
        }
        start();
    }

    // ------------------------------------------------------------------ animation

    private void start() {
        if (!ticker.isRunning() && isShowing()) {
            ticker.start();
        }
    }

    private void tick() {
        if (!isShowing()) {
            ticker.stop();      // nothing to animate off the screen
            return;
        }
        boolean busy = advance(clock());
        repaint();
        if (!busy) {
            ticker.stop();
        }
    }

    /** Moves everything on to this time. @return true while something still moves */
    boolean advance(long now) {
        if (game == null) {
            return false;
        }
        boolean busy = false;
        // pieces
        for (Piece piece : pieces) {
            Shown s = shownFor(piece);
            if (s.start < 0 && !s.path.isEmpty()) {
                double[] next = s.path.peek();
                if (next[4] > now) {
                    busy = true;        // waiting (captured pieces wait for the mover to land)
                    continue;
                }
                s.fromX = s.x;
                s.fromY = s.y;
                s.arc = next[2];
                s.seconds = next[3];
                s.start = now;
            }
            if (s.start >= 0 && s.path.isEmpty()) {
                s.start = -1;
            }
            if (s.start >= 0) {
                double[] next = s.path.peek();
                double u = (now - s.start) / 1e9 / s.seconds;
                if (u >= 1) {
                    s.x = next[0];
                    s.y = next[1];
                    s.lift = 0;
                    s.path.poll();
                    s.start = -1;
                    s.landed = now;
                    if (s.path.isEmpty() && isFinished(piece) && s.fezStart < 0) {
                        s.fezStart = now;
                        zoomStart = now;
                    }
                } else {
                    double e = u * u * (3 - 2 * u);
                    s.x = s.fromX + (next[0] - s.fromX) * e;
                    s.y = s.fromY + (next[1] - s.fromY) * e;
                    s.lift = s.arc * 4 * u * (1 - u);
                    s.squash = u < 0.12 ? 1 - 0.12 * Math.sin(u / 0.12 * Math.PI) : 1 + 0.07 * Math.sin(u * Math.PI);
                }
                busy = true;
            } else {
                // a piece moved by a question or a surprise: one hop to its new place
                double[] t = target(piece);
                if (Math.hypot(t[0] - s.x, t[1] - s.y) > 1e-6 && s.path.isEmpty()) {
                    double dist = Math.hypot(t[0] - s.x, t[1] - s.y);
                    s.path.add(new double[] {t[0], t[1], Math.min(0.3, 0.06 + 0.3 * dist), 0.45, 0});
                    busy = true;
                }
                if (s.landed >= 0) {
                    double land = (now - s.landed) / 1e9;
                    s.squash = land < 0.25 ? 1 - 0.12 * Math.exp(-land * 14) * Math.sin(Math.min(1, land * 8) * Math.PI) : 1;
                    if (land < 0.25) {
                        busy = true;
                    }
                }
            }
            if (s.fezStart >= 0 && (now - s.fezStart) / 1e9 < 1.6) {
                busy = true;
            }
        }
        // camera: turn to the player whose turn it is, once the pieces have stopped
        if (!busy && turnStart < 0) {
            Player current = game.getCurrentPlayer();
            if (current != null && followed.test(current)) {
                double want = thetaFor(current.getColor());
                if (angleDiff(want, theta) > 0.5) {
                    turnFrom = theta;
                    turnTo = theta + angleDiff2(want, theta);
                    turnStart = now;
                }
            }
        }
        if (turnStart >= 0) {
            double u = Math.min(1, (now - turnStart) / 1e9 / TURN_SECONDS);
            double e = u < 0.5 ? 4 * u * u * u : 1 - Math.pow(-2 * u + 2, 3) / 2;
            theta = turnFrom + (turnTo - turnFrom) * e;
            if (u >= 1) {
                theta = ((turnTo % 360) + 360) % 360;
                turnStart = -1;
                arrivedAt = now;
            }
            busy = true;
        }
        if (die != null && !die.stopped((now - dieStart) / 1e9)) {
            busy = true;
        }
        if (zoomStart >= 0 && (now - zoomStart) / 1e9 < 3.2) {
            busy = true;
        }
        if ((now - arrivedAt) / 1e9 < 0.7) {
            busy = true;     // the people are fading in
        }
        if (!highlighted.isEmpty()) {
            busy = true;     // the gold rings pulse
        }
        if (hud.hasSource() && hudCanRoll()) {
            busy = true;     // the Roll button glows
        }
        return busy;
    }

    private boolean isFinished(Piece piece) {
        return !piece.isInCastle() && board != null && piece.getProgress() == board.getFinishProgress(piece.getColor());
    }

    private static double thetaFor(PlayerColor color) {
        switch (color) {
            case GREEN:
                return 90;
            case YELLOW:
                return 180;
            case BLUE:
                return 270;
            default:
                return 0;
        }
    }

    private static double angleDiff(double a, double b) {
        return Math.abs(angleDiff2(a, b));
    }

    /** @return the shortest turn from b to a, -180..180 */
    private static double angleDiff2(double a, double b) {
        double d = ((a - b) % 360 + 540) % 360 - 180;
        return d;
    }

    // ------------------------------------------------------------------ places

    private double cell() {
        return cellPx() / 900.0;
    }

    private int cellPx() {
        return (1800 - 2 * FRAME_ROOM) / layout.getGridSize();
    }

    private double origin() {
        return ((1800 - cellPx() * layout.getGridSize()) / 2.0 - 900) / 900.0;
    }

    private double[] centre(Point cell) {
        return new double[] {origin() + (cell.x + 0.5) * cell(), origin() + (cell.y + 0.5) * cell()};
    }

    private Shown shownFor(Piece piece) {
        return shown.computeIfAbsent(piece, p -> {
            Shown s = new Shown();
            double[] t = target(p);
            s.x = t[0];
            s.y = t[1];
            if (isFinished(p)) {
                s.fezStart = 0;
            }
            return s;
        });
    }

    /** Where the piece should stand now: its square, moved aside if it shares the square. */
    private double[] target(Piece piece) {
        Point cell = cellOf(piece);
        double[] c = centre(cell);
        if (isFinished(piece)) {
            List<Piece> order = finishOrder.getOrDefault(piece.getColor(), List.of());
            int i = Math.max(0, order.indexOf(piece));
            int n = 0;
            for (Piece p : piece.getColor() == null ? List.<Piece>of() : pieces) {
                if (p.getColor() == piece.getColor() && isFinished(p)) {
                    n++;
                }
            }
            if (n > 1) {
                // side by side across the colour's triangle, facing the centre
                double[] mid = centre(new Point(layout.centreCorner().x + 1, layout.centreCorner().y + 1));
                double dx = c[0] - mid[0], dy = c[1] - mid[1];
                double len = Math.hypot(dx, dy);
                double tx = len > 0 ? -dy / len : 1, ty = len > 0 ? dx / len : 0;
                double along = (i - (n - 1) / 2.0) * cell() * 0.42;
                c[0] += tx * along + (len > 0 ? dx / len : 0) * cell() * 0.18;
                c[1] += ty * along + (len > 0 ? dy / len : 0) * cell() * 0.18;
            }
            return c;
        }
        if (piece.isInCastle()) {
            return c;
        }
        List<Piece> here = new ArrayList<>();
        for (Piece p : pieces) {
            if (!p.isInCastle() && !isFinished(p) && cellOf(p).equals(cell)) {
                here.add(p);
            }
        }
        if (here.size() > 1) {
            int i = here.indexOf(piece);
            double off = cell() * 0.22;
            c[0] += (i % 2 == 0 ? -off : off);
            c[1] += (i / 2 == 0 ? -off : off) * (here.size() > 2 ? 1 : 0);
        }
        return c;
    }

    /** @return true if another piece stands on the same square (or in the same finish triangle) */
    private boolean sharing(Piece piece) {
        if (piece.isInCastle()) {
            return false;
        }
        Point cell = cellOf(piece);
        for (Piece p : pieces) {
            if (p != piece && !p.isInCastle() && cellOf(p).equals(cell)) {
                return true;
            }
        }
        return false;
    }

    private double pieceScale() {
        return Math.min(1.25, cell() / EASY_CELL * 1.18);
    }

    // ------------------------------------------------------------------ preparing

    private void prepare(Game forGame) {
        if (preparing) {
            return;
        }
        preparing = true;
        Theme theme = currentTheme();
        String themeId = theme.id();
        int themeIndex = "forest".equals(themeId) ? 1 : "beach".equals(themeId) ? 2 : 0;
        BoardLayout lay = layout;
        Board b = board;
        int grid = lay.getGridSize();
        int cellPx = cellPx();
        double cellW = cell(), originW = origin();
        boolean[][] tiles = new boolean[grid][grid];
        for (int i = 0; i < lay.getRouteLength(); i++) {
            Point p = lay.routeCell(i);
            tiles[p.y][p.x] = true;
        }
        for (PlayerColor color : PlayerColor.values()) {
            for (HomeSquare home : b.getHomePath(color)) {
                if (!home.isFinish()) {
                    Point p = lay.homeCell(color, home.getIndex());
                    tiles[p.y][p.x] = true;
                }
            }
        }
        int[][] castles = new int[4][];
        List<double[]> slots = new ArrayList<>();
        int k = 0;
        for (PlayerColor color : PlayerColor.values()) {
            Point corner = lay.castleCorner(color);
            castles[k++] = new int[] {corner.x, corner.y};
            for (int[] place : CASTLE_PLACES) {
                slots.add(new double[] {corner.x + place[0] + 0.5, corner.y + place[1] + 0.5});
            }
        }
        Point centre = lay.centreCorner();
        // the board's picture in the theme, without pieces (on this thread: it uses Swing objects)
        BufferedImage picture = new BufferedImage(BOARD_PICTURE, BOARD_PICTURE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.scale(BOARD_PICTURE / 1800.0, BOARD_PICTURE / 1800.0);
        int offset = (1800 - cellPx * grid) / 2;
        g.translate(offset, offset);
        paintBoard(g, cellPx, false);
        g.dispose();
        int[] pixels = picture.getRGB(0, 0, BOARD_PICTURE, BOARD_PICTURE, null, 0, BOARD_PICTURE);
        String lightKey = b.getDifficulty() + "/" + grid;
        WORKER.submit(() -> {
            try {
                TableScene scene = new TableScene(grid, cellW, originW, tiles, castles, BoardLayout.CASTLE_SIZE,
                        new int[] {centre.x, centre.y}, slots.toArray(new double[0][]), themeIndex);
                Bake.BoardLight light = LIGHTS.computeIfAbsent(lightKey, key -> Bake.board(scene, BOARD_LIGHT));
                MipTexture boardPixels = new MipTexture(Bake.colour(light, pixels, BOARD_PICTURE,
                        new double[] {0.78, 0.64, 0.44}), BOARD_PICTURE, BOARD_PICTURE);
                MipTexture table = TABLES.computeIfAbsent(themeIndex,
                        key -> new MipTexture(Bake.table(scene, TABLE_TEXTURE), TABLE_TEXTURE, TABLE_TEXTURE));
                int res = spriteResolution;
                for (PlayerColor color : PlayerColor.values()) {
                    spriteNow(color, false, bucket(theta), res);
                }
                Backdrop backdrop = BACKDROPS.computeIfAbsent(themeIndex, Backdrop::make);
                Prepared p = new Prepared(forGame, themeId, scene, boardPixels, table, backdrop, themeIndex);
                SwingUtilities.invokeLater(() -> {
                    preparing = false;
                    if (forGame == game) {
                        prepared = p;
                        background = null;
                        start();
                    }
                });
            } catch (RuntimeException e) {
                SwingUtilities.invokeLater(() -> preparing = false);
                throw e;
            }
        });
    }

    private static int bucket(double angle) {
        return (int) Math.round((((angle % 360) + 360) % 360) / 22.5) % 16;
    }

    /**
     * Pixels per table unit of the pieces' pictures: as sharp as the screen needs (its real
     * pixels, also on a screen scaled to 125% or 150%), in steps so a small resize does not
     * draw them again.
     */
    private volatile int spriteResolution = 700;

    private static String spriteKey(PlayerColor color, boolean fez, int bucket, int res) {
        return color + (fez ? "+fez" : "") + "@" + bucket + "/" + res;
    }

    private Sprite spriteNow(PlayerColor color, boolean fez, int bucket, int res) {
        int hat = hatFor(currentTheme().id());
        return SPRITES.computeIfAbsent(spriteKey(color, fez, bucket, res) + "#" + hat, key -> {
            double[] c = PIECE_COLOURS.get(color);
            Camera3D look = new Camera3D(bucket * 22.5, ELEVATION + 4, 3.4, FOCAL, 100, 100);
            Sprite sp = Sprite.render(new PieceScenes.Piece(c[0], c[1], c[2], fez ? hat : PieceScenes.NO_HAT), look,
                    res, 0.065, 0, 0.23);
            sp.hatted = fez;
            return sp;
        });
    }

    /** The finished piece's hat in each theme: a turban, a straw cone, a sun hat. */
    static int hatFor(String themeId) {
        if ("forest".equals(themeId)) {
            return PieceScenes.KASA;
        }
        if ("beach".equals(themeId)) {
            return PieceScenes.SUN_HAT;
        }
        return PieceScenes.TURBAN;
    }

    private void requestSprite(PlayerColor color, boolean fez, int bucket, int res) {
        int hat = hatFor(currentTheme().id());
        if (!SPRITES.containsKey(spriteKey(color, fez, bucket, res) + "#" + hat)) {
            SPRITE_WORKER.submit(() -> {
                spriteNow(color, fez, bucket, res);
                SwingUtilities.invokeLater(this::repaint);
            });
        }
    }

    /** The sprite for this angle and sharpness, or the nearest one that is ready (null if none). */
    private Sprite sprite(PlayerColor color, boolean fez, int bucket) {
        int hat = hatFor(currentTheme().id());
        int res = spriteResolution;
        Sprite s = SPRITES.get(spriteKey(color, fez, bucket, res) + "#" + hat);
        if (s != null) {
            return s;
        }
        requestSprite(color, fez, bucket, res);
        Sprite best = null;
        int bestScore = Integer.MAX_VALUE;
        String prefix = color + (fez ? "+fez" : "") + "@";
        for (Map.Entry<String, Sprite> e : SPRITES.entrySet()) {
            String k = e.getKey();
            if (!k.startsWith(prefix) || !k.endsWith("#" + hat) || (!fez && k.contains("+fez"))) {
                continue;
            }
            int b = Integer.parseInt(k.substring(prefix.length(), k.indexOf('/')));
            int r = Integer.parseInt(k.substring(k.indexOf('/') + 1, k.indexOf('#')));
            int db = Math.min(Math.abs(b - bucket), 16 - Math.abs(b - bucket));
            int score = db * 10000 + Math.abs(r - res);
            if (score < bestScore) {
                bestScore = score;
                best = e.getValue();
            }
        }
        return best != null ? best : (fez ? sprite(color, false, bucket) : null);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!use3D || board == null) {
            super.paintComponent(graphics);
            return;
        }
        Prepared p = prepared;
        if (p == null || p.game != game) {
            super.paintComponent(graphics);
            prepare(game);
            paintNotice((Graphics2D) graphics, "Setting up the 3D table...");
            return;
        }
        if (!ticker.isRunning() && advance(clock())) {
            start();
        }
        Graphics2D g = (Graphics2D) graphics.create();
        renderFrame(g, getWidth(), getHeight(), p);
        paintHud(g, getWidth(), getHeight());
        g.dispose();
    }

    /** Draws the controls over the table. */
    void paintHud(Graphics2D g, int w, int h) {
        hud.paint(g, w, h, game, currentTheme(), new Hud3D.Stats(captures, questions),
                player -> player.getFinishedPieceCount(board), this::progressOf, clock());
    }

    /** @return how far the player's pieces are on their way home together, 0 to 1 */
    double progressOf(Player player) {
        double sum = 0;
        for (Piece piece : player.getPieces()) {
            if (!piece.isInCastle()) {
                sum += (piece.getProgress() + 1.0) / (board.getFinishProgress(piece.getColor()) + 1.0);
            }
        }
        return sum / player.getPieces().size();
    }

    @Override
    boolean overlayClick(int x, int y) {
        if (!use3D || !isReady()) {
            return false;
        }
        boolean took = hud.click(x, y);
        if (took) {
            repaint();
        }
        return took;
    }

    private void paintNotice(Graphics2D g, String text) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        int w = g.getFontMetrics().stringWidth(text) + 24;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(12, 12, w, 30, 14, 14);
        g.setColor(new Color(255, 240, 215));
        g.drawString(text, 24, 32);
    }

    /** Draws one frame of the table (also used to make pictures for tests). */
    void renderFrame(Graphics2D g, int width, int height, Prepared p) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (camera == null || camera.width != width || camera.height != height) {
            camera = Camera3D.fitting(theta, ELEVATION, FOCAL, width, height);
            background = null;
        }
        // the screen's real pixels: on a screen scaled to 125% or 150% there are more of them
        // than Java's units, and drawing at Java's units would be stretched and blurred
        AffineTransform screen = g.getTransform();
        double sx = Math.max(1, Math.abs(screen.getScaleX())), sy = Math.max(1, Math.abs(screen.getScaleY()));
        int dw = (int) Math.round(width * sx), dh = (int) Math.round(height * sy);
        double zoom = zoom(clock());
        Camera3D cam = cameraFor(zoom, width, height);
        Camera3D camDev = cameraFor(zoom, dw, dh);
        boolean moving = turnStart >= 0 || zoom > 0;
        if (background == null || background.getWidth() != dw || background.getHeight() != dh
                || backgroundTheta != theta || backgroundZoom != zoom || backgroundMoving != moving) {
            background = paintBackground(camDev, p, moving);
            backgroundTheta = theta;
            backgroundZoom = zoom;
            backgroundMoving = moving;
        }
        Graphics2D bg = (Graphics2D) g.create();
        bg.scale(1 / sx, 1 / sy);
        bg.drawImage(background, 0, 0, null);
        // the people at the table, once the camera rests on a side (they fade in)
        if (turnStart < 0) {
            BufferedImage people = peopleLayer(camDev, p);
            if (people != null) {
                // get the other sides ready too, so the people are there when the camera turns
                for (Player player : game.getPlayers()) {
                    double seat = thetaFor(player.getColor());
                    if (followed.test(player) && angleDiff(seat, theta) > 1) {
                        peopleLayer(new Camera3D(seat, camDev.elevation, camDev.distance, camDev.focal, dw, dh), p);
                    }
                }
            }
            double fade = Math.min(1, (clock() - arrivedAt) / 1e9 / 0.6) * (1 - zoom);
            if (people != null && fade > 0) {
                bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                bg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) fade));
                bg.drawImage(people, 0, 0, dw, dh, null);
            }
        }
        bg.dispose();
        updateSpriteResolution(cam, sx);
        deviceScale = sx;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        long now = clock();
        double k = pieceScale();
        double[] scr = new double[3];

        // double blocks: a ring in the owner's colour around the square
        for (DoubleBlock block : game.getDoubleBlocks()) {
            double[] c = centre(cellOf(block.pieces().get(0)));
            Color col = currentTheme().playerColor(block.pieces().get(0).getColor());
            ring(g, cam, c[0], c[1], cell() * 0.48, new Color(col.getRed(), col.getGreen(), col.getBlue(), 220), 3.2, true);
        }
        // shadows and gold rings on the board
        List<Object[]> things = new ArrayList<>();
        double pulse = 0.55 + 0.45 * Math.sin(now / 1e9 * 6);
        for (Piece piece : pieces) {
            Shown s = shownFor(piece);
            shadow(g, cam, s.x, s.y, s.lift, 0.055 * k, 0.5);
            if (highlighted.contains(piece)) {
                ring(g, cam, s.x, s.y, 0.07 * k, new Color(255, 205, 80, (int) (200 * pulse)), 3.0, false);
                ring(g, cam, s.x, s.y, 0.082 * k, new Color(255, 220, 120, (int) (70 * pulse)), 6.0, false);
            }
            cam.project(s.x, s.y, 0, scr);
            things.add(new Object[] {scr[2], piece});
        }
        // dice
        double dieTime = (now - dieStart) / 1e9;
        List<DieThrow> dice = new ArrayList<>();
        if (die != null) {
            dice.add(die);
        }
        if (boostDie != null) {
            dice.add(boostDie);
        }
        for (DieThrow d : dice) {
            double[] pos = d.positions.get(d.step(dieTime));
            double hgt = pos[2] - (TableScene.TABLE_Z + PieceScenes.DIE_HALF);
            shadowAt(g, cam, pos[0] + 0.02 + hgt * 0.25, pos[1] - 0.01 - hgt * 0.35, TableScene.TABLE_Z,
                    PieceScenes.DIE_HALF * (1.2 + hgt * 1.4), 0.55 / (1 + hgt * 6));
            cam.project(pos[0], pos[1], pos[2], scr);
            things.add(new Object[] {scr[2], d});
        }
        things.sort(Comparator.comparingDouble((Object[] o) -> -(double) o[0]));
        pieceBounds.clear();
        for (Object[] t : things) {
            if (t[1] instanceof Piece) {
                drawPiece(g, cam, (Piece) t[1], k, now);
            } else {
                drawDie(g, cam, (DieThrow) t[1], dieTime);
            }
        }
    }

    private void drawPiece(Graphics2D g, Camera3D cam, Piece piece, double k, long now) {
        Shown s = shownFor(piece);
        boolean finished = isFinished(piece) && s.fezStart >= 0;
        int b = bucket(theta);
        Sprite body = sprite(piece.getColor(), false, b);
        if (body == null) {
            return;
        }
        double[] base = new double[3];
        cam.project(s.x, s.y, s.lift, base);
        double share = sharing(piece) ? 0.82 : 1;
        double scale = cam.scaleAt(base[2]) * k * share / body.pixelsPerUnit;
        double sx = scale / Math.sqrt(s.squash), sy = scale * s.squash;
        double fezT = finished ? (now - s.fezStart) / 1e9 : -1;
        Sprite withFez = finished && fezT >= 0.55 ? sprite(piece.getColor(), true, b) : null;
        if (withFez != null && !withFez.hatted) {
            withFez = null;
        }
        Sprite use = withFez != null ? withFez : body;
        AffineTransform at = new AffineTransform();
        at.translate(base[0] - use.anchorX * sx, base[1] - use.anchorY * sy);
        at.scale(sx, sy);
        g.drawImage(use.image, at, null);
        Rectangle r = new Rectangle((int) (base[0] - use.anchorX * sx), (int) (base[1] - use.anchorY * sy),
                (int) (use.image.getWidth() * sx), (int) (use.image.getHeight() * sy));
        pieceBounds.put(piece, r);
        if (finished && fezT < 0.55 && fezT >= 0) {
            // the tarboosh falls onto the head and bounces
            Sprite fez = sprite(piece.getColor(), true, b);
            if (fez != null && fez.hatted) {
                double drop = (1 - bounceOut(fezT / 0.55)) * 140;
                Graphics2D gg = (Graphics2D) g.create();
                gg.clip(new Rectangle(r.x - 20, -10000, r.width + 40, (int) (r.y + r.height * 0.34) + 10000));
                AffineTransform ft = new AffineTransform();
                ft.translate(base[0] - fez.anchorX * sx, base[1] - fez.anchorY * sy - drop);
                ft.scale(sx, sy);
                gg.drawImage(fez.image, ft, null);
                gg.dispose();
            }
        }
        if (finished && fezT >= 0.5) {
            List<Piece> order = finishOrder.get(piece.getColor());
            int place = order == null ? -1 : order.indexOf(piece);
            if (place >= 0) {
                badge(g, r.x + r.width * 0.78, r.y + r.height * 0.55, Math.max(9, r.width * 0.2), place + 1,
                        Math.min(1, (fezT - 0.5) / 0.3));
            }
            if (fezT < 1.6) {
                sparkle(g, base[0], r.y + r.height * 0.15, fezT - 0.55, r.width);
            }
        }
    }

    private Camera3D cameraFor(double zoom, int w, int h) {
        Camera3D fitted = camera;
        double dist = fitted.distance;
        if (fitted.width != w || fitted.height != h) {
            dist = fitted.distance;   // the same view: distance and focal length do not depend on pixels
        }
        return zoom > 0 ? new Camera3D(theta, fitted.elevation + 6 * zoom, dist * (1 - 0.42 * zoom), fitted.focal, w, h)
                : new Camera3D(theta, fitted.elevation, dist, fitted.focal, w, h);
    }

    /** Pieces' pictures as sharp as the nearest piece needs on this screen (in steps of 100). */
    private void updateSpriteResolution(Camera3D cam, double sx) {
        double[] p = new double[3];
        double t = Math.toRadians(theta);
        cam.project(-Math.sin(t) * 1.0, Math.cos(t) * 1.0, 0, p);
        double need = cam.scaleAt(p[2]) * pieceScale() * sx * 1.25;
        int res = (int) Math.max(400, Math.min(1600, Math.ceil(need / 100) * 100));
        if (res > spriteResolution || res < spriteResolution * 0.7) {
            spriteResolution = res;
        }
    }

    private double deviceScale = 1;
    private Sprite lastDie;
    private Object lastDieKey;

    private void drawDie(Graphics2D g, Camera3D cam, DieThrow d, double time) {
        int step = d.step(time);
        double[] pos = d.positions.get(step);
        double[] rot = d.rotations.get(step);
        double[] scr = new double[3];
        cam.project(pos[0], pos[1], pos[2], scr);
        double ppu = Math.min(1400, cam.scaleAt(scr[2]) * deviceScale * 1.1);
        boolean gold = d == boostDie;
        Object key = java.util.Arrays.asList(System.identityHashCode(d), step, (int) ppu, theta);
        Sprite sp = d == die && key.equals(lastDieKey) ? lastDie : null;
        if (sp == null) {
            sp = Sprite.render(new PieceScenes.Die(rot, d.faces, gold), cam, ppu,
                    PieceScenes.DIE_HALF * 1.8, -PieceScenes.DIE_HALF * 1.8, PieceScenes.DIE_HALF * 1.8);
            if (d == die) {
                lastDie = sp;
                lastDieKey = key;
            }
        }
        double scale = cam.scaleAt(scr[2]) / sp.pixelsPerUnit;
        AffineTransform at = new AffineTransform();
        at.translate(scr[0] - sp.anchorX * scale, scr[1] - sp.anchorY * scale);
        at.scale(scale, scale);
        g.drawImage(sp.image, at, null);
    }

    /** 0 normally; up to 1 while the camera moves closer to a piece that has just finished. */
    private double zoom(long now) {
        if (zoomStart < 0) {
            return 0;
        }
        double t = (now - zoomStart) / 1e9;
        if (t >= 3.2) {
            return 0;
        }
        double in = Math.min(1, t / 0.7), out = Math.max(0, Math.min(1, (t - 2.3) / 0.9));
        double a = in * in * (3 - 2 * in), b = out * out * (3 - 2 * out);
        return a * (1 - b);
    }

    private static double bounceOut(double t) {
        t = Math.max(0, Math.min(1, t));
        double n = 7.5625, d = 2.75;
        if (t < 1 / d) {
            return n * t * t;
        }
        if (t < 2 / d) {
            t -= 1.5 / d;
            return n * t * t + 0.75;
        }
        if (t < 2.5 / d) {
            t -= 2.25 / d;
            return n * t * t + 0.9375;
        }
        t -= 2.625 / d;
        return n * t * t + 0.984375;
    }

    private static void badge(Graphics2D g, double x, double y, double r, int number, double alpha) {
        Graphics2D b = (Graphics2D) g.create();
        b.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        b.setColor(new Color(0, 0, 0, 90));
        b.fill(new java.awt.geom.Ellipse2D.Double(x - r + 1.5, y - r + 2, 2 * r, 2 * r));
        b.setPaint(new GradientPaint((float) (x - r), 0, new Color(140, 96, 20), (float) (x + r), 0, new Color(255, 226, 130)));
        b.fill(new java.awt.geom.Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        b.setPaint(new RadialGradientPaint(new Point2D.Double(x - r * 0.3, y - r * 0.35), (float) r,
                new float[] {0f, 1f}, new Color[] {new Color(255, 248, 210, 200), new Color(255, 248, 210, 0)}));
        b.fill(new java.awt.geom.Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        b.setColor(new Color(90, 55, 8));
        b.setStroke(new BasicStroke(1.2f));
        b.draw(new java.awt.geom.Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        b.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.round(r * 1.3)));
        String s = Integer.toString(number);
        int w = b.getFontMetrics().stringWidth(s);
        b.setColor(new Color(85, 50, 6));
        b.drawString(s, (float) (x - w / 2.0), (float) (y + r * 0.45));
        b.dispose();
    }

    private static void sparkle(Graphics2D g, double x, double y, double t, double size) {
        if (t < 0) {
            return;
        }
        Graphics2D s = (Graphics2D) g.create();
        Random r = new Random(7);
        for (int i = 0; i < 22; i++) {
            double a = r.nextDouble() * Math.PI * 2, sp = 0.6 + r.nextDouble() * 0.8;
            double d = size * 0.9 * sp * Math.min(1, t / 0.8);
            double px = x + Math.cos(a) * d, py = y + Math.sin(a) * d * 0.6 - t * size * 0.3 + t * t * size * 0.5;
            double alpha = Math.max(0, 1 - t / 1.05);
            float rad = (float) (size * 0.09 * (0.6 + r.nextDouble()));
            s.setPaint(new RadialGradientPaint(new Point2D.Double(px, py), rad, new float[] {0f, 0.4f, 1f},
                    new Color[] {new Color(255, 250, 220, (int) (240 * alpha)), new Color(255, 205, 90, (int) (150 * alpha)),
                        new Color(255, 180, 60, 0)}));
            s.fill(new java.awt.geom.Ellipse2D.Double(px - rad, py - rad, 2 * rad, 2 * rad));
        }
        s.dispose();
    }

    private void shadow(Graphics2D g, Camera3D cam, double x, double y, double lift, double r, double alpha) {
        double k = pieceScale();
        shadowAt(g, cam, x + 0.012 * k + lift * 0.3, y - 0.008 * k - lift * 0.45, 0, r * (1.1 + lift * 2),
                alpha / (1 + lift * 8));
    }

    private static void shadowAt(Graphics2D g, Camera3D cam, double x, double y, double z, double r, double alpha) {
        double[] c = new double[3], a = new double[3], b = new double[3];
        cam.project(x, y, z, c);
        cam.project(x + r, y, z, a);
        cam.project(x, y + r, z, b);
        double half = BLOB.getWidth() / 2.0;
        AffineTransform t = new AffineTransform((a[0] - c[0]) / half, (a[1] - c[1]) / half,
                (b[0] - c[0]) / half, (b[1] - c[1]) / half,
                c[0] - (a[0] - c[0]) - (b[0] - c[0]), c[1] - (a[1] - c[1]) - (b[1] - c[1]));
        Graphics2D s = (Graphics2D) g.create();
        s.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, alpha)));
        s.drawImage(BLOB, t, null);
        s.dispose();
    }

    private static void ring(Graphics2D g, Camera3D cam, double x, double y, double r, Color colour, double width,
                             boolean square) {
        Path2D.Double path = new Path2D.Double();
        double[] p = new double[3];
        int n = 48;
        for (int i = 0; i <= n; i++) {
            double a = i * 2 * Math.PI / n;
            double px = x + Math.cos(a) * r, py = y + Math.sin(a) * r;
            if (square) {
                double c = Math.cos(a), s = Math.sin(a);
                double m = Math.max(Math.abs(c), Math.abs(s));
                double rr = 0.82 + 0.18 * (1 - Math.pow(Math.max(Math.abs(c), Math.abs(s)) - 0.7071, 2) * 11);
                px = x + c / m * r * rr;
                py = y + s / m * r * rr;
            }
            cam.project(px, py, 0.004, p);
            if (i == 0) {
                path.moveTo(p[0], p[1]);
            } else {
                path.lineTo(p[0], p[1]);
            }
        }
        Graphics2D s = (Graphics2D) g.create();
        s.setColor(colour);
        s.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        s.draw(path);
        s.dispose();
    }

    private static BufferedImage blob() {
        int n = 96;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(n / 2.0, n / 2.0), n / 2f, new float[] {0f, 0.45f, 1f},
                new Color[] {new Color(0, 0, 0, 200), new Color(0, 0, 0, 120), new Color(0, 0, 0, 0)}));
        g.fillRect(0, 0, n, n);
        g.dispose();
        return img;
    }

    /**
     * The room, the table, the board's sides and the board, as seen from this camera, in the
     * screen's real pixels. While the camera moves the table is drawn at half size (the motion
     * hides it); when it stops, everything is drawn again at full size.
     */
    private BufferedImage paintBackground(Camera3D cam, Prepared p, boolean moving) {
        int w = cam.width, h = cam.height;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        paintRoom(g, cam, p, moving ? 3 : 2);
        if (moving) {
            int hw = Math.max(1, w / 2), hh = Math.max(1, h / 2);
            BufferedImage half = new BufferedImage(hw, hh, BufferedImage.TYPE_INT_ARGB);
            int[] hp = ((DataBufferInt) half.getRaster().getDataBuffer()).getData();
            Camera3D small = new Camera3D(cam.theta, cam.elevation, cam.distance, cam.focal, hw, hh);
            Warp.plane(hp, small, TableScene.TABLE_Z, p.table, -Bake.TABLE_HALF, -Bake.TABLE_HALF,
                    2 * Bake.TABLE_HALF, true, FOG | 0xff000000);
            g.drawImage(half, 0, 0, w, h, null);
        } else {
            Warp.plane(px, cam, TableScene.TABLE_Z, p.table, -Bake.TABLE_HALF, -Bake.TABLE_HALF,
                    2 * Bake.TABLE_HALF, true, FOG);
        }
        paintSides(g, cam, Bake.TABLE_TOP, 0.12, TableScene.TABLE_Z - 0.004, TableScene.TABLE_Z - 0.16,
                new int[] {70, 36, 18}, new int[] {25, 12, 6});
        paintSides(g, cam, 1.0, TableScene.CORNER, TableScene.TOP_Z - 0.012, TableScene.TABLE_Z + 0.004,
                new int[] {150, 88, 46}, new int[] {70, 38, 18});
        g.dispose();
        Warp.plane(px, cam, 0, p.board, -1, -1, 2, false, FOG, moving);
        applyVignette(px, w, h);   // a soft dark edge, like a camera lens
        return img;
    }

    /** The room around the table (behind and below it). */
    void paintRoom(Graphics2D g, Camera3D cam, Prepared p, int step) {
        int w = cam.width, h = cam.height;
        g.setPaint(new GradientPaint(0, 0, new Color(16, 11, 8), 0, h, new Color(6, 4, 3)));
        g.fillRect(0, 0, w, h);
        if (p.backdrop != null) {
            // out of focus anyway: half the pixels, smoothed up
            int hw = Math.max(1, w / step), hh = Math.max(1, h / step);
            BufferedImage half = new BufferedImage(hw, hh, BufferedImage.TYPE_INT_ARGB);
            int[] hp = ((DataBufferInt) half.getRaster().getDataBuffer()).getData();
            p.backdrop.draw(hp, new Camera3D(cam.theta, cam.elevation, cam.distance, cam.focal, hw, hh),
                    p.themeIndex == Backdrop.BEACH ? 1.0 : 0.9);
            g.drawImage(half, 0, 0, w, h, null);
        }
    }

    // ------------------------------------------------------------------ the people at the table

    private final Map<String, BufferedImage> peopleLayers = new ConcurrentHashMap<>();
    private final java.util.Set<String> peopleWanted = ConcurrentHashMap.newKeySet();
    private long arrivedAt;

    private static int styleFor(int themeIndex) {
        return themeIndex == Backdrop.FOREST ? People.KIMONO : themeIndex == Backdrop.BEACH ? People.SHIRT : People.KURTA;
    }

    /** The people sitting at the table for a camera on this side: every other player in the game. */
    private List<People.Person> peopleFor(double seat) {
        List<People.Person> out = new ArrayList<>();
        double[][] skins = {{0.45, 0.27, 0.17}, {0.58, 0.38, 0.26}, {0.32, 0.18, 0.11}, {0.52, 0.33, 0.21}};
        double[][] hairs = {{0.03, 0.02, 0.015}, {0.05, 0.03, 0.02}, {0.02, 0.015, 0.012}, {0.08, 0.05, 0.03}};
        int i = 0;
        for (Player player : game.getPlayers()) {
            double angle = thetaFor(player.getColor());
            int k = player.getColor().ordinal();
            if (angleDiff(angle, seat) < 1) {
                continue;          // the camera sits there
            }
            double[] c = PIECE_COLOURS.get(player.getColor());
            double[] clothes = {c[0] * 0.6 + 0.01, c[1] * 0.6 + 0.01, c[2] * 0.6 + 0.01};
            out.add(new People.Person(angle, clothes, skins[k], hairs[k], 0.1 + 0.05 * (i++ % 3)));
        }
        return out;
    }

    private String peopleKey(double seat, int w, int h, int themeIndex) {
        return Math.round(seat) + "/" + w + "x" + h + "/" + themeIndex + "/" + System.identityHashCode(game);
    }

    /** The picture of the people for a camera resting on this side, drawn in the background if needed. */
    private BufferedImage peopleLayer(Camera3D camDev, Prepared p) {
        int hw = Math.max(1, camDev.width / 2), hh = Math.max(1, camDev.height / 2);
        double seat = ((Math.round(camDev.theta) % 360) + 360) % 360;
        String key = peopleKey(seat, hw, hh, p.themeIndex);
        BufferedImage layer = peopleLayers.get(key);
        if (layer == null && peopleWanted.add(key)) {
            Camera3D small = new Camera3D(seat, camDev.elevation, camDev.distance, camDev.focal, hw, hh);
            List<People.Person> list = peopleFor(seat);
            int style = styleFor(p.themeIndex);
            PEOPLE_WORKER.submit(() -> {
                double[][] seats = new double[list.size()][];
                int k = 0;
                for (People.Person person : list) {
                    seats[k++] = person.seatXY();
                }
                int[] px = PeopleLayer.render(new People(list, style, true), small, seats);
                PeopleLayer.blur(px, hw, hh, 1);
                BufferedImage img = new BufferedImage(hw, hh, BufferedImage.TYPE_INT_ARGB);
                img.setRGB(0, 0, hw, hh, px, 0, hw);
                peopleLayers.put(key, img);
                SwingUtilities.invokeLater(() -> {
                    arrivedAt = clock();
                    start();
                    repaint();
                });
            });
        }
        return layer;
    }

    private int[] vignette;
    private int vignetteW, vignetteH;

    /** Darkens the edges a little (multiplies every pixel by a factor worked out once per size). */
    private void applyVignette(int[] px, int w, int h) {
        if (vignette == null || vignetteW != w || vignetteH != h) {
            int[] v = new int[w * h];
            double r = Math.hypot(w, h) * 0.62;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    double d = Math.hypot(x - w / 2.0, y - h * 0.52) / r;
                    double dark = d < 0.55 ? d / 0.55 * 0.08 : 0.08 + (d - 0.55) / 0.45 * 0.39;
                    v[y * w + x] = (int) Math.round(256 * (1 - Math.min(0.47, dark)));
                }
            }
            vignette = v;
            vignetteW = w;
            vignetteH = h;
        }
        int[] v = vignette;
        java.util.stream.IntStream.range(0, h).parallel().forEach(y -> {
            for (int i = y * w, end = i + w; i < end; i++) {
                int c = px[i], k = v[i];
                px[i] = (c & 0xff000000) | ((((c >> 16) & 255) * k >> 8) << 16) | ((((c >> 8) & 255) * k >> 8) << 8) | ((c & 255) * k >> 8);
            }
        });
    }

    /**
     * The visible sides of a slab with a rounded outline (the board, or the table's edge).
     *
     * @param half   half the width of the slab
     * @param corner corner radius seen from above
     * @param hi     colour at the top of the side (lit)
     * @param lo     colour at the bottom of the side
     */
    private static void paintSides(Graphics2D g, Camera3D cam, double half, double corner, double top, double bottom,
                                   int[] hi, int[] lo) {
        List<double[]> outline = new ArrayList<>();
        double e = half - corner;
        double[][] centres = {{e, e}, {-e, e}, {-e, -e}, {e, -e}};
        for (int q = 0; q < 4; q++) {
            for (int i = 0; i <= 10; i++) {
                double a = Math.toRadians(q * 90 + i * 9.0);
                outline.add(new double[] {centres[q][0] + Math.cos(a) * corner, centres[q][1] + Math.sin(a) * corner,
                    Math.cos(a), Math.sin(a)});
            }
        }
        double[] lamp = {-1.4, 1.9, 3.6};
        double ll = Math.sqrt(lamp[0] * lamp[0] + lamp[1] * lamp[1] + lamp[2] * lamp[2]);
        double[] a = new double[3], b = new double[3], d = new double[3], f = new double[3];
        double[] v = cam.towardsCamera();
        for (int i = 0; i < outline.size(); i++) {
            double[] p = outline.get(i), q = outline.get((i + 1) % outline.size());
            double nx = (p[2] + q[2]) / 2, ny = (p[3] + q[3]) / 2;
            // seen from the camera's position (not only its direction): sides near the edge of the view
            double cx = cam.px - (p[0] + q[0]) / 2, cy = cam.py - (p[1] + q[1]) / 2;
            if (nx * cx + ny * cy <= 0) {
                continue;
            }
            cam.project(p[0], p[1], top, a);
            cam.project(q[0], q[1], top, b);
            cam.project(q[0], q[1], bottom, d);
            cam.project(p[0], p[1], bottom, f);
            double lit = Math.max(0, (nx * lamp[0] + ny * lamp[1]) / ll);
            double shade = 0.45 + 0.85 * lit;
            Path2D.Double quad = new Path2D.Double();
            quad.moveTo(a[0], a[1]);
            quad.lineTo(b[0], b[1]);
            quad.lineTo(d[0], d[1]);
            quad.lineTo(f[0], f[1]);
            quad.closePath();
            Color top1 = new Color(clamp(hi[0] * shade), clamp(hi[1] * shade), clamp(hi[2] * shade));
            Color bot1 = new Color(clamp(lo[0] * shade), clamp(lo[1] * shade), clamp(lo[2] * shade));
            g.setPaint(new GradientPaint((float) a[0], (float) a[1], top1, (float) f[0], (float) f[1], bot1));
            g.fill(quad);
            g.setColor(new Color(255, 225, 180, (int) (30 + 50 * lit)));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new java.awt.geom.Line2D.Double(a[0], a[1], b[0], b[1]));
        }
        if (v.length < 0) {
            g.dispose();
        }
    }

    private static int clamp(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(v)));
    }

    // ------------------------------------------------------------------ mouse

    @Override
    public String getToolTipText(MouseEvent event) {
        if (!use3D || !isReady() || hints == null || camera == null) {
            return super.getToolTipText(event);
        }
        if (hud.covers(event.getX(), event.getY())) {
            return null;
        }
        double[] p = new double[3];
        if (!cameraFor(zoom(clock()), camera.width, camera.height).onPlane(event.getX(), event.getY(), 0, p)) {
            return null;
        }
        int cx = (int) Math.floor((p[0] - origin()) / cell()), cy = (int) Math.floor((p[1] - origin()) / cell());
        if (cx < 0 || cy < 0 || cx >= layout.getGridSize() || cy >= layout.getGridSize()) {
            return null;
        }
        Point point = new Point(cx, cy);
        List<Piece> here = new ArrayList<>();
        for (Piece piece : pieces) {
            if (cellOf(piece).equals(point)) {
                here.add(piece);
            }
        }
        return hints.describe(point, here);
    }

    // ------------------------------------------------------------------ for tests

    /** Waits until the table is ready (tests and pictures); false if it took too long. */
    boolean waitUntilReady(long millis) throws Exception {
        long end = System.currentTimeMillis() + millis;
        while (!isReady() && System.currentTimeMillis() < end) {
            if (!preparing) {
                SwingUtilities.invokeLater(() -> prepare(game));
            }
            Thread.sleep(50);
            SwingUtilities.invokeAndWait(() -> { });
        }
        return isReady();
    }

    /** @return {right, asked} questions of this colour (tests) */
    int[] questionsOf(PlayerColor color) {
        return questions.getOrDefault(color, new int[2]).clone();
    }

    /** @return where the last thrown die stops, or null (tests) */
    double[] dieRestingPlace() {
        return die == null ? null : die.positions.get(die.positions.size() - 1).clone();
    }

    /** @return the camera for a screen of this size, as drawn now (tests) */
    Camera3D cameraForTest(int w, int h) {
        if (camera == null || camera.width != w || camera.height != h) {
            camera = Camera3D.fitting(theta, ELEVATION, FOCAL, w, h);
        }
        return cameraFor(0, w, h);
    }

    /** @return the size of the last drawn background in real screen pixels (tests) */
    java.awt.Dimension backgroundSize() {
        return background == null ? null : new java.awt.Dimension(background.getWidth(), background.getHeight());
    }

    /** @return true once the people for the current side are drawn (tests and pictures) */
    boolean peopleReady() {
        return !peopleLayers.isEmpty();
    }

    /** @return what the table is drawn from now (tests and pictures) */
    Prepared preparedForTest() {
        return prepared;
    }

    /** @return the camera's side now, in degrees (0 = Red's side) */
    double cameraTheta() {
        return theta;
    }

    /** Draws one frame into a picture of this size (tests and pictures). */
    BufferedImage picture(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        renderFrame(g, width, height, prepared);
        g.dispose();
        return img;
    }

    /** @return where each piece is drawn now (tests) */
    Map<Piece, double[]> shownPlaces() {
        Map<Piece, double[]> out = new HashMap<>();
        for (Piece piece : pieces) {
            Shown s = shownFor(piece);
            out.put(piece, new double[] {s.x, s.y, s.lift});
        }
        return out;
    }
}
