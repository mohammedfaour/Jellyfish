package View;

import Model.ArrowSquare;
import Model.Board;
import Model.Game;
import Model.GameListener;
import Model.HomeSquare;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.RollResult;
import Model.Square;
import Model.StartSquare;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Draws the Easy board (FR-UI-04): the 52 route squares with their symbols
 * (FR-B-09), the four castles, the home paths and the centre goal, and every piece
 * where it stands. Pieces the current player may move are highlighted, and clicking
 * one of them is reported to the controller.
 * <p>
 * The view only draws and reports clicks; the controller decides what a click does.
 * <p>
 * <b>Observer pattern.</b> The board view is an observer ({@link GameListener}) of the
 * {@link Game}: after a roll it highlights the pieces the game says may move, and after
 * a move it redraws the pieces where the game put them.
 */
public class BoardView extends JPanel implements GameListener {

    private static final long serialVersionUID = 1L;

    private static final Color HIGHLIGHT = new Color(255, 140, 0);
    /** Places of the four pieces inside a castle, as (column, row) from the castle corner. */
    private static final int[][] CASTLE_PLACES = {{2, 2}, {3, 2}, {2, 3}, {3, 3}};

    private transient Board board;
    private transient List<Piece> pieces = List.of();
    private transient List<Piece> highlighted = List.of();
    private transient Consumer<Piece> pieceClickListener = piece -> { };
    /** Where each piece was drawn last time, so a click can be matched to a piece. */
    private final transient Map<Piece, Rectangle> pieceBounds = new HashMap<>();

