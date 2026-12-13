package View;

import Model.DiceFactory;
import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionEffectResult;
import Model.SurpriseEvent;
import Model.SurpriseResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the text that reports a Surprise event and its outcome to the players
 * (SRS FR-S-09, QUAL-07). Only {@link SurpriseDialog#describe} is tested: it needs no screen.
 */
class SurpriseDialogTest {

    private final Game game = new Game(new GameConfig(Difficulty.MEDIUM,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN)),
            DiceFactory.forDifficulty(Difficulty.MEDIUM).createDice(new Random(1)), new Random(1));
    private final Player dana = game.getPlayers().get(0);
    private final Piece danas = dana.getPieces().get(0);
    private final Piece omars = game.getPlayers().get(1).getPieces().get(0);

    private SurpriseResult result(SurpriseEvent event, Piece moved, int from, int to, int roll,
                                  QuestionEffectResult.Limit limit) {
        return new SurpriseResult(event, dana, danas, moved, from, to, roll, List.of(), false,
                limit);
    }

    @Test
    void everyEventIsNamedWithItsOutcome() {
        assertContains(result(SurpriseEvent.GO_TO_FINISH, danas, 10, 56, 0,
                QuestionEffectResult.Limit.NONE), "Straight home", "straight to its finish");
        assertContains(result(SurpriseEvent.BACK_TO_CASTLE, danas, 10, Piece.IN_CASTLE, 0,
                QuestionEffectResult.Limit.NONE), "Back to the castle", "back to its castle");
        assertContains(result(SurpriseEvent.BACK_THREE, danas, 10, 7, 0,
                QuestionEffectResult.Limit.NONE), "Three steps back", "moves back 3 steps");
        assertContains(result(SurpriseEvent.LOSE_NEXT_TURN, null, 0, 0, 0,
                QuestionEffectResult.Limit.NONE), "Lose a turn", "Dana loses the next turn");
        assertContains(result(SurpriseEvent.SPECIAL_ROLL, null, 0, 0, 0,
                QuestionEffectResult.Limit.NONE), "Special roll", "UltraBoost", "Roll Dice");
    }

    @Test
    void pushedOpponentIsNamedWithTheRollAndTheSteps() {
        assertContains(result(SurpriseEvent.MOVE_OPPONENT_BACK, omars, 20, 17, 5,
                QuestionEffectResult.Limit.NONE), "Dana rolled 5", "Omar's piece moves back 3 steps");
    }

    @Test
    void eventWithoutAnyOpponentPieceSaysNothingHappens() {
        assertContains(result(SurpriseEvent.MOVE_OPPONENT_BACK, null, 0, 0, 0,
                QuestionEffectResult.Limit.NONE), "nothing happens");
    }

    @Test
    void limitsOfABackwardMoveAreExplained() {
        assertContains(result(SurpriseEvent.BACK_THREE, danas, 2, 0, 0,
                QuestionEffectResult.Limit.STOPPED_AT_START), "stops at its Start square");
        assertContains(result(SurpriseEvent.BACK_THREE, danas, 10, 9, 0,
                QuestionEffectResult.Limit.STOPPED_BEFORE_BLOCK), "stops before a Double Block");
        assertContains(result(SurpriseEvent.BACK_THREE, danas, 10, 10, 0,
                QuestionEffectResult.Limit.STOPPED_BEFORE_BLOCK), "cannot move");
    }

    private void assertContains(SurpriseResult result, String... parts) {
        String text = SurpriseDialog.describe(game, result);
        for (String part : parts) {
            assertTrue(text.contains(part), "\"" + part + "\" missing in: " + text);
        }
    }
}
