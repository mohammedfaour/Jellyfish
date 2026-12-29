package Controller;

import Model.Difficulty;
import Model.GameHistory;
import Model.GameRecord;
import Model.HistoryReadResult;
import Model.InvalidHistoryFileException;
import Model.Leaderboard;
import View.StatisticsView;

import java.io.IOException;
import java.util.List;

/**
 * Controller of the Player Statistics screen (bonus, FR-H-08 proposed). Each time the screen
 * opens it reads the saved games again ({@link GameHistory}); choosing a level counts the
 * games that were read, without reading the file again. The history is only read, never
 * changed (FR-H-07).
 */
public class StatisticsController {

    private final StatisticsView view;
    private final GameHistory history;

    private List<GameRecord> records = List.of();
    private int skippedRows;
    /** False while the file cannot be read, so that choosing a level keeps the message. */
    private boolean readable = true;

    /**
     * @param view       the statistics screen
     * @param history    where finished games are saved
     * @param backToMenu what to do when "Back to Menu" is pressed
     */
    public StatisticsController(StatisticsView view, GameHistory history, Runnable backToMenu) {
        this.view = view;
        this.history = history;
        view.addMenuListener(e -> backToMenu.run());
        view.addLevelListener(this::show);
    }

    /** Reads the saved games and shows the players of all the levels. */
    public void open() {
        records = List.of();
        skippedRows = 0;
        readable = false;
        view.setLevel(null);
        try {
            HistoryReadResult result = history.read();
            records = result.records();
            skippedRows = result.skippedRows().size();
            readable = true;
            show(null);
            view.playOpening();
        } catch (InvalidHistoryFileException e) {
            view.showProblem("The history file " + history.getFile().getFileName()
                    + " does not start with the expected header, so there are no statistics. It was not changed.");
        } catch (IOException e) {
            view.showProblem("The history file could not be read, so there are no statistics.");
        }
    }

    private void show(Difficulty level) {
        if (readable) {
            view.showStatistics(Leaderboard.of(records, level), Leaderboard.of(records), skippedRows);
        }
    }
}