    public BoardView() {
        setBackground(BoardColors.BOARD_BACKGROUND);
        setPreferredSize(new Dimension(600, 600));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Piece piece = highlightedPieceAt(e.getX(), e.getY());
                if (piece != null) {
                    pieceClickListener.accept(piece);
                }
            }
        });
    }

    /** Marks the pieces the current player may move (empty list: none). */
    private void setHighlighted(List<Piece> movable) {
        this.highlighted = List.copyOf(movable);
        repaint();
    }

    /** @param listener called with the piece when the user clicks a highlighted piece */
    public void setPieceClickListener(Consumer<Piece> listener) {
        this.pieceClickListener = listener;
    }

    /** Shows a new game: its board and all its pieces, nothing highlighted. */
    public void showGame(Game game) {
        List<Piece> all = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            all.addAll(player.getPieces());
        }
        board = game.getBoard();
        pieces = List.copyOf(all);
        setHighlighted(List.of());
    }

    /** Observer: highlight the pieces the current player may move now. */
    @Override
    public void diceRolled(Game game, RollResult roll) {
        setHighlighted(game.getLegalMoves());
    }

    /** Observer: the pieces know their new places, so drawing again is enough. */
    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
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
        if (board == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // The board is square: use the smaller side and centre it.
        int cell = Math.min(getWidth(), getHeight()) / BoardLayout.GRID_SIZE;
        int boardSize = cell * BoardLayout.GRID_SIZE;
        g.translate((getWidth() - boardSize) / 2, (getHeight() - boardSize) / 2);

        for (PlayerColor color : PlayerColor.values()) {
            drawCastle(g, color, cell);
            drawHomePath(g, color, cell);
        }
        drawCentre(g, cell);
        for (int i = 0; i < board.getRouteLength(); i++) {
            drawRouteSquare(g, board.getRouteSquare(i), BoardLayout.routeCell(i), cell);
        }
        drawPieces(g, cell);
        g.dispose();
    }

    private void drawCastle(Graphics2D g, PlayerColor color, int cell) {
        Point corner = BoardLayout.castleCorner(color);
        int size = BoardLayout.CASTLE_SIZE * cell;
        int x = corner.x * cell;
        int y = corner.y * cell;
        g.setColor(BoardColors.strong(color));
        g.fillRect(x, y, size, size);
        g.setColor(BoardColors.light(color));
        g.fillRect(x + cell, y + cell, size - 2 * cell, size - 2 * cell);
        g.setColor(BoardColors.GRID_LINE);
        g.drawRect(x, y, size, size);
    }

    private void drawHomePath(Graphics2D g, PlayerColor color, int cell) {
        for (HomeSquare square : board.getHomePath(color)) {
            if (square.isFinish()) {
                continue; // the finish is the colour's triangle in the centre (drawn in drawCentre)
            }
            Point p = BoardLayout.homeCell(color, square.getIndex());
            fillCell(g, p, cell, BoardColors.light(color));
            drawSymbol(g, square.getSymbol(), p, cell);
        }
    }

    /**
     * The 3x3 centre: four triangles, one per colour, next to the colour's home path.
     * Each triangle is the colour's finish square, marked with the house symbol.
     */
    private void drawCentre(Graphics2D g, int cell) {
        int x0 = 6 * cell;
        int y0 = 6 * cell;
        int x1 = 9 * cell;
        int y1 = 9 * cell;
        int cx = (x0 + x1) / 2;
        int cy = (y0 + y1) / 2;
        fillTriangle(g, BoardColors.strong(PlayerColor.RED), x0, y1, x1, y1, cx, cy);
        fillTriangle(g, BoardColors.strong(PlayerColor.GREEN), x0, y0, x0, y1, cx, cy);
        fillTriangle(g, BoardColors.strong(PlayerColor.YELLOW), x0, y0, x1, y0, cx, cy);
        fillTriangle(g, BoardColors.strong(PlayerColor.BLUE), x1, y0, x1, y1, cx, cy);
        String finish = board.getHomePath(PlayerColor.RED).get(Board.HOME_PATH_LENGTH - 1).getSymbol();
        for (PlayerColor color : PlayerColor.values()) {
            drawSymbol(g, finish, BoardLayout.homeCell(color, Board.HOME_PATH_LENGTH), cell);
        }
    }

    private static void fillTriangle(Graphics2D g, Color color, int ax, int ay, int bx, int by,
                                     int cx, int cy) {
        Polygon triangle = new Polygon(new int[] {ax, bx, cx}, new int[] {ay, by, cy}, 3);
        g.setColor(color);
        g.fillPolygon(triangle);
        g.setColor(BoardColors.GRID_LINE);
        g.drawPolygon(triangle);
    }

    private void drawRouteSquare(Graphics2D g, Square square, Point p, int cell) {
        Color background = Color.WHITE;
        String symbol = square.getSymbol();
        if (square instanceof StartSquare start) {
            background = BoardColors.strong(start.getColor());
        } else if (square instanceof ArrowSquare arrow) {
            background = BoardColors.light(arrow.getColor());
            symbol = arrowPointingHome(arrow.getColor());
        } else if (square.isProtected()) {
            background = BoardColors.PROTECTION;
        }
        fillCell(g, p, cell, background);
        drawSymbol(g, symbol, p, cell);
    }

    /** The arrow on the board points into the home path, so its direction depends on the colour. */
    private static String arrowPointingHome(PlayerColor color) {
        switch (color) {
            case RED:
                return "\u2191"; // up
            case GREEN:
                return "\u2192"; // right
            case YELLOW:
                return "\u2193"; // down
            case BLUE:
            default:
                return "\u2190"; // left
        }
    }

    private static void fillCell(Graphics2D g, Point p, int cell, Color color) {
        g.setColor(color);
        g.fillRect(p.x * cell, p.y * cell, cell, cell);
        g.setColor(BoardColors.GRID_LINE);
        g.drawRect(p.x * cell, p.y * cell, cell, cell);
    }

    private static void drawSymbol(Graphics2D g, String symbol, Point p, int cell) {
        if (symbol == null || symbol.isEmpty()) {
            return;
        }
        // "Dialog" is Java's logical font; it falls back to a font that has symbols like the star.
        g.setFont(new Font(Font.DIALOG, Font.BOLD, Math.max(10, cell * 3 / 5)));
        FontMetrics metrics = g.getFontMetrics();
        int x = p.x * cell + (cell - metrics.stringWidth(symbol)) / 2;
        int y = p.y * cell + (cell - metrics.getHeight()) / 2 + metrics.getAscent();
        g.setColor(BoardColors.SYMBOL);
        g.drawString(symbol, x, y);
    }

    /**
     * Draws every piece. Pieces that share a square are drawn smaller, side by side,
     * so all of them stay visible and clickable.
     */
    private void drawPieces(Graphics2D g, int cell) {
        pieceBounds.clear();
        Map<Point, List<Piece>> byCell = new LinkedHashMap<>();
        for (Piece piece : pieces) {
            byCell.computeIfAbsent(cellOf(piece), p -> new ArrayList<>()).add(piece);
        }
        int offsetX = (getWidth() - cell * BoardLayout.GRID_SIZE) / 2;
        int offsetY = (getHeight() - cell * BoardLayout.GRID_SIZE) / 2;
        for (Map.Entry<Point, List<Piece>> entry : byCell.entrySet()) {
            List<Piece> here = entry.getValue();
            int columns = here.size() == 1 ? 1 : 2;
            int size = cell / columns;
            for (int i = 0; i < here.size(); i++) {
                int x = entry.getKey().x * cell + (i % columns) * size;
                int y = entry.getKey().y * cell + (i / columns % columns) * size;
                Piece piece = here.get(i);
                drawPiece(g, piece.getColor(), x, y, size, highlighted.contains(piece));
                pieceBounds.put(piece, new Rectangle(x + offsetX, y + offsetY, size, size));
            }
        }
    }

    /** @return the grid cell where the piece is drawn */
    private Point cellOf(Piece piece) {
        if (piece.isInCastle()) {
            Point corner = BoardLayout.castleCorner(piece.getColor());
            int[] place = CASTLE_PLACES[piece.getNumber()];
            return new Point(corner.x + place[0], corner.y + place[1]);
        }
        Square square = piece.getSquare(board);
        if (square instanceof HomeSquare home) {
            return BoardLayout.homeCell(home.getColor(), home.getIndex());
        }
        return BoardLayout.routeCell(square.getIndex());
    }

    private static void drawPiece(Graphics2D g, PlayerColor color, int x, int y, int size,
                                  boolean highlight) {
        int margin = Math.max(2, size / 8);
        int diameter = size - 2 * margin;
        if (highlight) {
            g.setColor(HIGHLIGHT);
            g.fillOval(x, y, size, size);
        }
        g.setColor(BoardColors.strong(color));
        g.fillOval(x + margin, y + margin, diameter, diameter);
        // A white dot in the middle keeps the piece visible on a square of its own colour.
        int dot = diameter / 3;
        g.setColor(Color.WHITE);
        g.fillOval(x + (size - dot) / 2, y + (size - dot) / 2, dot, dot);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(highlight ? 3f : 2f));
        g.drawOval(x + margin, y + margin, diameter, diameter);
        g.setStroke(new BasicStroke(1f));
    }

    /** @return the highlighted piece at this mouse position, or null */
    private Piece highlightedPieceAt(int x, int y) {
        for (Piece piece : highlighted) {
            Rectangle bounds = pieceBounds.get(piece);
            if (bounds != null && bounds.contains(x, y)) {
                return piece;
            }
        }
        return null;
    }
}
