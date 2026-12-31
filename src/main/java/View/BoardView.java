package View;

import Model.ArrowSquare;
import Model.Board;
import Model.DoubleBlock;
import Model.Game;
import Model.GameListener;
import Model.HomeSquare;
import Model.MoveResult;
import Model.QuestionEffectResult;
import Model.Piece;
import Model.PieceCharacter;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionSquare;
import Model.RollResult;
import Model.Square;
import Model.StartSquare;
import Model.SurpriseResult;
import Model.SurpriseSquare;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Draws the board of any difficulty (FR-UI-04): the route squares with their symbols
 * (FR-B-09), the four castles, the home paths and the centre goal, and every piece
 * where it stands. Pieces the current player may move are highlighted, and clicking
 * one of them is reported to the controller.
 * <p>
 * The view only draws and reports clicks; the controller decides what a click does.
 * <p>
 * <b>Observer pattern.</b> The board view is an observer ({@link GameListener}) of the
 * {@link Game}: after a roll it highlights the pieces the game says may move, and after
 * a move it redraws the pieces where the game put them.
 * <p>
 * <b>Strategy pattern (FR-UI-09).</b> The view decides <i>where</i> things are; the
 * current {@link Theme} decides <i>how</i> they look. When the player chooses another
 * theme, {@link ThemeManager} tells the view and it draws itself again.
 */
public class BoardView extends JPanel implements GameListener {

    private static final long serialVersionUID = 1L;

    /** Places of the four pieces inside a castle, as (column, row) from the castle corner. */
    /** Space kept around the squares for the theme's frame, in pixels. */
    static final int FRAME_ROOM = 24;
    static final int[][] CASTLE_PLACES = {{2, 2}, {3, 2}, {2, 3}, {3, 3}};

    private final transient ThemeManager themes;
    /** Draws the board again when the player chooses another theme. */
    private final transient Consumer<Theme> themeListener = theme -> repaint();
    transient Game game;
    transient Board board;
    transient BoardLayout layout;
    transient List<Piece> pieces = List.of();
    transient List<Piece> highlighted = List.of();
    /** Explains the cell under the mouse (FR-UI-10, proposed). */
    transient BoardHints hints;
    private transient Consumer<Piece> pieceClickListener = piece -> { };
    /** Whether the pieces that may move show the number of their key (bonus, FR-UI-13). */
    private boolean numbersShown;
    /** Where each piece was drawn last time, so a click can be matched to a piece. */
    final transient Map<Piece, Rectangle> pieceBounds = new HashMap<>();

    /** The piece that is walking to its new square now (bonus), or null. */
    private transient Piece animatedPiece;
    /** Where the walking piece is drawn now (its progress). */
    private int animatedProgress;
    /** What the pieces of each colour look like, if they are not plain pawns (bonus, FR-T-03). */
    private transient Map<PlayerColor, PieceCharacter> characters = Map.of();
    private final transient java.util.ArrayDeque<Integer> animationFrames = new java.util.ArrayDeque<>();
    private final javax.swing.Timer animationTimer = new javax.swing.Timer(MoveAnimation.FRAME_MS, e -> nextFrame());

    public BoardView() {
        this(ThemeManager.get());
    }

