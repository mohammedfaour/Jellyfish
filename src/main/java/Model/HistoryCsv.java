package Model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The course CSV format of the game history (SRS DATA-01, DC-04; template
 * "History-DataBase Template - Game"): turns a {@link GameRecord} into a CSV row and back.
 * <ul>
 *   <li>The header is fixed, including the course's {@code 4rd_place_name} spelling and
 *       the space after the semicolon.</li>
 *   <li>Timestamps are {@code DD/MM/YYYY;HH:MM:SS}, durations {@code HH:MM:SS}, the
 *       difficulty is {@code easy}, {@code medium} or {@code hard}.</li>
 *   <li>A value with a comma, a quote or a line break is quoted, with quotes doubled
 *       (RFC 4180). Lines end with CRLF, as in the template.</li>
 *   <li>Values are trimmed when read: the template's own sample row has a space after
 *       its timestamp.</li>
 * </ul>
 * Only {@link GameHistory} and {@link MistakeFile} use this class, so it is package-private.
 */
final class HistoryCsv {

    /** The exact header of the course template. */
    static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,"
            + "game_duration(HH:MM:SS)";

    /** Line ending of the course template. */
    static final String LINE_END = "\r\n";

    /** Number of columns in every row. */
    static final int COLUMNS = 8;

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter
            .ofPattern("dd/MM/uuuu;HH:mm:ss", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern DURATION = Pattern.compile("(\\d{2,}):([0-5]\\d):([0-5]\\d)");

    private HistoryCsv() {
    }

    /** One row as read from the file, before it is checked. */
    record Row(int line, List<String> values) {
    }

    /**
     * @param record a finished game
     * @return its CSV row, without the line ending
     */
    static String format(GameRecord record) {
        List<String> values = new ArrayList<>();
        values.add(String.valueOf(record.gameId()));
        values.add(record.difficulty().name().toLowerCase(Locale.ROOT));
        values.add(TIMESTAMP.format(record.finishedAt()));
        for (int place = 1; place <= GameRecord.MAX_PLACES; place++) {
            values.add(record.placeName(place).orElse("")); // FR-H-04: empty when unused
        }
        values.add(formatDuration(record.duration()));
        return join(values);
    }

    /** @return the values as one CSV row, quoted where needed, without the line ending */
    static String join(List<String> values) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(quoteIfNeeded(values.get(i)));
        }
        return row.toString();
    }

    /** @return e.g. "01:05:04"; hours keep counting past 24 */
    static String formatDuration(Duration duration) {
        long seconds = duration.getSeconds();
        return String.format(Locale.ROOT, "%02d:%02d:%02d",
                seconds / 3600, (seconds % 3600) / 60, seconds % 60);
    }

    /**
     * Checks one row and turns it into a record.
     *
     * @param values the 8 values of a row
     * @return the game in that row
     * @throws IllegalArgumentException with a short reason if the row is not a valid game
     */
    static GameRecord parse(List<String> values) {
        if (values.size() != COLUMNS) {
            throw new IllegalArgumentException("has " + values.size() + " values instead of " + COLUMNS);
        }
        int gameId = parseGameId(values.get(0));
        if (gameId < 1) {
            throw new IllegalArgumentException("gameID '" + values.get(0) + "' is not a positive number");
        }
        Difficulty difficulty = parseDifficulty(values.get(1));
        LocalDateTime finishedAt;
        try {
            finishedAt = LocalDateTime.parse(values.get(2), TIMESTAMP);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("timestamp '" + values.get(2) + "' is not DD/MM/YYYY;HH:MM:SS");
        }
        List<String> names = new ArrayList<>();
        boolean gap = false;
        for (int column = 3; column < 3 + GameRecord.MAX_PLACES; column++) {
            String name = values.get(column);
            if (name.isEmpty()) {
                gap = true;
            } else if (gap) {
                throw new IllegalArgumentException("a place name follows an empty place");
            } else {
                names.add(name);
            }
        }
        if (names.size() < GameConfig.MIN_PLAYERS) {
            throw new IllegalArgumentException("needs at least the 1st and 2nd place names");
        }
        Duration duration = parseDuration(values.get(7));
        return new GameRecord(gameId, difficulty, finishedAt, names, duration);
    }

    /** @return the gameID of a row, or 0 if the value is not a whole number */
    static int parseGameId(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Difficulty parseDifficulty(String value) {
        for (Difficulty difficulty : Difficulty.values()) {
            if (difficulty.name().equalsIgnoreCase(value)) {
                return difficulty;
            }
        }
        throw new IllegalArgumentException("difficulty '" + value + "' is not easy, medium or hard");
    }

    private static Duration parseDuration(String value) {
        Matcher matcher = DURATION.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("game_duration '" + value + "' is not HH:MM:SS");
        }
        return Duration.ofHours(Long.parseLong(matcher.group(1)))
                .plusMinutes(Long.parseLong(matcher.group(2)))
                .plusSeconds(Long.parseLong(matcher.group(3)));
    }

    /**
     * Splits CSV text into rows of trimmed values. Quoted values may hold commas, doubled
     * quotes and line breaks. Blank lines are skipped. Accepts CRLF and LF line endings.
     *
     * @param text      the file content after the header line
     * @param firstLine line number of the first character of {@code text}, for messages
     * @return the rows in file order
     */
    static List<Row> split(String text, int firstLine) {
        List<Row> rows = new ArrayList<>();
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        boolean rowHasContent = false;
        int line = firstLine;
        int rowLine = firstLine;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        value.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    value.append(c);
                }
            } else if (c == '"' && value.toString().isBlank()) {
                value.setLength(0);
                quoted = true;
                rowHasContent = true;
            } else if (c == ',') {
                values.add(value.toString().trim());
                value.setLength(0);
                rowHasContent = true;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                if (rowHasContent || !value.toString().isBlank()) {
                    values.add(value.toString().trim());
                    rows.add(new Row(rowLine, List.copyOf(values)));
                }
                values.clear();
                value.setLength(0);
                rowHasContent = false;
                line++;
                rowLine = line;
            } else {
                value.append(c);
            }
        }
        if (rowHasContent || !value.toString().isBlank()) {
            values.add(value.toString().trim());
            rows.add(new Row(rowLine, List.copyOf(values)));
        }
        return rows;
    }

    private static String quoteIfNeeded(String value) {
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
