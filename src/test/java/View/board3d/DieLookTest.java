package View.board3d;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the looks of the dice on the 3D table (bonus, FR-UI-12 proposed). */
class DieLookTest {

    private static final List<DieLook> DESIGNS = List.of(DieLook.CLASSIC, DieLook.NIGHT, DieLook.RUBY,
            DieLook.EMERALD, DieLook.MARBLE);
    private static final int[] FACES = {3, 4, 5, 2, 1, 6};
    private static final double[] STRAIGHT = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    /** A quarter of a turn: the die's own x axis points along the table's y axis. */
    private static final double[] TURNED = {0, -1, 0, 1, 0, 0, 0, 0, 1};

    private static double brightness(Color c) {
        return 0.2126 * Shader.toLinear(c.getRed()) + 0.7152 * Shader.toLinear(c.getGreen())
                + 0.0722 * Shader.toLinear(c.getBlue());
    }

    private static double contrast(Color a, Color b) {
        double light = Math.max(brightness(a), brightness(b)), dark = Math.min(brightness(a), brightness(b));
        return (light + 0.05) / (dark + 0.05);
    }

    private static double[] colourAt(DieLook look, double[] rot, double x, double y, double z) {
        Shader.Surface s = new Shader.Surface();
        new PieceScenes.Die(rot, FACES, look).material(PieceScenes.M_DIE, 0, x, y, z, s);
        return new double[] {s.r, s.g, s.b};
    }

    @Test
    void thePipsAreEasyToReadOnEveryDesign() {
        for (DieLook look : DESIGNS) {
            assertTrue(contrast(look.rolling(), look.rollingPips()) >= 4.5,
                    DESIGNS.indexOf(look) + ": " + contrast(look.rolling(), look.rollingPips()));
        }
    }

    /**
     * Regression: the Boost die was gold while it rolled and dark brown after it stopped, with
     * dark red pips on it.
     */
    @Test
    void aDieKeepsItsColourWhenItStops() {
        List<DieLook> all = new ArrayList<>(DESIGNS);
        all.add(DieLook.GOLD);
        Camera3D camera = Camera3D.fitting(0, 30, 2.3, 986, 635);
        double h = PieceScenes.DIE_HALF;
        double[] right = camera.right(), up = camera.up();
        for (DieLook look : all) {
            Sprite die = Sprite.render(new PieceScenes.Die(STRAIGHT, FACES, look), camera, 600, h * 1.8, -h * 1.8, h * 1.8);
            List<List<Integer>> seen = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            for (double x = -0.8; x <= 0.8; x += 0.05) {
                for (double y = 0.3; y <= 0.8; y += 0.05) {     // the top, beside its one pip
                    int rgb = die.image.getRGB(
                            (int) Math.round(die.anchorX + h * (x * right[0] + y * right[1] + right[2]) * 600),
                            (int) Math.round(die.anchorY - h * (x * up[0] + y * up[1] + up[2]) * 600));
                    for (int i = 0; i < 3; i++) {
                        seen.get(i).add(rgb >> (16 - 8 * i) & 255);
                    }
                }
            }
            int[] rolling = {look.rolling().getRed(), look.rolling().getGreen(), look.rolling().getBlue()};
            for (int i = 0; i < 3; i++) {
                seen.get(i).sort(null);
                int stopped = seen.get(i).get(seen.get(i).size() / 2);
                assertEquals(rolling[i], stopped, 24, "look " + all.indexOf(look) + ", colour " + i);
            }
        }
    }

    @Test
    void theVeinsOfTheMarbleTurnWithTheDie() {
        double h = PieceScenes.DIE_HALF;
        for (double a = -0.9; a < 1; a += 0.3) {
            for (double b = -0.9; b < 1; b += 0.3) {
                // the place (a, b) on the top of the die, before and after a quarter of a turn
                assertArrayEquals(colourAt(DieLook.MARBLE, STRAIGHT, a * h, b * h, h),
                        colourAt(DieLook.MARBLE, TURNED, -b * h, a * h, h), 1e-9);
            }
        }
    }

    @Test
    void onlyTheMarbleHasVeins() {
        for (DieLook look : DESIGNS) {
            double darkest = 1, lightest = 0;
            for (double a = -1; a <= 1; a += 0.05) {
                double green = colourAt(look, STRAIGHT, a * PieceScenes.DIE_HALF, 0.02, PieceScenes.DIE_HALF)[1];
                darkest = Math.min(darkest, green);
                lightest = Math.max(lightest, green);
            }
            if (look == DieLook.MARBLE) {
                assertTrue(lightest - darkest > 0.3, "the veins can be seen: " + darkest + " to " + lightest);
            } else {
                assertEquals(lightest, darkest);
            }
        }
    }
}
