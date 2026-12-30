package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws a die face, so every theme can share it with its own colours (FR-UI-09).
 * A regular die shows dots like a real die; the Boost and UltraBoost dice show their number.
 */
final class DieDrawing {

    /** Where the dots of each value sit, on a 3 x 3 grid (column, row). */
    private static final int[][][] DOTS = {
        {},
        {{1, 1}},
        {{0, 0}, {2, 2}},
        {{0, 0}, {1, 1}, {2, 2}},
        {{0, 0}, {2, 0}, {0, 2}, {2, 2}},
        {{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}},
        {{0, 0}, {2, 0}, {0, 1}, {2, 1}, {0, 2}, {2, 2}},
    };

    private DieDrawing() {
    }

    /**
     * @param face   the colour of the die, or another paint (bonus: the dice designs)
     * @param edge   the colour of its outline
     * @param ink    the colour of the dots or the number
     * @param font   the font of the number (multiplier die, or "-" before the first roll)
     * @param shadow how many pixels of solid shadow to draw under the die (0 for none)
     */
    static void paint(Graphics2D g, Rectangle b, int value, boolean multiplier, Paint face, Color edge,
                      Color ink, Font font, int shadow) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double size = Math.min(b.width, b.height) - shadow - 2;
        double arc = size * 0.24;
        if (shadow > 0) {
            g.setColor(edge);
            g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + 1 + shadow, size, size, arc, arc));
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(b.x + 1, b.y + 1, size, size, arc, arc);
        g.setPaint(face);
        g.fill(body);
        g.setColor(edge);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);
        g.setStroke(new BasicStroke(1f));

        g.setColor(ink);
        if (!multiplier && value >= 1 && value <= 6) {
            double dot = size * 0.17;
            double step = size * 0.27;
            double start = b.x + 1 + size / 2 - step;
            double top = b.y + 1 + size / 2 - step;
            for (int[] place : DOTS[value]) {
                g.fill(new Ellipse2D.Double(start + place[0] * step - dot / 2, top + place[1] * step - dot / 2,
                        dot, dot));
            }
        } else {
            String text = value <= 0 ? "-" : String.valueOf(value);
            g.setFont(font);
            FontMetrics m = g.getFontMetrics();
            int x = (int) (b.x + 1 + (size - m.stringWidth(text)) / 2);
            int y = (int) (b.y + 1 + (size - m.getHeight()) / 2 + m.getAscent());
            g.drawString(text, x, y);
        }
    }
}
