package Controller;

import View.BeachTheme;
import View.DiceChoice;
import View.ForestTheme;
import View.ThemeManager;
import View.ThemeView;
import View.WoodTheme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests of choosing the theme at the start of a new game (FR-UI-09). */
class ThemeControllerTest {

    @TempDir
    Path folder;

    private int wentBack;
    private int wentToSetup;

    private ThemeManager themes() {
        return new ThemeManager(List.of(new WoodTheme(), new ForestTheme(), new BeachTheme()),
                folder.resolve(ThemeManager.FILE_NAME));
    }

    private ThemeController controller(ThemeView view, ThemeManager themes) {
        DiceChoice dice = new DiceChoice(folder.resolve(ThemeManager.FILE_NAME));
        return new ThemeController(view, themes, dice, () -> wentBack++, () -> wentToSetup++);
    }

    @Test
    void theScreenOpensWithEveryThemeAndNoneChosen() {
        ThemeView view = new ThemeView();

        controller(view, themes()).open();

        assertEquals(List.of(WoodTheme.ID, ForestTheme.ID, BeachTheme.ID), view.getThemeIds());
        assertNull(view.getChosenId());
    }

    @Test
    void nextSwitchesTheGameToTheChosenThemeAndOpensTheSetup() {
        ThemeView view = new ThemeView();
        ThemeManager themes = themes();
        ThemeController controller = controller(view, themes);
        controller.open();
        view.choose(ForestTheme.ID);

        controller.useChosenTheme();

        assertEquals(ForestTheme.ID, themes.current().id());
        assertEquals(1, wentToSetup);
        assertEquals(0, wentBack);
    }

    @Test
    void withoutAChosenThemeNextDoesNothing() {
        ThemeView view = new ThemeView();
        ThemeManager themes = themes();
        ThemeController controller = controller(view, themes);
        controller.open();

        controller.useChosenTheme();

        assertEquals(WoodTheme.ID, themes.current().id());
        assertEquals(0, wentToSetup);
    }

    @Test
    void theChosenThemeIsStillUsedAfterARestart() {
        ThemeView view = new ThemeView();
        ThemeController controller = controller(view, themes());
        controller.open();
        view.choose(ForestTheme.ID);
        controller.useChosenTheme();

        assertEquals(ForestTheme.ID, themes().current().id());
    }

    @Test
    void choosingACardWithoutPressingNextChangesNothing() {
        ThemeView view = new ThemeView();
        ThemeManager themes = themes();
        controller(view, themes).open();

        view.choose(ForestTheme.ID);

        assertEquals(WoodTheme.ID, themes.current().id());
        assertEquals(0, wentToSetup);
    }
}
