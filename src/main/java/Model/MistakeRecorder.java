package Model;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Saves every question a person answers wrong, so it can be reviewed later (bonus, FR-Q-10
 * proposed). It is an observer of the game ({@link GameListener}), like the
 * {@link HistoryRecorder}, but it saves at once: a mistake is worth reviewing also when the
 * game is not finished. Wrong answers of computer players are not saved.
 * <p>
 * A mistake that cannot be saved never stops the game. The first failure is passed to the
 * failure handler; the next ones are not, so the players see one message at most.
 */
public final class MistakeRecorder implements GameListener {

    private final MistakeFile file;
    private final Consumer<Exception> onSaveFailed;
    private boolean failed;

    /**
     * @param file         where the mistakes are saved
     * @param onSaveFailed told the first time a mistake could not be saved
     */
    public MistakeRecorder(MistakeFile file, Consumer<Exception> onSaveFailed) {
        if (file == null || onSaveFailed == null) {
            throw new IllegalArgumentException("file and onSaveFailed must not be null");
        }
        this.file = file;
        this.onSaveFailed = onSaveFailed;
    }

    @Override
    public void questionAnswered(Game game, AskedQuestion asked, int chosenIndex) {
        Player player = asked.player();
        if (asked.question().isCorrect(chosenIndex)
                || game.getConfig().getPlayerType(player.getColor()).isComputer()) {
            return;
        }
        try {
            file.add(new Mistake(player.getName(), asked.question(), chosenIndex));
        } catch (IOException | RuntimeException e) {
            if (!failed) {
                failed = true;
                onSaveFailed.accept(e);
            }
        }
    }
}
