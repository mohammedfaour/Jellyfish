package Controller;

import Model.Difficulty;
import Model.GameHistory;
import View.StatisticsView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the Player Statistics screen with a real history file (bonus, FR-H-08 proposed). */
class StatisticsControllerTest {

    private static final LocalDateTime ENDED = LocalDateTime.of(2026, 12, 29, 20, 0, 0);

    @TempDir
    Path folder;

    private final StatisticsView view = new StatisticsView();
    private GameHistory history;
    private StatisticsController controller;
    private int backToMenu;

    @BeforeEach
    void createController() {
        history = new GameHistory(folder.resolve(GameHistory.FILE_NAME));
        controller = new StatisticsController(view, history, () -> backToMenu++);
    }

    private void save(Difficulty level, String... placeNames) throws IOException {
        history.save(level, List.of(placeNames), ENDED, Duration.ofMinutes(20));
    }

    @Test
    void openingShowsThePlayersOfTheSavedGames() throws IOException {
        save(Difficulty.EASY, "Dana", "Noy");
        save(Difficulty.HARD, "Dana", "Omar");

        controller.open();

        assertEquals(3, view.getRowCount());
        assertEquals("Dana", view.getCell(0, 1));
        assertEquals("2", view.getCell(0, 3));
        assertTrue(view.getWarning().isBlank());
    }

    @Test
    void aGameThatEndedSinceTheLastTimeIsCounted() throws IOException {
        save(Difficulty.EASY, "Dana", "Noy");
        controller.open();
        save(Difficulty.EASY, "Dana", "Noy");
        controller.open();

        assertEquals("2", view.getCell(0, 2));
    }

    @Test
    void choosingALevelCountsOnlyItsGames() throws IOException {
        save(Difficulty.EASY, "Dana", "Noy");
        save(Difficulty.HARD, "Omar", "Noy");
        controller.open();

        view.setLevel(Difficulty.HARD);
        assertEquals(2, view.getRowCount());
        assertEquals("Omar", view.getCell(0, 1));

        view.setLevel(Difficulty.MEDIUM);
        assertEquals(0, view.getRowCount());

        view.setLevel(null);
        assertEquals(3, view.getRowCount());
    }

    @Test
    void openingAgainStartsWithAllTheLevels() throws IOException {
        save(Difficulty.EASY, "Dana", "Noy");
        controller.open();
        view.setLevel(Difficulty.HARD);

        controller.open();

        assertEquals(2, view.getRowCount());
    }

    @Test
    void withoutAHistoryFileThereAreNoPlayersAndNoFileIsMade() {
        controller.open();

        assertEquals(0, view.getRowCount());
        assertTrue(view.getEmptyText().startsWith("No finished games"));
        assertFalse(Files.exists(history.getFile()), "looking at the statistics writes nothing");
    }

    @Test
    void aDamagedRowIsSkippedWithAWarningAndTheFileStaysTheSame() throws IOException {
        save(Difficulty.EASY, "Dana", "Noy");
        Files.writeString(history.getFile(), "this is not a game\n", StandardCharsets.UTF_8,
                StandardOpenOption.APPEND);
        byte[] before = Files.readAllBytes(history.getFile());

        controller.open();

        assertEquals(2, view.getRowCount());
        assertTrue(view.getWarning().contains("1 saved game"));
        assertArrayEquals(before, Files.readAllBytes(history.getFile()));
    }

    @Test
    void aWrongHeaderIsExplainedAlsoAfterChoosingALevel() throws IOException {
        Files.writeString(history.getFile(), "some,other,file\n1,2,3\n", StandardCharsets.UTF_8);

        controller.open();
        assertTrue(view.getEmptyText().contains("expected header"));

        view.setLevel(Difficulty.EASY);
        assertTrue(view.getEmptyText().contains("expected header"), "the reason must not disappear");
    }

    @Test
    void backToMenuGoesBack() {
        view.pressMenu();
        assertEquals(1, backToMenu);
    }
}
