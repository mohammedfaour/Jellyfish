package View;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Tests that the dice beside the flat board have the chosen design (bonus, FR-UI-12 proposed). */
class DieViewTest {

    private static final int WIDTH = 70;
    private static final int HEIGHT = 74;

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
    }

    private static int[] shown(boolean multiplier, DiceDesign design, int value) {
        DieView die = new DieView(multiplier);
        die.setDice(() -> design);
        die.setSize(WIDTH, HEIGHT);
        die.setValue(value);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        die.paint(g);
        g.dispose();
        return pixels(image);
    }

    @ParameterizedTest
    @EnumSource(DiceDesign.class)
    void theRegularDieHasTheChosenDesign(DiceDesign design) {
        BufferedImage expected = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = expected.createGraphics();
        design.paint(g, new Rectangle(0, 0, WIDTH, HEIGHT), 4, ThemeManager.get().current());
        g.dispose();

        assertArrayEquals(pixels(expected), shown(false, design, 4));
    }

    @ParameterizedTest
    @EnumSource(DiceDesign.class)
    void theBoostDieStaysGoldInEveryDesign(DiceDesign design) {
        assertArrayEquals(shown(true, DiceDesign.CLASSIC, 3), shown(true, design, 3));
    }
}
