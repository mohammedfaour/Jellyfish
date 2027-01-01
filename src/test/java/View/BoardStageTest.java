package View;

import org.junit.jupiter.api.Test;

import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the turning board in the middle of the "Choose a theme" screen (bonus, FR-UI-09). */
class BoardStageTest {

    private static final int W = 480;
    private static final int H = 440;

    private static BoardStage stage(Theme theme) {
        BoardStage stage = new BoardStage();
        stage.setSize(W, H);
        stage.setTheme(theme);
        return stage;
    }

    private static int[] picture(BoardStage stage) {
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        stage.paint(g);
        g.dispose();
        return image.getRGB(0, 0, W, H, null, 0, W);
    }

    private static void layOut(Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof Container inside) {
                layOut(inside);
            }
        }
    }

    @Test
    void everyThemeShowsItsOwnBoard() {
        Set<Integer> pictures = new HashSet<>();
        for (Theme theme : ThemeManager.get().themes()) {
            pictures.add(Arrays.hashCode(picture(stage(theme))));
        }
        assertEquals(ThemeManager.get().themes().size(), pictures.size());
    }

    @Test
    void theBoardStaysInsideTheStageAtEveryAngle() {
        BoardStage stage = stage(new WoodTheme());
        for (int degrees = 0; degrees < 360; degrees += 15) {
            stage.setAngle(Math.toRadians(degrees));
            int[] pixels = picture(stage);
            for (int y = 0; y < H; y++) {
                assertTrue(pixels[y * W] >>> 24 < 200 && pixels[y * W + W - 1] >>> 24 < 200, degrees + " degrees");
            }
            for (int x = 0; x < W; x++) {
                assertTrue(pixels[x] >>> 24 < 200, degrees + " degrees");
            }
        }
    }

    @Test
    void turningTheBoardChangesThePicture() {
        BoardStage stage = stage(new JellyfishTheme());
        int[] before = picture(stage);

        stage.setAngle(1.5);

        assertFalse(Arrays.equals(before, picture(stage)));
    }

    @Test
    void theChosenDieLiesInFrontOfTheBoard() {
        ThemeView view = new ThemeView();
        view.getStage().setSize(W, H);
        int[] classic = picture(view.getStage());

        view.getDicePicker().choose(DiceDesign.RUBY);

        assertFalse(Arrays.equals(classic, picture(view.getStage())));
    }

    @Test
    void theBoardTurnsOnlyWhileItIsOnTheScreen() {
        BoardStage stage = stage(new ForestTheme());
        assertFalse(stage.isTurning());

        stage.addNotify();
        assertTrue(stage.isTurning());

        stage.removeNotify();
        assertFalse(stage.isTurning());
    }

    @Test
    void lookingAtAThemeDoesNotChangeTheThemeOfTheGame() {
        String before = ThemeManager.get().current().id();
        ThemeView view = new ThemeView();
        view.showThemes(ThemeManager.get().themes());

        for (Theme theme : ThemeManager.get().themes()) {
            view.choose(theme.id());
            assertEquals(before, ThemeManager.get().current().id());
        }
    }

    @Test
    void theTilesDoNotGetTallInABigWindow() {
        ThemeView view = new ThemeView();
        view.showThemes(ThemeManager.get().themes());
        view.setSize(2560, 1400);
        layOut(view);

        for (DiceDesign design : DiceDesign.values()) {
            assertTrue(view.getDicePicker().getCard(design).getHeight() <= 100);
        }
    }
}
