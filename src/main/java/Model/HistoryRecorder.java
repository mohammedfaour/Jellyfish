package Model;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Saves a game in the {@link GameHistory} when it ends (SRS FR-H-01, FR-H-05, DATA-03).
 * It is an observer of one {@link Game} ({@link GameListener}, Observer pattern):
 * <ul>
 *   <li>the first roll starts the play time;</li>
 *   <li>the end of the game saves one record with the finishing order, the local end
 *       time and the play time from the first roll.</li>
 * </ul>
 * A game the players leave before it ends never reaches {@link #gameOver(Game)}, so it is
 * not saved (FR-H-05). A save that fails is passed to the failure handler and never
 * thrown, so the other observers of the game, such as the results screen, are still told
 * that the game is over.
 * <p>
 * Use a new recorder for every game: it remembers when that game's first roll was.
 */
public class HistoryRecorder implements GameListener {

    private final GameHistory history;
    private final Clock clock;
    private final Consumer<Exception> onSaveFailed;

    private LocalDateTime firstRollAt;
    private GameRecord saved;

    /**
     * @param history      where finished games are saved
     * @param clock        source of the current time; tests pass a clock they control
     * @param onSaveFailed told when the game could not be saved, e.g. to show a message
     * @throws IllegalArgumentException if an argument is null
     */
    public HistoryRecorder(GameHistory history, Clock clock, Consumer<Exception> onSaveFailed) {
        if (history == null || clock == null || onSaveFailed == null) {
            throw new IllegalArgumentException("history, clock and onSaveFailed must not be null");
        }
        this.history = history;
        this.clock = clock;
        this.onSaveFailed = onSaveFailed;
    }

    /** The first roll of the game starts the play time (DATA-03). */
    @Override
    public void diceRolled(Game game, RollResult roll) {
        if (firstRollAt == null) {
            firstRollAt = LocalDateTime.now(clock);
        }
    }

    /** Saves the finished game once, with its places in finishing order. */
    @Override
    public void gameOver(Game game) {
        if (saved != null) {
            return;
        }
        LocalDateTime finishedAt = LocalDateTime.now(clock);
        LocalDateTime startedAt = firstRollAt == null ? finishedAt : firstRollAt;
        List<String> names = new ArrayList<>();
        for (Standing standing : game.getRanking().getStandings()) {
            names.add(standing.player().getName());
        }
        try {
            saved = history.save(game.getConfig().getDifficulty(), names, finishedAt,
                    Duration.between(startedAt, finishedAt));
        } catch (IOException | RuntimeException e) {
            onSaveFailed.accept(e);
        }
    }

    /** @return the record that was saved, or empty before the end or after a failed save */
    public Optional<GameRecord> getSavedRecord() {
        return Optional.ofNullable(saved);
    }
}
