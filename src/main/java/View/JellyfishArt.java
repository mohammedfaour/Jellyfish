package View;

import Model.PlayerColor;
import View.board3d.Sprite;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The jellyfish of the {@link JellyfishTheme} (bonus, FR-UI-09), the animal of our group's
 * name: the playing pieces on the flat board and on the 3D table, and the pale ones that drift
 * behind the menus. The pictures are our own, made with Blender ({@code /images/jellyfish/}).
 * <p>
 * Shrinking a large picture is slow, so every size is made once and kept.
 */
final class JellyfishArt {

    /** The ring around a piece that may move. */
    static final Color RING = new Color(255, 214, 110);
    private static final Color WATER = new Color(4, 20, 38);

    /** Where the middle of the square is in a table picture, and its pixels per table unit. */
    private static final double FOOT_X = 214;
    private static final double FOOT_Y = 493;
    private static final double TABLE_SCALE = 3170;

    private static final int KEPT = 120;
    private static final Map<String, BufferedImage> SIZES = new LinkedHashMap<>(64, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > KEPT;
        }
    };

    private JellyfishArt() {
    }

    private static String file(PlayerColor color, String view) {
        return "jellyfish/" + color.name().toLowerCase(Locale.ROOT) + "-" + view + ".png";
    }

    /** @return the picture of a colour: "board", "table", "home" or "sea"; empty if it is missing */
    static Optional<BufferedImage> picture(PlayerColor color, String view) {
        return ThemeImages.get(file(color, view));
    }

    /** @return the picture in exactly this size; it is made once */
    private static synchronized BufferedImage sized(BufferedImage full, String name, int width, int height) {
        if (width >= full.getWidth()) {
            return full;
        }
        return SIZES.computeIfAbsent(name + "/" + width + "x" + height,
                key -> SharpPicture.shrink(full, width, height));
    }

    /**
     * A playing piece on the flat board.
     *
     * @param body        the player's colour in the theme, used if the picture is missing
     * @param bounds      the cell it is drawn in; nothing is drawn outside it
     * @param highlighted true if the current player may move this piece now
     */
    static void piece(Graphics2D graphics, PlayerColor color, Color body, Rectangle bounds, boolean highlighted) {
        Optional<BufferedImage> picture = picture(color, "board");
        if (picture.isEmpty()) {
            ThemeArt.pawn(graphics, body, bounds, highlighted, WATER, RING, WATER);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double size = bounds.width;
        double x = bounds.x;
        double y = bounds.y;
        // dark water behind it: a jellyfish is also seen on a square of its own colour
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x + size / 2, y + size / 2), (float) (size * 0.49),
                new float[] {0f, 0.7f, 1f}, new Color[] {ThemeArt.withAlpha(WATER, 205),
                    ThemeArt.withAlpha(WATER, 165), ThemeArt.withAlpha(WATER, 0)}));
        g.fill(new Ellipse2D.Double(x + size * 0.01, y + size * 0.01, size * 0.98, size * 0.98));
        if (highlighted) {
            g.setColor(ThemeArt.withAlpha(RING, 70));
            g.fill(new Ellipse2D.Double(x + size * 0.05, y + size * 0.05, size * 0.9, size * 0.9));
            g.setColor(RING);
            g.setStroke(new BasicStroke((float) Math.max(2, size * 0.07)));
            g.draw(new Ellipse2D.Double(x + size * 0.05, y + size * 0.05, size * 0.9, size * 0.9));
        }
        double high = size * (highlighted ? 0.74 : 0.94);
        double wide = high * picture.get().getWidth() / picture.get().getHeight();
        place(g, picture.get(), file(color, "board"), x + (size - wide) / 2, y + (size - high) / 2, wide, high);
        g.dispose();
    }

    /**
     * A pale jellyfish far away in the water.
     *
     * @param alpha how clearly it is seen, 0 to 1
     * @param tilt  how far it leans, in radians
     */
    static void drifting(Graphics2D graphics, PlayerColor color, Color light, double x, double y, double size,
                         float alpha, double tilt) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.rotate(tilt);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(0, -size * 0.1), (float) size, new float[] {0f, 1f},
                new Color[] {ThemeArt.withAlpha(light, Math.round(120 * alpha)), ThemeArt.withAlpha(light, 0)}));
        g.fill(new Ellipse2D.Double(-size, -size * 1.1, 2 * size, 2 * size));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        picture(color, "sea").ifPresent(full -> ThemeArt.withAlpha(g, alpha, () -> {
            double wide = size * full.getWidth() / full.getHeight();
            BufferedImage image = sized(full, file(color, "sea"), Math.max(1, (int) Math.round(wide)),
                    Math.max(1, (int) Math.round(size)));
            AffineTransform at = AffineTransform.getTranslateInstance(-wide / 2, -size / 2);
            at.scale(wide / image.getWidth(), size / image.getHeight());
            g.drawImage(image, at, null);
        }));
        g.dispose();
    }

    /** Draws a picture in the real pixels of the screen, so it is sharp also at 125% or 150%. */
    private static void place(Graphics2D g, BufferedImage full, String name, double x, double y, double wide,
                              double high) {
        double zoom = Math.max(0.1, Math.abs(g.getTransform().getScaleX()));
        int width = Math.max(1, (int) Math.round(wide * zoom));
        int height = Math.max(1, (int) Math.round(high * zoom));
        BufferedImage image = sized(full, name, width, height);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.scale(wide / image.getWidth(), high / image.getHeight());
        g.drawImage(image, at, null);
    }

    /**
     * The piece of the 3D table. A jellyfish looks the same from all sides, so one picture is
     * enough for every place of the camera.
     *
     * @param home       true for a piece that reached home: it wears a crown of pearls
     * @param resolution pixels per table unit
     * @return the sprite, or empty if the picture is missing (the table then shows a pawn)
     */
    static Optional<Sprite> sprite(PlayerColor color, boolean home, int resolution) {
        String view = home ? "home" : "table";
        return picture(color, view).map(full -> {
            double scale = Math.min(1, resolution / TABLE_SCALE);
            BufferedImage image = sized(full, file(color, view), (int) Math.round(full.getWidth() * scale),
                    (int) Math.round(full.getHeight() * scale));
            double real = image.getWidth() / (double) full.getWidth();
            return Sprite.of(image, FOOT_X * real, FOOT_Y * real, TABLE_SCALE * real);
        });
    }
}
