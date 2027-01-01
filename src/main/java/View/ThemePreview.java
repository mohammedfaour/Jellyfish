package View;

import Model.PlayerColor;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * A small picture of one theme: its scene with one piece of every colour, and its name
 * (FR-UI-09). Because the theme draws it itself, the preview always looks exactly like the
 * theme - no screenshot has to be kept up to date.
 */
public class ThemePreview extends JComponent {

    private static final long serialVersionUID = 1L;

    private final transient Theme theme;
    /** The theme's scene, made small once and kept. */
    private transient BufferedImage scene;

    public ThemePreview(Theme theme) {
        this.theme = theme;
        setPreferredSize(new Dimension(180, 104));
        setMinimumSize(new Dimension(150, 60)); // smaller in a small window, but never gone
    }

    /** @return the theme this preview shows */
    public Theme getTheme() {
        return theme;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = StageTile.smooth(graphics);
        int w = getWidth();
        int h = getHeight();
        if (scene == null) { // the theme's own scene, made small
            BufferedImage big = new BufferedImage(960, 640, BufferedImage.TYPE_INT_RGB);
            Graphics2D b = StageTile.smooth(big.getGraphics());
            theme.paintScreen(b, 960, 640);
            b.dispose();
            scene = new BufferedImage(480, 320, BufferedImage.TYPE_INT_RGB);
            Graphics2D s = scene.createGraphics();
            s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            s.drawImage(big, 0, 0, 480, 320, null);
            s.dispose();
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.clip(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
        double k = Math.max(w / 480.0, h / 320.0);
        int sw = (int) Math.ceil(480 * k);
        int sh = (int) Math.ceil(320 * k);
        g.drawImage(scene, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
        int size = Math.min((int) (h * 0.52), w / 4);
        int left = (w - 4 * size) / 2;
        int top = Math.max(4, (int) ((h - 26 - size) * 0.6));
        for (PlayerColor color : PlayerColor.values()) {
            theme.paintPiece(g, color, new Rectangle(left + color.ordinal() * size, top, size, size), false);
        }
        g.setPaint(new GradientPaint(0, h - 46, new Color(0, 0, 0, 0), 0, h - 14,
                new Color(0, 0, 0, 190)));
        g.fillRect(0, h - 46, w, 46);
        g.setFont(theme.bodyFont(Font.BOLD, 15));
        g.setColor(Color.WHITE);
        g.drawString(theme.displayName(), 11, h - 9);
        g.dispose();
    }
}
