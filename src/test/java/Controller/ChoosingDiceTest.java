package Controller;

import View.BeachTheme;
import View.DiceChoice;
import View.DiceDesign;
import View.ThemeManager;
import View.ThemeView;
import View.WoodTheme;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests of choosing the dice at the start of a new game (bonus, FR-UI-12 proposed). */
class ChoosingDiceTest {

    @TempDir
    Path folder;

    private final ThemeView view = new ThemeView();
    private DiceChoice dice;
    private ThemeController controller;

    @BeforeEach
    void openTheScreen() {
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        dice = new DiceChoice(file);
        controller = new ThemeController(view, new ThemeManager(List.of(new WoodTheme(), new BeachTheme()), file),
                dice, () -> { }, () -> { });
        controller.open();
    }

    @Test
    void theClassicDiceAreChosenAtFirst() {
        assertEquals(DiceDesign.CLASSIC, view.getDicePicker().getChosen());
    }

    @Test
    void nextUsesTheChosenDiceAndTheNextGameOffersThemAgain() {
        view.choose(BeachTheme.ID);
        view.getDicePicker().choose(DiceDesign.RUBY);

        controller.useChosenTheme();

        assertEquals(DiceDesign.RUBY, dice.current());
        assertEquals(DiceDesign.RUBY, new DiceChoice(folder.resolve(ThemeManager.FILE_NAME)).current());
        controller.open();
        assertEquals(DiceDesign.RUBY, view.getDicePicker().getChosen());
    }

    @Test
    void leavingTheScreenChangesNothing() {
        view.getDicePicker().choose(DiceDesign.NIGHT);

        controller.useChosenTheme();        // no theme is chosen, so Next does nothing
        controller.open();

        assertEquals(DiceDesign.CLASSIC, dice.current());
        assertEquals(DiceDesign.CLASSIC, view.getDicePicker().getChosen());
    }
}
