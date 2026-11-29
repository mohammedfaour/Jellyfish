package Model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link HistoryCsv} against the course template
 * "History-DataBase Template - Game" (SRS DATA-01, FR-H-04, DC-04).
 */
class HistoryCsvTest {

    /** The header and sample row exactly as they are in the course template file. */
    private static final String TEMPLATE_HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";
    private static final String TEMPLATE_ROW = "1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04";

    private static final LocalDateTime END = LocalDateTime.of(2026, 10, 19, 12, 1, 0);

    private static GameRecord record(List<String> names, Duration duration) {
        return new GameRecord(1, Difficulty.HARD, END, names, duration);
    }

    private static GameRecord parseLine(String line) {
        List<HistoryCsv.Row> rows = HistoryCsv.split(line, 2);
        assertEquals(1, rows.size());
        return HistoryCsv.parse(rows.get(0).values());
    }

    @Test
    void headerIsExactlyTheCourseTemplate() {
        assertEquals(TEMPLATE_HEADER, HistoryCsv.HEADER);
    }

    @Test
    void fourPlayerGameIsWrittenLikeTheTemplateSample() {
        GameRecord game = record(List.of("Mor", "Noy", "Safa", "Muhammed"),
                Duration.ofHours(1).plusMinutes(5).plusSeconds(4));

        assertEquals("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04",
                HistoryCsv.format(game));
    }

    @Test
    void templateSampleRowIsReadDespiteItsExtraSpace() {
        GameRecord game = parseLine(TEMPLATE_ROW);

        assertEquals(1, game.gameId());
        assertEquals(Difficulty.HARD, game.difficulty());
        assertEquals(END, game.finishedAt());
        assertEquals(List.of("Mor", "Noy", "Safa", "Muhammed"), game.placeNames());
        assertEquals(Duration.ofSeconds(3904), game.duration());
    }

    @Test
    void twoPlayerGameLeavesTheThirdAndFourthPlaceEmpty() {
        String row = HistoryCsv.format(record(List.of("Dana", "Omar"), Duration.ofMinutes(10)));

        assertEquals("1,hard,19/10/2026;12:01:00,Dana,Omar,,,00:10:00", row);
        assertEquals(List.of("Dana", "Omar"), parseLine(row).placeNames());
    }

    @Test
    void threePlayerGameLeavesTheFourthPlaceEmpty() {
        String row = HistoryCsv.format(record(List.of("Dana", "Omar", "Lior"), Duration.ofMinutes(10)));

        assertEquals("1,hard,19/10/2026;12:01:00,Dana,Omar,Lior,,00:10:00", row);
    }

    @Test
    void namesWithCommasAndQuotesAreQuotedAndReadBack() {
        GameRecord game = record(List.of("Dana, Jr.", "Omar \"O\"", "Lior"), Duration.ofMinutes(3));
        String row = HistoryCsv.format(game);

        assertTrue(row.contains("\"Dana, Jr.\",\"Omar \"\"O\"\"\""), row);
        assertEquals(game, parseLine(row));
    }

    @Test
    void nameWithALineBreakIsQuotedAndReadBack() {
        GameRecord game = record(List.of("Two\r\nLines", "Omar"), Duration.ofMinutes(3));

        assertEquals(game, parseLine(HistoryCsv.format(game)));
    }

    @Test
    void hebrewAndArabicNamesAreKept() {
        GameRecord game = record(List.of("אמג'ד", "محمد"), Duration.ofMinutes(3));

        assertEquals(game, parseLine(HistoryCsv.format(game)));
    }

    @Test
    void difficultyIsWrittenInLowerCase() {
        for (Difficulty difficulty : Difficulty.values()) {
            GameRecord game = new GameRecord(1, difficulty, END, List.of("A", "B"), Duration.ZERO);
            String row = HistoryCsv.format(game);

            assertTrue(row.startsWith("1," + difficulty.name().toLowerCase() + ","), row);
            assertEquals(difficulty, parseLine(row).difficulty());
        }
    }

    @Test
    void durationBoundaries() {
        assertEquals("00:00:00", HistoryCsv.formatDuration(Duration.ZERO));
        assertEquals("00:00:59", HistoryCsv.formatDuration(Duration.ofSeconds(59)));
        assertEquals("00:01:00", HistoryCsv.formatDuration(Duration.ofSeconds(60)));
        assertEquals("01:00:00", HistoryCsv.formatDuration(Duration.ofHours(1)));
        assertEquals("100:00:00", HistoryCsv.formatDuration(Duration.ofHours(100)), "hours keep counting");
    }

    @Test
    void invalidRowsAreRejectedWithAReason() {
        String[] invalid = {
            "1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed",            // 7 values
            "x,hard,19/10/2026;12:01:00,Mor,Noy,,,01:05:04",               // gameID not a number
            "0,hard,19/10/2026;12:01:00,Mor,Noy,,,01:05:04",               // gameID not positive
            "1,expert,19/10/2026;12:01:00,Mor,Noy,,,01:05:04",             // unknown difficulty
            "1,hard,31/02/2026;12:01:00,Mor,Noy,,,01:05:04",               // no such date
            "1,hard,2026-10-19 12:01,Mor,Noy,,,01:05:04",                  // other date format
            "1,hard,19/10/2026;12:01:00,Mor,,,,01:05:04",                  // only one place
            "1,hard,19/10/2026;12:01:00,Mor,Noy,,Muhammed,01:05:04",       // 4th without 3rd
            "1,hard,19/10/2026;12:01:00,Mor,Noy,,,1:5:4",                  // duration not HH:MM:SS
            "1,hard,19/10/2026;12:01:00,Mor,Noy,,,01:60:00",               // 60 minutes
        };
        for (String row : invalid) {
            assertThrows(IllegalArgumentException.class, () -> parseLine(row), row);
        }
    }

    @Test
    void splitSkipsBlankLinesAndKeepsLineNumbers() {
        String text = "1,easy,01/12/2026;10:00:00,A,B,,,00:01:00\r\n"
                + "\r\n"
                + "2,easy,01/12/2026;11:00:00,\"C\nD\",E,,,00:02:00\n"
                + "3,easy,01/12/2026;12:00:00,F,G,,,00:03:00";
        List<HistoryCsv.Row> rows = HistoryCsv.split(text, 2);

        assertEquals(3, rows.size());
        assertEquals(2, rows.get(0).line());
        assertEquals(4, rows.get(1).line());
        assertEquals("C\nD", rows.get(1).values().get(3));
        assertEquals(6, rows.get(2).line(), "the quoted line break counts as a line");
    }
}
