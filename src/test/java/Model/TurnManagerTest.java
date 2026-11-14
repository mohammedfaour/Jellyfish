package Model;

import Model.TurnManager.Outcome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link TurnManager}: turn order, bonus rolls and the three-sixes rule. */
class TurnManagerTest {

    private final TurnManager turns = new TurnManager(3);

    @Test
    void turnsGoAroundInSetupOrder() {
        assertEquals(0, turns.getCurrentPlayerIndex());
        for (int expectedNext : new int[] {1, 2, 0}) {
            assertEquals(Outcome.CHOOSE_PIECE, turns.afterRoll(3, true));
            assertEquals(Outcome.TURN_PASSED, turns.afterMove(3));
            assertEquals(expectedNext, turns.getCurrentPlayerIndex());
        }
    }

    @Test
    void noLegalMovePassesTheTurnAtOnce() {
        assertEquals(Outcome.TURN_PASSED, turns.afterRoll(4, false));
        assertEquals(1, turns.getCurrentPlayerIndex());
    }

    @Test
    void sixGivesAnotherRollAfterTheMove() {
        assertEquals(Outcome.CHOOSE_PIECE, turns.afterRoll(6, true));
        assertEquals(Outcome.ROLL_AGAIN, turns.afterMove(6));
        assertEquals(0, turns.getCurrentPlayerIndex());
        assertEquals(1, turns.getSixesInARow());
    }

    @Test
    void sixThatNoPieceCanUseStillGivesAnotherRoll() {
        assertEquals(Outcome.ROLL_AGAIN, turns.afterRoll(6, false));
        assertEquals(0, turns.getCurrentPlayerIndex());
    }

    @Test
    void thirdSixInARowForfeitsTheTurn() {
        turns.afterRoll(6, true);
        turns.afterMove(6);
        turns.afterRoll(6, true);
        turns.afterMove(6);

        assertEquals(Outcome.TURN_FORFEITED, turns.afterRoll(6, true));
        assertEquals(1, turns.getCurrentPlayerIndex());
        assertEquals(0, turns.getSixesInARow());
    }

    @Test
    void sixesAreCountedAgainFromZeroForTheNextPlayer() {
        turns.afterRoll(6, true);
        turns.afterMove(6);
        turns.afterRoll(6, true);
        turns.afterMove(6);
        turns.afterRoll(2, true);
        assertEquals(Outcome.TURN_PASSED, turns.afterMove(2));

        // The next player's first two sixes are not their 3rd and 4th.
        assertEquals(Outcome.CHOOSE_PIECE, turns.afterRoll(6, true));
        assertEquals(Outcome.ROLL_AGAIN, turns.afterMove(6));
        assertEquals(Outcome.CHOOSE_PIECE, turns.afterRoll(6, true));
        assertEquals(1, turns.getCurrentPlayerIndex());
    }

    @Test
    void invalidPlayerCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TurnManager(0));
    }
}
