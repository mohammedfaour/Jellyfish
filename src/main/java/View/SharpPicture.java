package View;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Shows a picture as large as fits, keeping its shape, and sharp: it is made smaller in
 * high-quality steps to the real number of screen pixels (also on high-resolution screens),
 * so text inside the picture stays readable. Used by "How to play".
 */
final class SharpPicture extends JComponent {

    private static final long serialVersionUID = 1L;

    private transient BufferedImage picture;
    private transient BufferedImage scaled;

    SharpPicture(Dimension preferred) {
        setPreferredSize(preferred);
        setOpaque(false);
    }

    /** @param newPicture the picture to show, or null for none */
    void setPicture(BufferedImage newPicture) {
        picture = newPicture;
        scaled = null;
        repaint();
    }

    /** @return the picture shown, or null */
    BufferedImage getPicture() {
        return picture;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (picture == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        AffineTransform t = g.getTransform();
        double sx = Math.max(1, t.getScaleX());
        double sy = Math.max(1, t.getScaleY());
        double fit = Math.min(getWidth() * sx / picture.getWidth(), getHeight() * sy / picture.getHeight());
        fit = Math.min(fit, 1.0); // never blow the picture up past its own pixels
        int w = Math.max(1, (int) Math.round(picture.getWidth() * fit));
        int h = Math.max(1, (int) Math.round(picture.getHeight() * fit));
        if (scaled == null || scaled.getWidth() != w || scaled.getHeight() != h) {
            scaled = shrink(picture, w, h);
        }
        double drawW = w / sx;
        double drawH = h / sy;
        double x = (getWidth() - drawW) / 2;
        double y = (getHeight() - drawH) / 2;
        // Draw in screen pixels so the picture is copied 1:1, not scaled once more.
        g.translate(x, y);
        g.scale(1 / sx, 1 / sy);
        g.drawImage(scaled, 0, 0, null);
        g.dispose();
    }

    /** Makes the picture smaller in halves, then once more to the exact size (sharp, no jagged text). */
    static BufferedImage shrink(BufferedImage source, int width, int height) {
        BufferedImage current = source;
        int w = source.getWidth();
        int h = source.getHeight();
        while (w / 2 >= width && h / 2 >= height) {
            w /= 2;
            h /= 2;
            current = draw(current, w, h);
        }
        return (w == width && h == height && current != source) ? current : draw(current, width, height);
    }

    private static BufferedImage draw(BufferedImage source, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = target.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return target;
    }
}
