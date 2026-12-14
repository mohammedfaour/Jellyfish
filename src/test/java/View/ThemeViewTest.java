package View;

import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests of the "Choose a theme" screen (FR-UI-09). */
class ThemeViewTest {

    private final List<Theme> themes = List.of(new WoodTheme(), new ClassicTheme());

    @Test
    void thereIsOneCardForEveryThemeInOrder() {
        ThemeView view = new ThemeView();

        view.showThemes(themes, WoodTheme.ID);

        assertEquals(List.of(WoodTheme.ID, ClassicTheme.ID), view.getThemeIds());
    }

    @Test
    void theThemeInUseIsChosenWhenTheScreenOpens() {
        ThemeView view = new ThemeView();

        view.showThemes(themes, ClassicTheme.ID);

        assertEquals(ClassicTheme.ID, view.getChosenId());
    }

    @Test
    void choosingAnotherCardLeavesOnlyThatCardChosen() {
        ThemeView view = new ThemeView();
        view.showThemes(themes, ClassicTheme.ID);

        view.choose(WoodTheme.ID);

        assertEquals(WoodTheme.ID, view.getChosenId());
    }

    @Test
    void openingTheScreenAgainDoesNotAddCardsTwice() {
        ThemeView view = new ThemeView();
        view.showThemes(themes, WoodTheme.ID);

        view.showThemes(themes, WoodTheme.ID);

        assertEquals(2, view.getThemeIds().size());
    }

    @Test
    void anUnknownThemeInUseLeavesNoCardChosen() {
        ThemeView view = new ThemeView();

        view.showThemes(themes, "neon");

        assertNull(view.getChosenId());
    }

    @Test
    void everyThemeCanDrawItsPreview() {
        for (Theme theme : themes) {
            BufferedImage image = new BufferedImage(234, 156, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            ThemePreview.paintScene(g, theme, 26);
            g.dispose();
        }
    }
}
