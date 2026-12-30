package View;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the dice designs as the flat board draws them (bonus, FR-UI-12 proposed). */
class DiceDesignTest {

    private static final Rectangle PLACE = new Rectangle(0, 0, 70, 74);

    private interface Drawing {
        void on(Graphics2D g);
    }

    private static BufferedImage picture(Drawing drawing) {
        BufferedImage image = new BufferedImage(PLACE.width, PLACE.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        drawing.on(g);
        g.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static double brightness(int rgb) {
        double[] part = new double[3];
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> (16 - 8 * i) & 255) / 255.0;
            part[i] = c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * part[0] + 0.7152 * part[1] + 0.0722 * part[2];
    }

    @Test
    void theClassicDieIsTheOneOfTheTheme() {
        for (Theme theme : new Theme[] {new WoodTheme(), new ForestTheme(), new BeachTheme()}) {
            assertArrayEquals(pixels(picture(g -> theme.paintDie(g, PLACE, 5, false))),
                    pixels(picture(g -> DiceDesign.CLASSIC.paint(g, PLACE, 5, theme))), theme.id());
        }
    }

    @Test
    void everyDesignLooksDifferent() {
        Theme theme = new WoodTheme();
        Set<Integer> bodies = new HashSet<>();
        for (DiceDesign design : DiceDesign.values()) {
            bodies.add(picture(g -> design.paint(g, PLACE, 1, theme)).getRGB(18, 34));
        }
        assertEquals(DiceDesign.values().length, bodies.size());
    }

    /** The middle dot of a 1 against the stone or paint all around it, also on a marble vein. */
    @ParameterizedTest
    @EnumSource(DiceDesign.class)
    void theDotsAreEasyToRead(DiceDesign design) {
        BufferedImage one = picture(g -> design.paint(g, PLACE, 1, new WoodTheme()));
        double dot = brightness(one.getRGB(35, 35));
        double weakest = 99;
        for (int angle = 0; angle < 360; angle += 5) {
            double around = brightness(one.getRGB((int) Math.round(35 + 11 * Math.cos(Math.toRadians(angle))),
                    (int) Math.round(35 + 11 * Math.sin(Math.toRadians(angle)))));
            weakest = Math.min(weakest, (Math.max(dot, around) + 0.05) / (Math.min(dot, around) + 0.05));
        }
        assertTrue(weakest >= 4.5, design + ": " + weakest);
    }

    @Test
    void aDesignIsFoundByItsShortName() {
        for (DiceDesign design : DiceDesign.values()) {
            assertEquals(design, DiceDesign.byId(design.id()));
        }
        assertEquals(DiceDesign.CLASSIC, DiceDesign.byId("glass"));
        assertEquals(DiceDesign.CLASSIC, DiceDesign.byId(null));
    }

    @Test
    void aDieWithoutARollShowsNoDots() {
        BufferedImage empty = picture(g -> DiceDesign.NIGHT.paint(g, PLACE, 0, new WoodTheme()));

        assertTrue(brightness(empty.getRGB(16, 16)) < 0.1, "no dot in the corner: "
                + new Color(empty.getRGB(16, 16)));
    }
}
