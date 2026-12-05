package Controller;

import Model.GameHistory;
import Model.GameRecord;
import Model.HistoryReadResult;
import Model.InvalidHistoryFileException;
import View.HistoryView;

import java.io.IOException;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Controller of the Game History screen (FR-H-03). Each time the screen opens it reads
 * the saved games from the Model ({@link GameHistory}) and gives them to
 * {@link HistoryView} as rows of the eight CSV fields.
 * <p>
 * Rows that could not be read are counted in a warning (FR-H-06). A history file with a
 * wrong header is reported and never changed (DATA-02). The screen only reads the
 * history; it never edits or deletes it (FR-H-07).
 */
public class HistoryController {

    /** Same date and time format as the course CSV file (DATA-01). */
    static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy;HH:mm:ss");

    private final HistoryView view;
    private final GameHistory history;

    /**
     * @param view       the history screen
     * @param history    where finished games are saved
     * @param backToMenu what to do when "Back to Menu" is pressed
     */
    public HistoryController(HistoryView view, GameHistory history, Runnable backToMenu) {
        this.view = view;
        this.history = history;
        view.addMenuListener(e -> backToMenu.run());
    }

    /** Reads the saved games again and shows them. */
    public void refresh() {
        try {
            HistoryReadResult result = history.read();
            view.showRecords(toRows(result.records()), result.skippedRows().size());
        } catch (InvalidHistoryFileException e) {
            view.showProblem("The history file " + history.getFile().getFileName()
                    + " does not start with the expected header, so it cannot be shown. "
                    + "It was not changed.");
        } catch (IOException e) {
            view.showProblem("The history file could not be read: " + e.getMessage());
        }
    }

    /**
     * Turns saved games into table rows with the eight CSV fields, in file order. An unused
     * place of a 2- or 3-player game is an empty value; the view shows it as a dash
     * (FR-H-04).
     */
    static List<String[]> toRows(List<GameRecord> records) {
        List<String[]> rows = new ArrayList<>();
        for (GameRecord record : records) {
            String[] row = new String[HistoryView.COLUMNS.length];
            row[0] = String.valueOf(record.gameId());
            row[1] = record.difficulty().name().toLowerCase(Locale.ROOT);
            row[2] = TIMESTAMP.format(record.finishedAt());
            for (int place = 1; place <= GameRecord.MAX_PLACES; place++) {
                row[2 + place] = record.placeName(place).orElse("");
            }
            row[7] = formatDuration(record.duration());
            rows.add(row);
        }
        return rows;
    }

    /** @return e.g. 01:05:04 for one hour, five minutes and four seconds */
    static String formatDuration(Duration duration) {
        long seconds = duration.getSeconds();
        return String.format("%02d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
    }
}
