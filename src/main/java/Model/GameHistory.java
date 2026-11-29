package Model;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.CodeSource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The game history: finished games kept in one CSV file in the course format
 * (SRS FR-H-01..07, DATA-01..03; see {@link HistoryCsv}).
 * <ul>
 *   <li><b>Append only</b> (FR-H-02, FR-H-07): a new game is added at the end of the file
 *       with the next gameID; earlier rows are never rewritten. There is no way to edit or
 *       delete a saved game.</li>
 *   <li><b>New file</b> (DATA-02): the first save creates the file with the exact header.</li>
 *   <li><b>Wrong header</b> (DATA-02, DATA-06): the file is not changed and an
 *       {@link InvalidHistoryFileException} reports the problem.</li>
 *   <li><b>Unreadable rows</b> (FR-H-06): reading skips them and says which lines they
 *       were on; the other games are still shown. Their gameIDs are still not reused.</li>
 * </ul>
 * The file is UTF-8 without a byte order mark, with CRLF line endings, like the course
 * template. A byte order mark added by another program is accepted.
 */
public class GameHistory {

    /** Name of the history file. */
    public static final String FILE_NAME = "game_history.csv";

    private static final char BYTE_ORDER_MARK = '﻿';

    private final Path file;

    /**
     * @param file the CSV file; it is created by the first save if it does not exist
     * @throws IllegalArgumentException if file is null
     */
    public GameHistory(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        this.file = file;
    }

    /**
     * The history file of the running program: next to the runnable JAR, so the history
     * stays with the game on any computer and whatever folder it was started from. When
     * the program does not run from a JAR (in the IDE), the working folder is used.
     *
     * @return where the history is kept
     */
    public static Path defaultFile() {
        CodeSource source = GameHistory.class.getProtectionDomain().getCodeSource();
        URL location = source == null ? null : source.getLocation();
        if (location != null) {
            try {
                Path jar = Path.of(location.toURI());
                if (Files.isRegularFile(jar)) {
                    return jar.resolveSibling(FILE_NAME);
                }
            } catch (URISyntaxException | IllegalArgumentException e) {
                // not a plain file location: fall back to the working folder
            }
        }
        return Path.of(System.getProperty("user.dir"), FILE_NAME);
    }

    /** @return the CSV file of this history */
    public Path getFile() {
        return file;
    }

    /**
     * Reads every saved game (FR-H-03). A missing file means no games yet; it is not
     * created by reading.
     *
     * @return the readable games and a message for each skipped row (FR-H-06)
     * @throws InvalidHistoryFileException if the file does not start with the header
     * @throws IOException                 if the file cannot be read
     */
    public HistoryReadResult read() throws IOException {
        String text = readText();
        if (text == null || text.isEmpty()) {
            return new HistoryReadResult(List.of(), List.of());
        }
        return parseRows(text).result();
    }

    /**
     * Adds a finished game at the end of the file with the next free gameID (FR-H-01,
     * FR-H-02). Creates the file with the header if it does not exist (DATA-02).
     *
     * @param difficulty level of the game
     * @param placeNames names in place order, first place first; 2 to 4 names
     * @param finishedAt local date and time the game ended
     * @param duration   play time from the first roll to the end (DATA-03)
     * @return the saved game, with its gameID
     * @throws IllegalArgumentException    if the values cannot belong to a finished game;
     *                                     nothing is written
     * @throws InvalidHistoryFileException if the existing file does not start with the
     *                                     header; nothing is written
     * @throws IOException                 if the file cannot be read or written
     */
    public GameRecord save(Difficulty difficulty, List<String> placeNames,
                           LocalDateTime finishedAt, Duration duration) throws IOException {
        String text = readText();
        int lastId = (text == null || text.isEmpty()) ? 0 : parseRows(text).highestGameId();
        if (lastId == Integer.MAX_VALUE) {
            throw new IOException("no gameID left after " + lastId + " in " + file);
        }
        GameRecord record = new GameRecord(lastId + 1, difficulty, finishedAt, placeNames, duration);

        StringBuilder out = new StringBuilder();
        if (text == null || text.isEmpty()) {
            out.append(HistoryCsv.HEADER).append(HistoryCsv.LINE_END);
        } else if (!text.endsWith("\n") && !text.endsWith("\r")) {
            out.append(HistoryCsv.LINE_END); // e.g. the course template has no final line break
        }
        out.append(HistoryCsv.format(record)).append(HistoryCsv.LINE_END);

        if (text == null) {
            Path folder = file.toAbsolutePath().getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
        }
        Files.writeString(file, out, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        return record;
    }

    /** @return the file content without a byte order mark, or null if there is no file */
    private String readText() throws IOException {
        if (!Files.exists(file)) {
            return null;
        }
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return !text.isEmpty() && text.charAt(0) == BYTE_ORDER_MARK ? text.substring(1) : text;
    }

    /** Checks the header and reads the rows after it. */
    private Parsed parseRows(String text) throws InvalidHistoryFileException {
        int lineEnd = text.indexOf('\n');
        String header = lineEnd < 0 ? text : text.substring(0, lineEnd);
        if (header.endsWith("\r")) {
            header = header.substring(0, header.length() - 1);
        }
        if (!header.equals(HistoryCsv.HEADER)) {
            throw new InvalidHistoryFileException(file, header);
        }
        List<GameRecord> records = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        int highestId = 0;
        String rows = lineEnd < 0 ? "" : text.substring(lineEnd + 1);
        for (HistoryCsv.Row row : HistoryCsv.split(rows, 2)) {
            highestId = Math.max(highestId, HistoryCsv.parseGameId(row.values().get(0)));
            try {
                records.add(HistoryCsv.parse(row.values()));
            } catch (IllegalArgumentException e) {
                skipped.add("line " + row.line() + ": " + e.getMessage());
            }
        }
        return new Parsed(new HistoryReadResult(records, skipped), highestId);
    }

    /** The rows of the file and the highest gameID in any row, readable or not. */
    private record Parsed(HistoryReadResult result, int highestGameId) {
    }
}
