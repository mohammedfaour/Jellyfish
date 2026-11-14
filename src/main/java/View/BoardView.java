package View;

import Model.ArrowSquare;
import Model.Board;
import Model.HomeSquare;
import Model.PlayerColor;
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
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Easy board (FR-UI-04): the 52 route squares with their symbols
 * (FR-B-09), the four castles, the home paths and the centre goal, and the pieces
 * waiting in the castles of the players in the game.
 * <p>
 * The view only draws. The board itself comes from the Model ({@link Board}); the
 * controller passes it in with {@link #setBoard(Board)}.
 */
public class BoardView extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Pieces each player starts with in the castle. */
    public static final int PIECES_PER_PLAYER = 4;

    private transient Board board;
    private final ArrayList<PlayerColor> activeColors = new ArrayList<>();

    public BoardView() {
        setBackground(BoardColors.BOARD_BACKGROUND);
        setPreferredSize(new Dimension(600, 600));
    }

    /** Sets the board to draw and repaints. */
    public void setBoard(Board board) {
        this.board = board;
        repaint();
    }

    /** Sets the colours of the players in the game; their pieces are drawn in the castles. */
    public void setActiveColors(List<PlayerColor> colors) {
        activeColors.clear();
        activeColors.addAll(colors);
        repaint();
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
        for (PlayerColor color : activeColors) {
            drawCastlePieces(g, color, cell);
        }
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

    /** Four pieces on the four places inside the castle. */
    private static void drawCastlePieces(Graphics2D g, PlayerColor color, int cell) {
        Point corner = BoardLayout.castleCorner(color);
        int[][] places = {{2, 2}, {3, 2}, {2, 3}, {3, 3}};
        for (int i = 0; i < PIECES_PER_PLAYER; i++) {
            int x = (corner.x + places[i][0]) * cell;
            int y = (corner.y + places[i][1]) * cell;
            drawPiece(g, color, x, y, cell);
        }
    }

    private static void drawPiece(Graphics2D g, PlayerColor color, int x, int y, int cell) {
        int margin = Math.max(2, cell / 8);
        int size = cell - 2 * margin;
        g.setColor(BoardColors.strong(color));
        g.fillOval(x + margin, y + margin, size, size);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(x + margin, y + margin, size, size);
        g.setStroke(new BasicStroke(1f));
    }
}
