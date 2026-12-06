package Controller;

import Model.Difficulty;
import Model.GameRecord;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for turning saved games into rows of the Game History table (FR-H-03, FR-H-04). */
class HistoryControllerTest {

    private static final LocalDateTime ENDED = LocalDateTime.of(2026, 10, 19, 12, 1, 0);

    @Test
    void fourPlayerGameGivesTheEightCsvFieldsInOrder() {
        GameRecord record = new GameRecord(1, Difficulty.HARD, ENDED,
                List.of("Mor", "Noy", "Safa", "Muhammed"), Duration.ofSeconds(3904));

        String[] row = HistoryController.toRows(List.of(record)).get(0);

        assertArrayEquals(new String[] {"1", "hard", "19/10/2026;12:01:00",
            "Mor", "Noy", "Safa", "Muhammed", "01:05:04"}, row);
    }

    @Test
    void unusedPlacesOfATwoPlayerGameAreEmpty() {
        GameRecord record = new GameRecord(7, Difficulty.EASY, ENDED,
                List.of("Dana", "Omar"), Duration.ofMinutes(12));

        String[] row = HistoryController.toRows(List.of(record)).get(0);

        assertEquals("Dana", row[3]);
        assertEquals("Omar", row[4]);
        assertEquals("", row[5]);
        assertEquals("", row[6]);
        assertEquals("00:12:00", row[7]);
    }

    @Test
    void rowsKeepTheOrderOfTheFile() {
        List<GameRecord> records = List.of(
                new GameRecord(2, Difficulty.MEDIUM, ENDED, List.of("A", "B"), Duration.ZERO),
                new GameRecord(5, Difficulty.EASY, ENDED, List.of("C", "D"), Duration.ZERO));

        List<String[]> rows = HistoryController.toRows(records);

        assertEquals("2", rows.get(0)[0]);
        assertEquals("5", rows.get(1)[0]);
    }

    @Test
    void noSavedGamesGiveNoRows() {
        assertTrue(HistoryController.toRows(List.of()).isEmpty());
    }

    @Test
    void durationsLongerThanADayKeepCountingHours() {
        assertEquals("25:00:01", HistoryController.formatDuration(Duration.ofSeconds(90001)));
    }
}
