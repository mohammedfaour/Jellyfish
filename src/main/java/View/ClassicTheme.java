package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;

/**
 * The original look of the board: flat colours and thin grid lines (FR-UI-09).
 * The drawing is the one {@link BoardView} used before themes were added, so choosing this
 * theme shows the board exactly as in Iteration 2.
 */
public class ClassicTheme implements Theme {

    public static final String ID = "classic";

    private static final Color HIGHLIGHT = new Color(255, 140, 0);

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Classic";
    }

    @Override
    public void paintBackground(Graphics2D g, int width, int height) {
        g.setColor(BoardColors.BOARD_BACKGROUND);
        g.fillRect(0, 0, width, height);
    }

    @Override
    public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        g.setColor(BoardColors.strong(color));
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(BoardColors.light(color));
        g.fillRect(area.x + cell, area.y + cell, area.width - 2 * cell, area.height - 2 * cell);
        g.setColor(BoardColors.GRID_LINE);
        g.drawRect(area.x, area.y, area.width, area.height);
    }

    @Override
    public void paintSquare(Graphics2D g, SquareInfo square, Rectangle bounds) {
        g.setColor(background(square));
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        g.setColor(BoardColors.GRID_LINE);
        g.drawRect(bounds.x, bounds.y, bounds.width, bounds.height);
        paintSymbol(g, square.symbol(), bounds);
    }

    private static Color background(SquareInfo square) {
        switch (square.kind()) {
            case START:
                return BoardColors.strong(square.owner());
            case ARROW:
            case HOME:
                return BoardColors.light(square.owner());
            case QUESTION:
                return BoardColors.question(square.level());
            case SURPRISE:
                return BoardColors.SURPRISE;
            case PROTECTION:
                return BoardColors.PROTECTION;
            case REGULAR:
            default:
                return Color.WHITE;
        }
    }

    @Override
    public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        g.setColor(BoardColors.strong(color));
        g.fillPolygon(triangle);
        g.setColor(BoardColors.GRID_LINE);
        g.drawPolygon(triangle);
    }

    @Override
    public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        if (symbol == null || symbol.isEmpty()) {
            return;
        }
        // "Dialog" is Java's logical font; it falls back to a font that has symbols like the star.
        g.setFont(new Font(Font.DIALOG, Font.BOLD, Math.max(10, bounds.width * 3 / 5)));
        FontMetrics metrics = g.getFontMetrics();
        int x = bounds.x + (bounds.width - metrics.stringWidth(symbol)) / 2;
        int y = bounds.y + (bounds.height - metrics.getHeight()) / 2 + metrics.getAscent();
        g.setColor(BoardColors.SYMBOL);
        g.drawString(symbol, x, y);
    }

    @Override
    public void paintPiece(Graphics2D g, PlayerColor color, Rectangle bounds, boolean highlighted) {
        int size = bounds.width;
        int margin = Math.max(2, size / 8);
        int diameter = size - 2 * margin;
        if (highlighted) {
            g.setColor(HIGHLIGHT);
            g.fillOval(bounds.x, bounds.y, size, size);
        }
        g.setColor(BoardColors.strong(color));
        g.fillOval(bounds.x + margin, bounds.y + margin, diameter, diameter);
        // A white dot in the middle keeps the piece visible on a square of its own colour.
        int dot = diameter / 3;
        g.setColor(Color.WHITE);
        g.fillOval(bounds.x + (size - dot) / 2, bounds.y + (size - dot) / 2, dot, dot);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(highlighted ? 3f : 2f));
        g.drawOval(bounds.x + margin, bounds.y + margin, diameter, diameter);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintDoubleBlock(Graphics2D g, Rectangle bounds) {
        int cell = bounds.width;
        int frame = Math.max(3, cell / 8);
        int x = bounds.x + frame / 2;
        int y = bounds.y + frame / 2;
        // A black frame with a white line inside stands out on any square colour.
        g.setStroke(new BasicStroke(frame));
        g.setColor(Color.BLACK);
        g.drawRect(x, y, cell - frame, cell - frame);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(Color.WHITE);
        g.drawRect(x + frame / 2 + 1, y + frame / 2 + 1, cell - 2 * frame - 2, cell - 2 * frame - 2);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public Color playerColor(PlayerColor color) {
        return BoardColors.strong(color);
    }

    @Override
    public Color playerLight(PlayerColor color) {
        return BoardColors.light(color);
    }

    @Override
    public Color questionColor(QuestionLevel level) {
        return BoardColors.question(level);
    }
}
