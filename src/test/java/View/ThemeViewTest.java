package View;

import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the "Choose a theme" screen, the first step of a new game (FR-UI-09). */
class ThemeViewTest {

    private final List<Theme> themes = List.of(new WoodTheme(), new ForestTheme(), new BeachTheme());

    @Test
    void thereIsOneCardForEveryThemeInOrder() {
        ThemeView view = new ThemeView();

        view.showThemes(themes);

        assertEquals(List.of(WoodTheme.ID, ForestTheme.ID, BeachTheme.ID), view.getThemeIds());
    }

    @Test
    void noCardIsChosenWhenTheScreenOpens() {
        ThemeView view = new ThemeView();

        view.showThemes(themes);

        assertNull(view.getChosenId());
    }

    @Test
    void nextIsDisabledUntilACardIsChosen() {
        ThemeView view = new ThemeView();
        view.showThemes(themes);
        assertFalse(view.isNextEnabled());

        view.choose(ForestTheme.ID);

        assertTrue(view.isNextEnabled());
    }

    @Test
    void openingTheScreenAgainForgetsTheLastChoice() {
        ThemeView view = new ThemeView();
        view.showThemes(themes);
        view.choose(WoodTheme.ID);

        view.showThemes(themes);

        assertNull(view.getChosenId());
        assertFalse(view.isNextEnabled());
        assertEquals(3, view.getThemeIds().size());
    }

    @Test
    void choosingAnotherCardLeavesOnlyThatCardChosen() {
        ThemeView view = new ThemeView();
        view.showThemes(themes);
        view.choose(ForestTheme.ID);

        view.choose(WoodTheme.ID);

        assertEquals(WoodTheme.ID, view.getChosenId());
    }

    @Test
    void choosingAnUnknownThemeChoosesNothing() {
        ThemeView view = new ThemeView();
        view.showThemes(themes);

        view.choose("neon");

        assertNull(view.getChosenId());
        assertFalse(view.isNextEnabled());
    }

    @Test
    void everyThemeCanDrawItsPreview() {
        for (Theme theme : themes) {
            BufferedImage image = new BufferedImage(234, 156, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            ThemePreview preview = new ThemePreview(theme);
            preview.setSize(234, 156);
            preview.paint(g);
            g.dispose();
            assertTrue(Arrays.stream(image.getRGB(0, 0, 234, 156, null, 0, 234)).distinct().count() > 500, theme.id());
        }
    }
}
