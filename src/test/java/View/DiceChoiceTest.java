package View;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for remembering the chosen dice (bonus, FR-UI-12 proposed). */
class DiceChoiceTest {

    @TempDir
    Path folder;

    private Path file() {
        return folder.resolve("settings.properties");
    }

    @Test
    void theFirstGameHasTheClassicDice() {
        assertEquals(DiceDesign.CLASSIC, new DiceChoice(file()).current());
    }

    @Test
    void theNextGameStartsWithTheSameDice() {
        new DiceChoice(file()).select(DiceDesign.MARBLE);

        assertEquals(DiceDesign.MARBLE, new DiceChoice(file()).current());
    }

    @Test
    void theOtherSettingsAreKept() {
        SettingsFile.save(file(), ThemeManager.THEME_KEY, "beach");

        new DiceChoice(file()).select(DiceDesign.RUBY);

        assertEquals("beach", SettingsFile.load(file()).getProperty(ThemeManager.THEME_KEY));
    }

    @Test
    void anUnknownDesignInTheFileGivesTheClassicDice() throws IOException {
        Files.writeString(file(), "dice=glass\n");

        assertEquals(DiceDesign.CLASSIC, new DiceChoice(file()).current());
    }

    @Test
    void choosingTheSameDiceWritesNothing() {
        new DiceChoice(file()).select(DiceDesign.CLASSIC);

        assertFalse(Files.exists(file()));
    }

    @Test
    void noDesignIsRefused() {
        DiceChoice choice = new DiceChoice(file());

        assertThrows(IllegalArgumentException.class, () -> choice.select(null));
        assertEquals(DiceDesign.CLASSIC, choice.current());
    }
}
