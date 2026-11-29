package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link GameHistory}, the history CSV file (SRS FR-H-01..07, DATA-01..03).
 * Every test works on its own file in a temporary folder.
 */
class GameHistoryTest {

    private static final String CRLF = "\r\n";
    private static final String HEADER = HistoryCsv.HEADER;
    /** The course template file, byte for byte: no final line break, a space in the timestamp. */
    private static final String TEMPLATE = HEADER + CRLF
            + "1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04";

    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 18, 30, 15);
    private static final Duration TIME = Duration.ofMinutes(42).plusSeconds(5);

    @TempDir
    Path folder;

    private Path file() {
        return folder.resolve(GameHistory.FILE_NAME);
    }

    private GameRecord saveTwoPlayerGame(GameHistory history) throws IOException {
        return history.save(Difficulty.EASY, List.of("Dana", "Omar"), END, TIME);
    }

    private void write(String text) throws IOException {
        Files.writeString(file(), text, StandardCharsets.UTF_8);
    }

    private String content() throws IOException {
        return Files.readString(file(), StandardCharsets.UTF_8);
    }

    @Test
    void missingFileMeansNoGamesAndIsNotCreatedByReading() throws IOException {
        HistoryReadResult result = new GameHistory(file()).read();

        assertTrue(result.records().isEmpty());
        assertFalse(result.hasSkippedRows());
        assertFalse(Files.exists(file()));
    }

    @Test
    void firstSaveCreatesTheFileWithTheExactHeader() throws IOException {
        GameRecord saved = saveTwoPlayerGame(new GameHistory(file()));

        assertEquals(1, saved.gameId(), "the first game gets gameID 1");
        String expected = HEADER + CRLF + "1,easy,01/12/2026;18:30:15,Dana,Omar,,,00:42:05" + CRLF;
        assertArrayEquals(expected.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(file()),
                "UTF-8 without a byte order mark, CRLF line endings");
    }

    @Test
    void firstSaveAlsoCreatesMissingFolders() throws IOException {
        Path nested = folder.resolve("data").resolve(GameHistory.FILE_NAME);
        saveTwoPlayerGame(new GameHistory(nested));

        assertTrue(Files.exists(nested));
    }

    @Test
    void savedGamesAreReadBackInOrder() throws IOException {
        GameHistory history = new GameHistory(file());
        GameRecord first = saveTwoPlayerGame(history);
        GameRecord second = history.save(Difficulty.HARD, List.of("Lior", "Dana", "Omar", "Noa"),
                END.plusHours(1), Duration.ofHours(1));

        HistoryReadResult result = history.read();

        assertEquals(List.of(first, second), result.records());
        assertEquals(2, second.gameId());
    }

    @Test
    void savingNeverChangesEarlierRows() throws IOException {
        GameHistory history = new GameHistory(file());
        saveTwoPlayerGame(history);
        byte[] before = Files.readAllBytes(file());

        saveTwoPlayerGame(history);
        byte[] after = Files.readAllBytes(file());

        assertTrue(after.length > before.length);
        assertArrayEquals(before, Arrays.copyOf(after, before.length), "append only (FR-H-07)");
    }

    @Test
    void newGameIdFollowsTheHighestIdInTheFile() throws IOException {
        write(HEADER + CRLF
                + "1,easy,01/12/2026;10:00:00,A,B,,,00:01:00" + CRLF
                + "7,easy,01/12/2026;11:00:00,A,B,,,00:01:00" + CRLF
                + "3,easy,01/12/2026;12:00:00,A,B,,,00:01:00" + CRLF);

        assertEquals(8, saveTwoPlayerGame(new GameHistory(file())).gameId());
    }

    @Test
    void gameIdOfAnUnreadableRowIsNotReused() throws IOException {
        write(HEADER + CRLF + "9,expert,01/12/2026;10:00:00,A,B,,,00:01:00" + CRLF);

        assertEquals(10, saveTwoPlayerGame(new GameHistory(file())).gameId());
    }

    @Test
    void courseTemplateFileIsReadAndGetsALineBreakBeforeTheNextGame() throws IOException {
        write(TEMPLATE);
        GameHistory history = new GameHistory(file());

        GameRecord saved = saveTwoPlayerGame(history);

        assertEquals(2, saved.gameId());
        assertEquals(TEMPLATE + CRLF + "2,easy,01/12/2026;18:30:15,Dana,Omar,,,00:42:05" + CRLF, content());
        HistoryReadResult result = history.read();
        assertEquals(2, result.records().size());
        assertEquals(List.of("Mor", "Noy", "Safa", "Muhammed"), result.records().get(0).placeNames());
    }

    @Test
    void wrongHeaderIsReportedAndTheFileIsNotChanged() throws IOException {
        String other = "id,level,date,first,second,third,fourth,time" + CRLF
                + "1,easy,01/12/2026;10:00:00,A,B,,,00:01:00" + CRLF;
        write(other);
        GameHistory history = new GameHistory(file());

        InvalidHistoryFileException error = assertThrows(InvalidHistoryFileException.class, history::read);
        assertThrows(InvalidHistoryFileException.class, () -> saveTwoPlayerGame(history));

        assertEquals(file(), error.getFile());
        assertTrue(error.getMessage().contains("id,level,date"), error.getMessage());
        assertEquals(other, content(), "DATA-02: the original file is kept");
    }

    @Test
    void headerWithTheOrdinarySpellingIsNotTheCourseHeader() throws IOException {
        // The course header spells the last place "4rd"; "4th" is a different header (DC-04).
        write(HEADER.replace("4rd_place_name", "4th_place_name") + CRLF);

        assertThrows(InvalidHistoryFileException.class, () -> new GameHistory(file()).read());
    }

    @Test
    void unreadableRowsAreSkippedAndReportedWithTheirLine() throws IOException {
        write(HEADER + CRLF
                + "1,easy,01/12/2026;10:00:00,A,B,,,00:01:00" + CRLF
                + "2,expert,01/12/2026;11:00:00,A,B,,,00:01:00" + CRLF
                + "3,easy,01/12/2026;12:00:00,A,B,,,00:01:00" + CRLF
                + "broken row" + CRLF);

        HistoryReadResult result = new GameHistory(file()).read();

        assertEquals(List.of(1, 3), result.records().stream().map(GameRecord::gameId).toList());
        assertEquals(2, result.skippedRows().size());
        assertTrue(result.skippedRows().get(0).startsWith("line 3: difficulty 'expert'"),
                result.skippedRows().get(0));
        assertTrue(result.skippedRows().get(1).startsWith("line 5:"), result.skippedRows().get(1));
    }

    @Test
    void byteOrderMarkFromAnotherProgramIsAccepted() throws IOException {
        write("﻿" + HEADER + CRLF + "1,easy,01/12/2026;10:00:00,A,B,,,00:01:00" + CRLF);
        GameHistory history = new GameHistory(file());

        assertEquals(2, saveTwoPlayerGame(history).gameId());
        assertEquals(2, history.read().records().size());
    }

    @Test
    void emptyFileGetsTheHeaderOnTheFirstSave() throws IOException {
        write("");

        saveTwoPlayerGame(new GameHistory(file()));

        assertTrue(content().startsWith(HEADER + CRLF), content());
    }

    @Test
    void fileWithUnixLineEndingsIsRead() throws IOException {
        write(HEADER + "\n" + "1,medium,01/12/2026;10:00:00,A,B,C,,00:01:00\n");

        HistoryReadResult result = new GameHistory(file()).read();

        assertEquals(1, result.records().size());
        assertEquals(Difficulty.MEDIUM, result.records().get(0).difficulty());
    }

    @Test
    void invalidGameIsNotSavedAndCreatesNoFile() {
        GameHistory history = new GameHistory(file());

        assertThrows(IllegalArgumentException.class,
                () -> history.save(Difficulty.EASY, List.of("Alone"), END, TIME));
        assertFalse(Files.exists(file()));
    }

    @Test
    void defaultFileHasTheHistoryFileName() {
        assertEquals(GameHistory.FILE_NAME, GameHistory.defaultFile().getFileName().toString());
    }

    @Test
    void nullFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new GameHistory(null));
    }
}
