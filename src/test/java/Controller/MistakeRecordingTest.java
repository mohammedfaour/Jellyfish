package Controller;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.GameHistory;
import Model.GameListener;
import Model.PlayerColor;
import Model.QuestionRepository;
import Model.QuestionSource;
import Model.RollResult;
import View.GameView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The recorder of wrong answers observes the running game only (bonus, FR-Q-10 proposed). */
class MistakeRecordingTest {

    /** Thrown when the recorder hears the game. It also stops the event before its sound is played. */
    private static final class Heard extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    @TempDir
    Path folder;

    @Test
    void theRecorderHearsTheRunningGameAndNotTheOneThatWasLeft() {
        List<Game> started = new ArrayList<>();
        GameView view = new GameView() {
            private static final long serialVersionUID = 1L;

            @Override
            public void watch(Game game) {
                super.watch(game);
                started.add(game);
            }
        };
        GameController controller = new GameController(view, new GameHistory(folder.resolve("history.csv")),
                new QuestionSource(new QuestionRepository(folder.resolve("questions.db"))),
                () -> { }, (game, seconds) -> { });
        controller.setMistakeRecorder(new GameListener() {
            @Override
            public void diceRolled(Game game, RollResult roll) {
                throw new Heard();
            }
        });
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN));

        controller.startGame(config);
        controller.startGame(config);

        assertDoesNotThrow(() -> started.get(0).roll(), "the first game was left");
        assertThrows(Heard.class, () -> started.get(1).roll());
    }
}
