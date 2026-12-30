package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The small round number on a piece that says which key moves it (bonus, FR-UI-13 proposed). */
final class KeyBadge {

    private static final Color FILL = new Color(32, 26, 22);
    private static final Color EDGE = new Color(255, 214, 110);
    private static final Color DIGIT = Color.WHITE;
    private static final double SMALLEST = 8;
    private static final double BIGGEST = 13;

    private KeyBadge() {
    }

    /** @return the place of the number on the flat board: the top right corner of the piece */
    static Ellipse2D.Double onCorner(Rectangle piece) {
        double r = Math.max(SMALLEST, Math.min(BIGGEST, Math.min(piece.width, piece.height) * 0.3));
        return circle(piece.getMaxX() - 0.5 * r, piece.y + 0.5 * r, r);
    }

    /**
     * @param piece the part of the screen that a piece of the 3D table really covers
     * @return the place of its number: right beside the head, so the head itself is still seen
     */
    static Ellipse2D.Double besideHead(Rectangle2D piece) {
        double r = Math.max(SMALLEST - 1, Math.min(BIGGEST, piece.getHeight() * 0.18));
        return circle(piece.getCenterX() + piece.getWidth() * 0.25 + 0.6 * r, piece.getY() + 0.5 * r, r);
    }

    private static Ellipse2D.Double circle(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
    }

    /**
     * Moves numbers that cover each other apart, for example on a Double Block: the one in front
     * keeps its place, the others go to the right of it.
     */
    static void keepApart(List<Ellipse2D.Double> places) {
        List<Ellipse2D.Double> settled = new ArrayList<>();
        List<Ellipse2D.Double> frontFirst = new ArrayList<>(places);
        frontFirst.sort(Comparator.comparingDouble((Ellipse2D.Double c) -> c.y).reversed());
        for (Ellipse2D.Double circle : frontFirst) {
            for (int i = 0; i < settled.size(); i++) {
                Ellipse2D.Double other = settled.get(i);
                double room = (circle.width + other.width) / 2;
                double dx = circle.getCenterX() - other.getCenterX();
                double dy = circle.getCenterY() - other.getCenterY();
                if (dx * dx + dy * dy < room * room - 0.01) {
                    circle.x = other.getCenterX() + Math.sqrt(room * room - dy * dy) - circle.width / 2;
                    i = -1;     // it may cover another one now
                }
            }
            settled.add(circle);
        }
    }

    /** @return the part of the picture that is not see-through */
    static Rectangle solidPart(BufferedImage picture) {
        Rectangle solid = new Rectangle(0, 0, -1, -1);
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                if (picture.getRGB(x, y) >>> 24 > 127) {
                    solid.add(new Rectangle(x, y, 1, 1));
                }
            }
        }
        return solid;
    }

    static void paint(Graphics2D g, Theme theme, int number, Ellipse2D.Double circle) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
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
