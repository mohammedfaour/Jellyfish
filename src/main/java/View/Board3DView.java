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
import View.board3d.Bake;
import View.board3d.Camera3D;
import View.board3d.DieThrow;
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

    private static final double ELEVATION = 37;
    private static final double FOCAL = 2.4;
    private static final int BOARD_TEXTURE = 1280;
    private static final int TABLE_TEXTURE = 1200;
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
    private static final Map<Integer, int[]> TABLES = new ConcurrentHashMap<>();
    private static final Map<String, Sprite> SPRITES = new ConcurrentHashMap<>();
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
        final int[] board;
        final int[] table;

        Prepared(Game game, String themeId, TableScene scene, int[] board, int[] table) {
            this.game = game;
            this.themeId = themeId;
            this.scene = scene;
            this.board = board;
            this.table = table;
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
        Properties p = SettingsFile.load(settingsFile);
        use3D = Boolean.parseBoolean(p.getProperty(SETTING, "true").trim());
        themes.addListener(theme -> {
            prepared = null;     // the board's picture changes with the theme
            background = null;
        });
    }

    /** @return true if the table is shown in 3D, false for the flat board */
    public boolean isThreeD() {
        return use3D;
    }

    /** Switches between the 3D table and the flat board, and remembers the choice. */
    public void setThreeD(boolean on) {
        use3D = on;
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
        finishOrder.clear();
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
        double side = thetaFor(roll.player().getColor());
        die = throwDie(side, roll.value(), false, 0);
        boostDie = roll.hasMultiplier() ? throwDie(side, roll.multiplierValue(), true, 1) : null;
        dieStart = clock();
        dieSprite = null;
        start();
    }

    private DieThrow throwDie(double side, int value, boolean second, int n) {
        double s = Math.sin(Math.toRadians(side)), c = Math.cos(Math.toRadians(side));
        double lx = 1.5 + (second ? 0.18 : 0), ly = 1.35 + (second ? -0.16 : 0);
        double vx = -0.55 + random.nextGaussian() * 0.08, vy = -1.25 + random.nextGaussian() * 0.1;
        double[] start = {lx * c - ly * s, lx * s + ly * c, 0.6};
        double[] velocity = {vx * c - vy * s, vx * s + vy * c, 1.1};
        double[] spin = {random.nextGaussian() * 12, random.nextGaussian() * 12, random.nextGaussian() * 8};
        return new DieThrow(start, velocity, spin, value, 2.2, random.nextLong() + n);
    }

    @Override
    public void pieceMoved(Game g, Player mover, MoveResult result) {
        super.pieceMoved(g, mover, result);
        if (!use3D || board == null) {
            return;
        }
        Piece piece = result.piece();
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
            requestSprite(piece.getColor(), true, bucket(theta));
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
            }
            busy = true;
        }
        if (die != null && !die.stopped((now - dieStart) / 1e9)) {
            busy = true;
        }
        if (zoomStart >= 0 && (now - zoomStart) / 1e9 < 3.2) {
            busy = true;
        }
        if (!highlighted.isEmpty()) {
            busy = true;     // the gold rings pulse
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
        BufferedImage picture = new BufferedImage(BOARD_TEXTURE, BOARD_TEXTURE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(BOARD_TEXTURE / 1800.0, BOARD_TEXTURE / 1800.0);
        int offset = (1800 - cellPx * grid) / 2;
        g.translate(offset, offset);
        paintBoard(g, cellPx, false);
        g.dispose();
        int[] pixels = picture.getRGB(0, 0, BOARD_TEXTURE, BOARD_TEXTURE, null, 0, BOARD_TEXTURE);
        String lightKey = b.getDifficulty() + "/" + grid;
        WORKER.submit(() -> {
            try {
                TableScene scene = new TableScene(grid, cellW, originW, tiles, castles, BoardLayout.CASTLE_SIZE,
                        new int[] {centre.x, centre.y}, slots.toArray(new double[0][]), themeIndex);
                Bake.BoardLight light = LIGHTS.computeIfAbsent(lightKey, key -> Bake.board(scene, BOARD_TEXTURE));
                int[] boardPixels = Bake.colour(light, pixels, new double[] {0.78, 0.64, 0.44});
                int[] table = TABLES.computeIfAbsent(themeIndex, key -> Bake.table(scene, TABLE_TEXTURE));
                for (PlayerColor color : PlayerColor.values()) {
                    spriteNow(color, false, bucket(theta));
                }
                Prepared p = new Prepared(forGame, themeId, scene, boardPixels, table);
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

    private static String spriteKey(PlayerColor color, boolean fez, int bucket) {
        return color + (fez ? "+fez" : "") + "@" + bucket;
    }

    private static Sprite spriteNow(PlayerColor color, boolean fez, int bucket) {
        return SPRITES.computeIfAbsent(spriteKey(color, fez, bucket), key -> {
            double[] c = PIECE_COLOURS.get(color);
            Camera3D look = new Camera3D(bucket * 22.5, ELEVATION + 4, 3.4, FOCAL, 100, 100);
            return Sprite.render(new PieceScenes.Piece(c[0], c[1], c[2], fez), look, SPRITE_SCALE, 0.06, 0, 0.2);
        });
    }

    private void requestSprite(PlayerColor color, boolean fez, int bucket) {
        if (!SPRITES.containsKey(spriteKey(color, fez, bucket))) {
            SPRITE_WORKER.submit(() -> {
                spriteNow(color, fez, bucket);
                SwingUtilities.invokeLater(this::repaint);
            });
        }
    }

    /** The sprite for this angle, or the nearest one that is ready (null if none). */
    private Sprite sprite(PlayerColor color, boolean fez, int bucket) {
        Sprite s = SPRITES.get(spriteKey(color, fez, bucket));
        if (s != null) {
            return s;
        }
        requestSprite(color, fez, bucket);
        for (int d = 1; d <= 8; d++) {
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                s = SPRITES.get(spriteKey(color, fez, ((bucket + sgn * d) % 16 + 16) % 16));
                if (s != null) {
                    return s;
                }
            }
        }
        return fez ? sprite(color, false, bucket) : null;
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
        g.dispose();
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
        double zoom = zoom(clock());
        Camera3D cam = zoom > 0 ? new Camera3D(theta, camera.elevation + 6 * zoom, camera.distance * (1 - 0.42 * zoom),
                camera.focal, width, height) : camera.turned(theta);
        if (background == null || background.getWidth() != width || background.getHeight() != height
                || backgroundTheta != theta || backgroundZoom != zoom) {
            background = paintBackground(cam, p);
            backgroundTheta = theta;
            backgroundZoom = zoom;
        }
        g.drawImage(background, 0, 0, null);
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
            if (fez != null) {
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

    private void drawDie(Graphics2D g, Camera3D cam, DieThrow d, double time) {
        int step = d.step(time);
        double[] pos = d.positions.get(step);
        double[] rot = d.rotations.get(step);
        double[] scr = new double[3];
        cam.project(pos[0], pos[1], pos[2], scr);
        double ppu = Math.min(600, cam.scaleAt(scr[2]));
        boolean gold = d == boostDie;
        Sprite sp = Sprite.render(new PieceScenes.Die(rot, d.faces, gold), cam, ppu,
                PieceScenes.DIE_HALF * 1.8, -PieceScenes.DIE_HALF * 1.8, PieceScenes.DIE_HALF * 1.8);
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

    /** The table, the board's sides and the board, as seen from this camera. */
    private BufferedImage paintBackground(Camera3D cam, Prepared p) {
        int w = cam.width, h = cam.height;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        // the table is soft wood far from the eye: half the pixels are enough, then smoothed up
        int hw = Math.max(1, w / 2), hh = Math.max(1, h / 2);
        BufferedImage half = new BufferedImage(hw, hh, BufferedImage.TYPE_INT_RGB);
        int[] hp = ((DataBufferInt) half.getRaster().getDataBuffer()).getData();
        java.util.Arrays.fill(hp, FOG);
        Camera3D small = new Camera3D(cam.theta, cam.elevation, cam.distance, cam.focal, hw, hh);
        Warp.plane(hp, small, TableScene.TABLE_Z, p.table, TABLE_TEXTURE, TABLE_TEXTURE,
                -Bake.TABLE_HALF, -Bake.TABLE_HALF, 2 * Bake.TABLE_HALF, true, FOG);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(half, 0, 0, w, h, null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintSides(g, cam);
        g.dispose();
        Warp.plane(px, cam, 0, p.board, BOARD_TEXTURE, BOARD_TEXTURE, -1, -1, 2, false, FOG);
        g = img.createGraphics();
        g.drawImage(vignette(w, h), 0, 0, null);   // a soft dark edge, like a camera lens
        g.dispose();
        return img;
    }

    private BufferedImage vignette;

    private BufferedImage vignette(int w, int h) {
        if (vignette == null || vignette.getWidth() != w || vignette.getHeight() != h) {
            vignette = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = vignette.createGraphics();
            float r = (float) Math.hypot(w, h) * 0.62f;
            g.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0, h * 0.52), r, new float[] {0f, 0.55f, 1f},
                    new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 30), new Color(0, 0, 0, 170)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
        return vignette;
    }

    private static void paintSides(Graphics2D g, Camera3D cam) {
        // the rounded outline of the board, as points with outward normals
        List<double[]> outline = new ArrayList<>();
        double c = TableScene.CORNER, e = 1 - c;
        double[][] centres = {{e, e}, {-e, e}, {-e, -e}, {e, -e}};
        for (int q = 0; q < 4; q++) {
            for (int i = 0; i <= 8; i++) {
                double a = Math.toRadians(q * 90 + i * 90.0 / 8);
                outline.add(new double[] {centres[q][0] + Math.cos(a) * c, centres[q][1] + Math.sin(a) * c, Math.cos(a), Math.sin(a)});
            }
        }
        double[] lamp = {-1.4, 1.9, 3.6};
        double ll = Math.sqrt(lamp[0] * lamp[0] + lamp[1] * lamp[1] + lamp[2] * lamp[2]);
        double top = TableScene.TOP_Z - 0.012, bottom = TableScene.TABLE_Z + 0.004;
        double[] a = new double[3], b = new double[3], d = new double[3], f = new double[3];
        for (int i = 0; i < outline.size(); i++) {
            double[] p = outline.get(i), q = outline.get((i + 1) % outline.size());
            double nx = (p[2] + q[2]) / 2, ny = (p[3] + q[3]) / 2;
            double[] v = cam.towardsCamera();
            if (nx * v[0] + ny * v[1] <= 0.0) {
                continue;
            }
            cam.project(p[0], p[1], top, a);
            cam.project(q[0], q[1], top, b);
            cam.project(q[0], q[1], bottom, d);
            cam.project(p[0], p[1], bottom, f);
            double lit = Math.max(0, (nx * lamp[0] + ny * lamp[1]) / ll);
            double shade = 0.42 + 0.9 * lit;
            Path2D.Double quad = new Path2D.Double();
            quad.moveTo(a[0], a[1]);
            quad.lineTo(b[0], b[1]);
            quad.lineTo(d[0], d[1]);
            quad.lineTo(f[0], f[1]);
            quad.closePath();
            Color hi = new Color(clamp(150 * shade), clamp(88 * shade), clamp(46 * shade));
            Color lo = new Color(clamp(70 * shade), clamp(38 * shade), clamp(18 * shade));
            g.setPaint(new GradientPaint((float) a[0], (float) a[1], hi, (float) f[0], (float) f[1], lo));
            g.fill(quad);
            g.setColor(new Color(255, 225, 180, (int) (40 + 60 * lit)));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new java.awt.geom.Line2D.Double(a[0], a[1], b[0], b[1]));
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
        double[] p = new double[3];
        if (!camera.turned(theta).onPlane(event.getX(), event.getY(), 0, p)) {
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
