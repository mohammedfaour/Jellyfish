package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Small drawing helpers shared by the Forest and Sea-and-beach themes (FR-UI-09):
 * centred symbols, round or diamond badges, pawns and textures that are drawn once.
 */
final class ThemeArt {

    private ThemeArt() {
    }

    /** Writes a short text (a symbol such as "?" or a star) in the middle of a cell. */
    static void drawCentred(Graphics2D g, String text, Rectangle b, Color color, double size) {
        if (text == null || text.isEmpty()) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // "Dialog" is Java's logical font; it falls back to a font that has symbols like the star.
        g.setFont(new Font(Font.DIALOG, Font.BOLD, Math.max(9, (int) (b.width * size))));
        FontMetrics m = g.getFontMetrics();
        int x = b.x + (b.width - m.stringWidth(text)) / 2;
        int y = b.y + (b.height - m.getHeight()) / 2 + m.getAscent();
        g.setColor(color);
        g.drawString(text, x, y);
    }

    /** A disc (or a diamond) with a letter on it, for Question and Surprise squares. */
    static void badge(Graphics2D g, Rectangle b, Color fill, Color outline, Color text,
                      boolean diamond, String letter) {
        double d = b.width * 0.62;
        double cx = b.getCenterX();
        double cy = b.getCenterY();
        Shape shape;
        if (diamond) {
            Path2D p = new Path2D.Double();
            p.moveTo(cx, cy - d / 2);
            p.lineTo(cx + d / 2, cy);
            p.lineTo(cx, cy + d / 2);
            p.lineTo(cx - d / 2, cy);
            p.closePath();
            shape = p;
        } else {
            shape = new Ellipse2D.Double(cx - d / 2, cy - d / 2, d, d);
        }
        g.setColor(fill);
        g.fill(shape);
        g.setColor(outline);
        g.setStroke(new BasicStroke(Math.max(1f, b.width / 30f)));
        g.draw(shape);
        g.setStroke(new BasicStroke(1f));
        drawCentred(g, letter, b, text, 0.46);
    }

    /**
     * A pawn: a round base, a narrowing body and a ball on top, shaded from the light on the
     * left. A piece that may move is lifted a little and gets a ring in the given colour.
     */
    static void pawn(Graphics2D g, Color body, Rectangle b, boolean highlighted,
                     Color outline, Color ring, Color shadow) {
        double s = b.width;
        double x = b.x;
        double y = b.y;
        Color light = body.brighter();
        Color dark = body.darker().darker();

        g.setColor(withAlpha(shadow, highlighted ? 70 : 110));
        g.fill(new Ellipse2D.Double(x + s * 0.2, y + s * 0.78, s * 0.6, s * 0.16));
        if (highlighted) {
            g.setColor(withAlpha(ring, 90));
            g.fill(new Ellipse2D.Double(x + s * 0.04, y + s * 0.04, s * 0.92, s * 0.92));
            g.setColor(ring);
            g.setStroke(new BasicStroke((float) Math.max(2, s / 14)));
            g.draw(new Ellipse2D.Double(x + s * 0.05, y + s * 0.05, s * 0.9, s * 0.9));
        }
        double lift = highlighted ? s * 0.07 : 0;
        Paint shade = new GradientPaint((float) (x + s * 0.25), 0, light, (float) (x + s * 0.75), 0, dark);

        Path2D body2 = new Path2D.Double();
        body2.moveTo(x + s * 0.26, y + s * 0.74 - lift);
        body2.lineTo(x + s * 0.74, y + s * 0.74 - lift);
        body2.lineTo(x + s * 0.6, y + s * 0.42 - lift);
        body2.lineTo(x + s * 0.4, y + s * 0.42 - lift);
        body2.closePath();
        Ellipse2D base = new Ellipse2D.Double(x + s * 0.2, y + s * 0.64 - lift, s * 0.6, s * 0.2);
        double hr = s * 0.16;
        Ellipse2D head = new Ellipse2D.Double(x + s * 0.5 - hr, y + s * 0.3 - hr - lift, 2 * hr, 2 * hr);

        g.setStroke(new BasicStroke((float) Math.max(1, s / 30)));
        for (Shape part : new Shape[] {base, body2}) {
            g.setPaint(shade);
            g.fill(part);
            g.setColor(outline);
            g.draw(part);
        }
        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(head.getCenterX() - hr * 0.4, head.getCenterY() - hr * 0.4),
                (float) (hr * 1.6), new float[] {0f, 1f}, new Color[] {light, dark}));
        g.fill(head);
        g.setColor(outline);
        g.draw(head);
        g.setStroke(new BasicStroke(1f));
    }

    static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    /** Runs some painting with the given opacity and puts the old opacity back. */
    static void withAlpha(Graphics2D g, float alpha, Runnable paint) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        paint.run();
        g.setComposite(old);
    }

    /** @return a colour part way from a to b (0 = a, 1 = b) */
    static Color mix(Color a, Color b, double t) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /**
     * Draws a square texture once and returns it as a paint that repeats without a seam.
     * The painter must draw inside a size x size tile.
     */
    static TexturePaint texture(int size, Consumer<Graphics2D> painter) {
        BufferedImage tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tile.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        painter.accept(g);
        g.dispose();
        return new TexturePaint(tile, new Rectangle(0, 0, size, size));
    }

    /**
     * Draws a shape at (x, y) and again shifted by one tile in each direction, so a mark
     * near the edge of a texture tile continues on the next tile.
     */
    static void wrapped(Graphics2D g, int size, Runnable paint) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                g.translate(dx * size, dy * size);
                paint.run();
                g.translate(-dx * size, -dy * size);
            }
        }
    }

    /** Darkens the edges of a screen so the card in the middle stands out. */
    static void vignette(Graphics2D g, int width, int height, Color edge, int inner, int outer) {
        float radius = (float) Math.hypot(width, height) / 2;
        if (radius > 0) {
            g.setPaint(new RadialGradientPaint(new Point2D.Float(width / 2f, height / 2f), radius,
                    new float[] {0.35f, 1f}, new Color[] {withAlpha(edge, inner), withAlpha(edge, outer)}));
            g.fillRect(0, 0, width, height);
        }
    }
}
