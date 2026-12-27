package View;

import Model.PlayerColor;
import Model.QuestionLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of choosing, saving and loading the theme (FR-UI-09). */
class ThemeManagerTest {

    @TempDir
    Path folder;

    private final Theme forest = new ForestTheme();
    private final Theme second = new NamedTheme("second");

    private ThemeManager manager(Path file) {
        return new ThemeManager(List.of(forest, second), file);
    }

    @Test
    void withoutASettingsFileTheFirstThemeIsUsed() {
        ThemeManager themes = manager(folder.resolve(ThemeManager.FILE_NAME));

        assertSame(forest, themes.current());
    }

    @Test
    void selectingAThemeMakesItTheCurrentTheme() {
        ThemeManager themes = manager(folder.resolve(ThemeManager.FILE_NAME));

        themes.select("second");

        assertSame(second, themes.current());
    }

    @Test
    void theChosenThemeIsStillChosenWhenTheGameStartsAgain() {
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        manager(file).select("second");

        ThemeManager restarted = manager(file);

        assertSame(second, restarted.current());
    }

    @Test
    void aSettingsFileWithAnUnknownThemeFallsBackToTheDefault() throws IOException {
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        Files.writeString(file, "theme=neon\n", StandardCharsets.UTF_8);

        assertSame(forest, manager(file).current());
    }

    @Test
    void theClassicChoiceOfAnOlderVersionOpensTheWoodTheme() throws IOException {
        // The Classic theme was replaced by Sea and beach; an old settings file still says "classic".
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        Files.writeString(file, "theme=classic\n", StandardCharsets.UTF_8);

        ThemeManager themes = new ThemeManager(
                List.of(new WoodTheme(), new ForestTheme(), new BeachTheme()), file);

        assertEquals(WoodTheme.ID, themes.current().id());
    }

    @Test
    void aDamagedSettingsFileDoesNotStopTheGame() throws IOException {
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        // A lone backslash-u with no hex digits makes Properties.load fail.
        Files.writeString(file, "theme=\\u12", StandardCharsets.UTF_8);

        assertSame(forest, manager(file).current());
    }

    @Test
    void selectingAnUnknownThemeIsRefusedAndKeepsTheCurrentTheme() {
        ThemeManager themes = manager(folder.resolve(ThemeManager.FILE_NAME));

        assertThrows(IllegalArgumentException.class, () -> themes.select("neon"));
        assertSame(forest, themes.current());
    }

    @Test
    void listenersAreToldAboutTheNewTheme() {
        ThemeManager themes = manager(folder.resolve(ThemeManager.FILE_NAME));
        List<Theme> told = new ArrayList<>();
        themes.addListener(told::add);

        themes.select("second");

        assertEquals(List.of(second), told);
    }

    @Test
    void selectingTheCurrentThemeAgainTellsNoListenerAndWritesNoFile() {
        Path file = folder.resolve(ThemeManager.FILE_NAME);
        ThemeManager themes = manager(file);
        List<Theme> told = new ArrayList<>();
        themes.addListener(told::add);

        themes.select(ForestTheme.ID);

        assertTrue(told.isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test
    void aRemovedListenerIsNotToldAnyMore() {
        ThemeManager themes = manager(folder.resolve(ThemeManager.FILE_NAME));
        List<Theme> told = new ArrayList<>();
        java.util.function.Consumer<Theme> listener = told::add;
        themes.addListener(listener);
        themes.removeListener(listener);

        themes.select("second");

        assertTrue(told.isEmpty());
    }

    @Test
    void aSettingsFileThatCannotBeWrittenStillChangesTheTheme() {
        // The "file" is a folder, so saving fails - the choice must still apply now.
        ThemeManager themes = manager(folder);

        themes.select("second");

        assertSame(second, themes.current());
    }

    @Test
    void twoThemesWithTheSameIdAreRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new ThemeManager(List.of(forest, new ForestTheme()), null));
    }

    @Test
    void anEmptyListOfThemesIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ThemeManager(List.of(), null));
    }

    @Test
    void themesAreListedWithTheDefaultFirst() {
        assertEquals(List.of(forest, second), manager(null).themes());
    }

    /** A theme that draws nothing, used only to have a second choice. */
    private static final class NamedTheme implements Theme {
        private final String id;

        NamedTheme(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String displayName() {
            return id;
        }

        @Override
        public void paintBackground(Graphics2D g, int width, int height) {
        }

        @Override
        public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        }

        @Override
        public void paintSquare(Graphics2D g, SquareInfo square, Rectangle bounds) {
        }

        @Override
        public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        }

        @Override
        public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        }

        @Override
        public void paintPiece(Graphics2D g, PlayerColor color, Rectangle bounds, boolean highlighted) {
        }

        @Override
        public void paintDoubleBlock(Graphics2D g, Rectangle bounds) {
        }

        @Override
        public Color playerColor(PlayerColor color) {
            return Color.BLACK;
        }

        @Override
        public Color playerLight(PlayerColor color) {
            return Color.WHITE;
        }

        @Override
        public Color questionColor(QuestionLevel level) {
            return Color.GRAY;
        }
    }
}