    /** @param themes gives the theme to draw with; the view redraws when it changes */
    BoardView(ThemeManager themes) {
        this.themes = themes;
        setOpaque(false); // the screen's background shows around the board's frame
        setPreferredSize(new Dimension(600, 600));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (overlayClick(e.getX(), e.getY())) {
                    return;
                }
                Piece piece = highlightedPieceAt(e.getX(), e.getY());
                if (piece != null) {
                    pieceClickListener.accept(piece);
                }
            }
        });
    }

    /** Listens for a new theme only while the view is on the screen, so old views are not kept. */
    @Override
    public void addNotify() {
        super.addNotify();
        themes.addListener(themeListener);
    }

    @Override
    public void removeNotify() {
        themes.removeListener(themeListener);
        super.removeNotify();
    }

    /** Marks the pieces the current player may move (empty list: none). A hint ends with them. */
    void setHighlighted(List<Piece> movable) {
        this.highlighted = List.copyOf(movable);
        this.advised = null;
        repaint();
    }

    /** The piece the Smart Move Advisor recommends now (bonus, Exercise 7), or null. */
    transient Piece advised;

    /**
     * Marks the piece a hint recommends (Smart Move Advisor, bonus, Exercise 7) with a blue
     * ring, and shows the numbers of the pieces that may move, because the hint names the
     * piece by its number. The mark goes away with the next roll or move.
     *
     * @param piece one of the highlighted pieces, or null for no mark
     */
    void setAdvised(Piece piece) {
        advised = piece != null && highlighted.contains(piece) ? piece : null;
        repaint();
    }

    /** @return the piece the hint marks now, or null (for tests) */
    Piece getAdvised() {
        return advised;
    }

    /** The colour of the hint's ring: blue, unlike the gold of the pieces that may move. */
    static final Color ADVICE = new Color(30, 170, 255);

    /** Draws the hint's ring around the recommended piece, where it was just drawn. */
    void paintAdvice(Graphics graphics) {
        Rectangle bounds = advised == null ? null : pieceBounds.get(advised);
        if (bounds == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int pad = Math.max(3, bounds.width / 8);
        Ellipse2D.Double ring = new Ellipse2D.Double(bounds.x - pad, bounds.y - pad,
                bounds.width + 2 * pad, bounds.height + 2 * pad);
        g.setStroke(new BasicStroke(Math.max(4f, bounds.width / 9f)));
        g.setColor(new Color(255, 255, 255, 220));                     // a light edge on dark boards
        g.draw(ring);
        g.setStroke(new BasicStroke(Math.max(2.5f, bounds.width / 14f)));
        g.setColor(ADVICE);
        g.draw(ring);
        g.dispose();
    }

    /** @param listener called with the piece when the user clicks a highlighted piece */
    public void setPieceClickListener(Consumer<Piece> listener) {
        this.pieceClickListener = listener;
    }

    /** @param characters what the pieces of a colour look like (bonus, FR-T-03); a pawn if not named */
    public void setCharacters(Map<PlayerColor, PieceCharacter> characters) {
        this.characters = Map.copyOf(characters);
        repaint();
    }

    /** @return what the pieces of this colour look like */
    PieceCharacter characterOf(PlayerColor color) {
        return characters.getOrDefault(color, PieceCharacter.PAWN);
    }

    /** Shows a new game: its board and all its pieces, nothing highlighted. */
    public void showGame(Game game) {
        stopAnimation();
        List<Piece> all = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            all.addAll(player.getPieces());
        }
        this.game = game;
        board = game.getBoard();
        layout = BoardLayout.forDifficulty(board.getDifficulty());
        if (layout.getRouteLength() != board.getRouteLength()) {
            throw new IllegalStateException("the " + board.getDifficulty() + " layout file has "
                    + layout.getRouteLength() + " squares but the board has "
                    + board.getRouteLength());
        }
        pieces = List.copyOf(all);
        hints = new BoardHints(game, layout);
        setToolTipText(""); // turns the tooltips on; the text comes from getToolTipText(event)
        setHighlighted(List.of());
    }

    /**
     * Explains what is under the mouse: the square and the pieces on it, and for the player
     * who must move, why a piece can or cannot move (FR-UI-10, proposed).
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        if (hints == null) {
            return null;
        }
        int cell = cellSize();
        if (cell <= 0) {
            return null;
        }
        int grid = cell * layout.getGridSize();
        int x = event.getX() - (getWidth() - grid) / 2;
        int y = event.getY() - (getHeight() - grid) / 2;
        if (x < 0 || y < 0) {
            return null;
        }
        Point point = new Point(x / cell, y / cell);
        List<Piece> here = new ArrayList<>();
        for (Piece piece : pieces) {
            if (cellOf(piece).equals(point)) {
                here.add(piece);
            }
        }
        return hints.describe(point, here);
    }

    /** Tooltips in the theme's colours and font. */
    @Override
    public javax.swing.JToolTip createToolTip() {
        return ThemedToolTips.create(this);
    }

    /** @return the size of one cell, the same as used for drawing (room left for the frame) */
    int cellSize() {
        return (Math.min(getWidth(), getHeight()) - 2 * FRAME_ROOM) / layout.getGridSize();
    }

    /** Observer: highlight the pieces the current player may move now. */
    @Override
    public void diceRolled(Game game, RollResult roll) {
        setHighlighted(game.getLegalMoves());
    }

    /** @return how long the board takes to move this piece to its new square (milliseconds) */
    public int landingMillis(MoveResult result) {
        if (result.fromProgress() < 0 && result.toProgress() < 0) {
            return 0;
        }
        return MoveAnimation.frames(result.fromProgress(), result.toProgress(), MoveAnimation.MAX_FRAMES).size()
                * MoveAnimation.FRAME_MS;
    }

    /**
     * Observer: the pieces know their new places. The piece that moved walks there square
     * by square (bonus); everything else is drawn in its new place at once.
     */
    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        stopAnimation();
        if (animatesMovesItself()) {
            setHighlighted(List.of());
            return;
        }
        List<Integer> frames = MoveAnimation.frames(result.fromProgress(), result.toProgress(),
                MoveAnimation.MAX_FRAMES);
        if (frames.size() > 1 && board != null) {
            animatedPiece = result.piece();
            animationFrames.addAll(frames);
            animatedProgress = animationFrames.poll();
            animationTimer.start();
        }
        setHighlighted(List.of());
    }

    /** Shows the next square of the walking piece; at the last one the animation ends. */
    private void nextFrame() {
        Integer next = animationFrames.poll();
        if (next == null) {
            stopAnimation();
        } else {
            animatedProgress = next;
        }
        repaint();
    }

    /** @return true if a control drawn over the board took this click (the 3D table's buttons) */
    boolean overlayClick(int x, int y) {
        return false;
    }

    /** @return true if a subclass draws the moves its own way (the 3D table) */
    boolean animatesMovesItself() {
        return false;
    }

    void stopAnimation() {
        animationTimer.stop();
        animationFrames.clear();
        animatedPiece = null;
    }

    /** @return true while a piece is walking to its new square (for tests) */
    boolean isAnimating() {
        return animatedPiece != null;
    }

    /** Observer: a question moved a piece forward or back - draw it in its new place. */
    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        setHighlighted(List.of());
    }

    /**
     * Observer: a Surprise event moved a piece or sent it to its castle - draw the pieces
     * in their new places (FR-S-03..06, QUAL-07).
     */
    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        setHighlighted(List.of());
    }

    /** Observer: nothing can move any more. */
    @Override
    public void gameOver(Game game) {
        setHighlighted(List.of());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (board == null) {
            g.dispose();
            return;
        }
        // The board is square: use the smaller side, leave room for the frame, and centre it.
        int cell = cellSize();
        int boardSize = cell * layout.getGridSize();
        g.translate((getWidth() - boardSize) / 2, (getHeight() - boardSize) / 2);
        paintBoard(g, cell, true);
        g.dispose();
        paintAdvice(graphics);
        paintNumbers(graphics);
    }

    /** @param shown true to write on every piece that may move which key moves it */
    void setNumbersShown(boolean shown) {
        if (numbersShown != shown) {
            numbersShown = shown;
            repaint();
        }
    }

    /**
     * @return true if the pieces that may move show the number of their key: after a key was
     *         used, and while a hint names a piece by its number (for tests too)
     */
    boolean areNumbersShown() {
        return numbersShown || advised != null;
    }

    /** Writes the numbers of the keys on the pieces that may move, where they were just drawn. */
    void paintNumbers(Graphics graphics) {
        if (!areNumbersShown()) {
            return;
        }
        Map<Piece, Ellipse2D.Double> places = new LinkedHashMap<>();
        for (Piece piece : highlighted) {
            Ellipse2D.Double place = numberPlace(piece);
            if (place != null) {
                places.put(piece, place);
            }
        }
        KeyBadge.keepApart(List.copyOf(places.values()));
        Graphics2D g = (Graphics2D) graphics.create();
        places.forEach((piece, place) -> KeyBadge.paint(g, currentTheme(), piece.getNumber() + 1, place));
        g.dispose();
    }

    /** @return where the number of this piece belongs, or null if the piece was not drawn yet */
    Ellipse2D.Double numberPlace(Piece piece) {
        Rectangle bounds = pieceBounds.get(piece);
        return bounds == null ? null : KeyBadge.onCorner(bounds);
    }

    /**
     * A key ends the celebration of a player on the 3D table, like a click on it.
     *
     * @return true if there was one: the key must not also roll or move
     */
    boolean endCelebration() {
        return false;
    }

    /**
     * @param number the number of a piece, 1 to 4
     * @return the piece with this number if it may move now, or null
     */
    Piece highlightedPiece(int number) {
        for (Piece piece : highlighted) {
            if (piece.getNumber() + 1 == number) {
                return piece;
            }
        }
        return null;
    }

    /**
     * Draws the board with its top-left corner at (0, 0).
     *
     * @param g          where to draw
     * @param cell       size of one cell in pixels
     * @param withPieces false to draw only the board (the 3D table draws the pieces itself)
     */
    void paintBoard(Graphics2D g, int cell, boolean withPieces) {
        Theme theme = themes.current();
        int boardSize = cell * layout.getGridSize();
        theme.paintBoardFrame(g, new Rectangle(0, 0, boardSize, boardSize));

        for (PlayerColor color : PlayerColor.values()) {
            drawCastle(g, theme, color, cell);
            drawHomePath(g, theme, color, cell);
        }
        drawCentre(g, theme, cell);
        for (int i = 0; i < board.getRouteLength(); i++) {
            drawRouteSquare(g, theme, board.getRouteSquare(i), layout.routeCell(i), cell);
        }
        if (withPieces) {
            drawPieces(g, theme, cell);
            drawDoubleBlocks(g, theme, cell);
        }
    }

    /** @return the theme the board is drawn with */
    Theme currentTheme() {
        return themes.current();
    }

    private void drawCastle(Graphics2D g, Theme theme, PlayerColor color, int cell) {
        Point corner = layout.castleCorner(color);
        int size = BoardLayout.CASTLE_SIZE * cell;
        theme.paintCastle(g, color, new Rectangle(corner.x * cell, corner.y * cell, size, size), cell);
    }

    private void drawHomePath(Graphics2D g, Theme theme, PlayerColor color, int cell) {
        for (HomeSquare square : board.getHomePath(color)) {
            if (square.isFinish()) {
                continue; // the finish is the colour's triangle in the centre (drawn in drawCentre)
            }
            Point p = layout.homeCell(color, square.getIndex());
            theme.paintSquare(g, new SquareInfo(SquareKind.HOME, color, null, square.getSymbol()),
                    cellBounds(p, cell));
        }
    }

    /**
     * The 3x3 centre: four triangles, one per colour, next to the colour's home path.
     * Each triangle is the colour's finish square, marked with the house symbol.
     */
    private void drawCentre(Graphics2D g, Theme theme, int cell) {
        Point corner = layout.centreCorner();
        int x0 = corner.x * cell;
        int y0 = corner.y * cell;
        int x1 = x0 + 3 * cell;
        int y1 = y0 + 3 * cell;
        int cx = (x0 + x1) / 2;
        int cy = (y0 + y1) / 2;
        theme.paintCentreTriangle(g, PlayerColor.RED, triangle(x0, y1, x1, y1, cx, cy));
        theme.paintCentreTriangle(g, PlayerColor.GREEN, triangle(x0, y0, x0, y1, cx, cy));
        theme.paintCentreTriangle(g, PlayerColor.YELLOW, triangle(x0, y0, x1, y0, cx, cy));
        theme.paintCentreTriangle(g, PlayerColor.BLUE, triangle(x1, y0, x1, y1, cx, cy));
        String finish = board.getHomePath(PlayerColor.RED).get(Board.HOME_PATH_LENGTH - 1).getSymbol();
        for (PlayerColor color : PlayerColor.values()) {
            theme.paintSymbol(g, finish, cellBounds(layout.homeCell(color, Board.HOME_PATH_LENGTH), cell));
        }
    }

    private static Polygon triangle(int ax, int ay, int bx, int by, int cx, int cy) {
        return new Polygon(new int[] {ax, bx, cx}, new int[] {ay, by, cy}, 3);
    }

    private void drawRouteSquare(Graphics2D g, Theme theme, Square square, Point p, int cell) {
        theme.paintSquare(g, describe(square, p), cellBounds(p, cell));
    }

    /** @return what the theme needs to know to draw this route square */
    SquareInfo describe(Square square, Point p) {
        if (square instanceof StartSquare start) {
            return new SquareInfo(SquareKind.START, start.getColor(), null, square.getSymbol());
        }
        if (square instanceof ArrowSquare arrow) {
            return new SquareInfo(SquareKind.ARROW, arrow.getColor(), null, layout.arrowTowardsCentre(p));
        }
        if (square instanceof QuestionSquare question) {
            return new SquareInfo(SquareKind.QUESTION, null, question.getLevel(), square.getSymbol());
        }
        if (square instanceof SurpriseSquare) {
            return new SquareInfo(SquareKind.SURPRISE, null, null, square.getSymbol());
        }
        SquareKind kind = square.isProtected() ? SquareKind.PROTECTION : SquareKind.REGULAR;
        return new SquareInfo(kind, null, null, square.getSymbol());
    }

    private static Rectangle cellBounds(Point p, int cell) {
        return new Rectangle(p.x * cell, p.y * cell, cell, cell);
    }

    /**
     * Draws every piece. Pieces that share a square are drawn smaller, side by side,
     * so all of them stay visible and clickable.
     */
    private void drawPieces(Graphics2D g, Theme theme, int cell) {
        pieceBounds.clear();
        Map<Point, List<Piece>> byCell = new LinkedHashMap<>();
        for (Piece piece : pieces) {
            byCell.computeIfAbsent(cellOf(piece), p -> new ArrayList<>()).add(piece);
        }
        int offsetX = (getWidth() - cell * layout.getGridSize()) / 2;
        int offsetY = (getHeight() - cell * layout.getGridSize()) / 2;
        for (Map.Entry<Point, List<Piece>> entry : byCell.entrySet()) {
            List<Piece> here = entry.getValue();
            int columns = here.size() == 1 ? 1 : 2;
            int size = cell / columns;
            int rows = (here.size() + columns - 1) / columns;
            int top = (cell - Math.min(rows, columns) * size) / 2; // centre one row of two
            for (int i = 0; i < here.size(); i++) {
                int x = entry.getKey().x * cell + (i % columns) * size;
                int y = entry.getKey().y * cell + top + (i / columns % columns) * size;
                Piece piece = here.get(i);
                CharacterArt.piece(g, theme, characterOf(piece.getColor()),
                        piece.getColor(), new Rectangle(x, y, size, size), highlighted.contains(piece));
                pieceBounds.put(piece, new Rectangle(x + offsetX, y + offsetY, size, size));
            }
        }
    }

    /**
     * Marks every Double Block (FR-M-06, FR-UI-07): a thick frame in the owner's colour
     * around the square, so opponents see it cannot be passed.
     */
    private void drawDoubleBlocks(Graphics2D g, Theme theme, int cell) {
        if (game == null) {
            return;
        }
        for (DoubleBlock block : game.getDoubleBlocks()) {
            theme.paintDoubleBlock(g, cellBounds(cellOf(block.pieces().get(0)), cell));
        }
    }

    /** @return the grid cell where the piece is drawn */
    Point cellOf(Piece piece) {
        if (piece == animatedPiece && !piece.isInCastle()
                && animatedProgress <= board.getFinishProgress(piece.getColor())) {
            return cellAtProgress(piece, animatedProgress);
        }
        if (piece.isInCastle()) {
            Point corner = layout.castleCorner(piece.getColor());
            int[] place = CASTLE_PLACES[piece.getNumber()];
            return new Point(corner.x + place[0], corner.y + place[1]);
        }
        Square square = piece.getSquare(board);
        if (square instanceof HomeSquare home) {
            return layout.homeCell(home.getColor(), home.getIndex());
        }
        return layout.routeCell(square.getIndex());
    }

    /** @return the grid cell of the square at this progress of the piece's colour */
    Point cellAtProgress(Piece piece, int progress) {
        Square square = board.getSquareAtProgress(piece.getColor(), progress);
        if (square instanceof HomeSquare home) {
            return layout.homeCell(home.getColor(), home.getIndex());
        }
        return layout.routeCell(square.getIndex());
    }

    /** @return the highlighted piece at this mouse position, or null */
    Piece highlightedPieceAt(int x, int y) {
        for (Piece piece : highlighted) {
            Rectangle bounds = pieceBounds.get(piece);
            if (bounds != null && bounds.contains(x, y)) {
                return piece;
            }
        }
        return null;
    }
}
