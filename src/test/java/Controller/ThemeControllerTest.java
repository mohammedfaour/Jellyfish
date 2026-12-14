package Controller;

import View.ClassicTheme;
import View.ThemeManager;
import View.ThemeView;
import View.WoodTheme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests of the "Choose a theme" screen's controller (FR-UI-09). */
class ThemeControllerTest {

    @TempDir
    Path folder;

    private int leftScreen;

    private ThemeManager themes() {
        return new ThemeManager(List.of(new WoodTheme(), new ClassicTheme()),
                folder.resolve(ThemeManager.FILE_NAME));
    }

    @Test
    void openingTheScreenShowsEveryThemeWithTheOneInUseChosen() {
        ThemeView view = new ThemeView();
        new ThemeController(view, themes(), () -> leftScreen++).open();

        assertEquals(List.of(WoodTheme.ID, ClassicTheme.ID), view.getThemeIds());
        assertEquals(WoodTheme.ID, view.getChosenId());
    }

    @Test
    void usingTheChosenThemeSwitchesTheGameAndLeavesTheScreen() {
        ThemeView view = new ThemeView();
        ThemeManager themes = themes();
        ThemeController controller = new ThemeController(view, themes, () -> leftScreen++);
        controller.open();
        view.choose(ClassicTheme.ID);

        controller.useChosenTheme();

        assertEquals(ClassicTheme.ID, themes.current().id());
        assertEquals(1, leftScreen);
    }

    @Test
    void theNewThemeIsStillUsedAfterARestart() {
        ThemeView view = new ThemeView();
        ThemeController controller = new ThemeController(view, themes(), () -> leftScreen++);
        controller.open();
        view.choose(ClassicTheme.ID);
        controller.useChosenTheme();

        assertEquals(ClassicTheme.ID, themes().current().id());
    }

    @Test
    void choosingACardWithoutPressingUseChangesNothing() {
        ThemeView view = new ThemeView();
        ThemeManager themes = themes();
        new ThemeController(view, themes, () -> leftScreen++).open();

        view.choose(ClassicTheme.ID);

        assertEquals(WoodTheme.ID, themes.current().id());
        assertEquals(0, leftScreen);
    }
}
