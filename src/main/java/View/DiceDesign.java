package View;

import View.board3d.DieLook;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * The designs of the dice that the players choose from before a game (bonus, FR-UI-12 proposed).
 * There is one pair of dice on the table, so one design is chosen for everyone, like the theme.
 * The design is only for the regular die: the Boost and UltraBoost die is gold in all of them.
 */
public enum DiceDesign {

    /** The dice of the theme in use: cream and brown on wood, white and navy on the beach ... */
    CLASSIC("Classic", DieLook.CLASSIC, null, null, null, null),
    NIGHT("Night", DieLook.NIGHT, new Color(62, 63, 78), new Color(24, 24, 32), new Color(10, 10, 14),
            new Color(244, 244, 240)),
    RUBY("Ruby", DieLook.RUBY, new Color(214, 40, 60), new Color(160, 14, 36), new Color(84, 6, 20),
            new Color(255, 248, 244)),
    EMERALD("Emerald", DieLook.EMERALD, new Color(22, 128, 78), new Color(6, 86, 52), new Color(3, 48, 30),
            new Color(246, 252, 247)),
    MARBLE("Marble", DieLook.MARBLE, new Color(243, 242, 240), new Color(150, 154, 165), new Color(74, 78, 90),
            new Color(30, 32, 40));

    /** The marble's picture is bigger than the die, so it is sharp on a scaled screen too. */
    private static final int TEXTURE = 140;

    private final String displayName;
    private final DieLook look;
    private final Color light;
    private final Color dark;
    private final Color edge;
    private final Color dots;
    private BufferedImage texture;

    /**
     * @param light the colour where the light falls (for marble: the stone)
     * @param dark  the colour on the other side (for marble: the veins)
     */
    DiceDesign(String displayName, DieLook look, Color light, Color dark, Color edge, Color dots) {
        this.displayName = displayName;
        this.look = look;
        this.light = light;
        this.dark = dark;
        this.edge = edge;
        this.dots = dots;
    }

    /** @return the name the players see, e.g. "Night" */
    public String displayName() {
        return displayName;
    }

    /** @return the short name in the settings file, e.g. "night" */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the design with this short name, or the classic one if there is none */
    public static DiceDesign byId(String id) {
        for (DiceDesign design : values()) {
            if (design.id().equals(id)) {
                return design;
            }
        }
        return CLASSIC;
    }

    /** @return what the die is made of on the 3D table */
    DieLook look() {
        return look;
    }

    /**
     * Draws the regular die of the flat board.
     *
     * @param value the value shown, or 0 before the first roll
     * @param theme the theme in use, which draws the classic die itself
     */
    void paint(Graphics2D g, Rectangle bounds, int value, Theme theme) {
        if (this == CLASSIC) {
            theme.paintDie(g, bounds, value, false);
            return;
        }
        Graphics2D own = (Graphics2D) g.create();
        own.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        DieDrawing.paint(own, bounds, value, false, body(bounds), edge, dots,
                theme.titleFont(bounds.height * 0.5f), 4);
        own.dispose();
    }

    private Paint body(Rectangle b) {
        int size = Math.min(b.width, b.height);
        if (this == MARBLE) {
            return new TexturePaint(marble(), new Rectangle(b.x, b.y, size, size));
        }
        return new GradientPaint(b.x, b.y, light, b.x + size, b.y + size, dark);
    }

    /** The same veins as on the 3D die, seen from above. */
    private synchronized BufferedImage marble() {
        if (texture == null) {
            BufferedImage image = new BufferedImage(TEXTURE, TEXTURE, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < TEXTURE; y++) {
                for (int x = 0; x < TEXTURE; x++) {
                    double vein = DieLook.vein(2.0 * x / TEXTURE - 1, 1 - 2.0 * y / TEXTURE, 1);
                    image.setRGB(x, y, new Color(mix(light.getRed(), dark.getRed(), vein),
                            mix(light.getGreen(), dark.getGreen(), vein),
                            mix(light.getBlue(), dark.getBlue(), vein)).getRGB());
                }
            }
            texture = image;
        }
        return texture;
    }

    private static int mix(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }
}
