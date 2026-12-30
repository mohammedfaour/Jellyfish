package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/** The small round number on a piece that says which key moves it (bonus, FR-UI-13 proposed). */
final class KeyBadge {

    private static final Color FILL = new Color(32, 26, 22);
    private static final Color EDGE = new Color(255, 214, 110);
    private static final Color DIGIT = Color.WHITE;
    private static final double SMALLEST = 8;
    private static final double BIGGEST = 13;

    private KeyBadge() {
    }

    /** @return where the number stands: on the top right corner of the piece */
    static Ellipse2D.Double place(Rectangle piece) {
        double r = Math.max(SMALLEST, Math.min(BIGGEST, Math.min(piece.width, piece.height) * 0.3));
        return new Ellipse2D.Double(piece.getMaxX() - 1.5 * r, piece.y - 0.5 * r, 2 * r, 2 * r);
    }

    static void paint(Graphics2D g, Theme theme, int number, Rectangle piece) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Ellipse2D.Double circle = place(piece);
        g.setColor(FILL);
        g.fill(circle);
        g.setColor(EDGE);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(circle);
        String text = String.valueOf(number);
        g.setFont(theme.bodyFont(Font.BOLD, (float) (circle.width * 0.72)));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(DIGIT);
        g.drawString(text, (float) (circle.getCenterX() - metrics.stringWidth(text) / 2.0),
                (float) (circle.getCenterY() + (metrics.getAscent() - metrics.getDescent()) / 2.0));
    }
}
