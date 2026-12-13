package View;

import Model.DiceFactory;
import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.PlayerColor;
import Model.QuestionLoader;
import Model.RollResult;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The game screen observes whole games without breaking them (FR-UI-03, FR-G-11).
 * <p>
 * Regression: on Medium and Hard, a 6 with a piece in the castle made the side panel ask the
 * Model for the steps of that castle piece. The exception stopped the notification, so the
 * board never highlighted the pieces and the game could not go on.
 */
class GameViewTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void wholeGamesWatchedByTheGameScreenEndWithACompleteRanking(Difficulty difficulty) {
        int castleSixes = 0;
        for (int players = 2; players <= 4; players++) {
            for (long seed = 0; seed < 5; seed++) {
                GameConfig config = new GameConfig(difficulty, NAMES.subList(0, players),
                        List.of(PlayerColor.values()).subList(0, players));
                Game game = new Game(config,
                        DiceFactory.forDifficulty(difficulty).createDice(new Random(seed)),
                        new Random(seed), QuestionLoader.loadDefault(new Random(seed)));
                GameView view = new GameView();
                view.watch(game); // the side panel and the board observe the game
                Random choices = new Random(seed * 31 + 7);

                for (int step = 0; !game.isOver(); step++) {
                    if (step > 100_000) {
                        fail("game did not end: " + difficulty + ", " + players + " players, seed " + seed);
                    }
                    switch (game.getPhase()) {
                        case WAITING_FOR_ROLL -> {
                            RollResult roll = game.roll();
                            if (roll.legalMoves().stream().anyMatch(Piece::isInCastle)) {
                                castleSixes++;
                            }
                        }
                        case WAITING_FOR_MOVE -> {
                            List<Piece> legal = game.getLegalMoves();
                            game.move(legal.get(choices.nextInt(legal.size())));
                        }
                        case WAITING_FOR_ANSWER -> game.answerQuestion(choices.nextInt(4));
                        case WAITING_FOR_SURPRISE_TARGET -> {                        // FR-S-04
                            List<Piece> targets = game.getSurpriseTargets();
                            game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                        }
                        default -> fail("unexpected phase " + game.getPhase());
                    }
                }
                assertTrue(game.getRanking().isComplete());
                view.stopWatching(game);
            }
        }
        assertTrue(castleSixes > 0, "the games had a 6 with a piece in the castle");
    }

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void aSixWithOnlyCastlePiecesShowsNoStepCount(Difficulty difficulty) {
        // At the start every piece is in its castle, so the first 6 can only bring one out.
        for (long seed = 0; seed < 50; seed++) {
            GameConfig config = new GameConfig(difficulty, NAMES.subList(0, 2),
                    List.of(PlayerColor.RED, PlayerColor.GREEN));
            Game game = new Game(config,
                    DiceFactory.forDifficulty(difficulty).createDice(new Random(seed)),
                    new Random(seed), QuestionLoader.loadDefault(new Random(1)));
            for (int rolls = 0; rolls < 200 && game.getPhase() == Game.Phase.WAITING_FOR_ROLL; rolls++) {
                RollResult roll = game.roll();
                if (game.getPhase() == Game.Phase.WAITING_FOR_MOVE) {
                    assertTrue(roll.legalMoves().stream().allMatch(Piece::isInCastle));
                    assertEquals("", GameView.stepsText(game, roll));
                    return;
                }
            }
        }
        fail("no game rolled a 6 at the start");
    }
}
