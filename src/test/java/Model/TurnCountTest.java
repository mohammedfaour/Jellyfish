package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The two read-only counters that {@link TurnManager} keeps for the Match Report (bonus,
 * Exercise 7). They only count; who plays next is unchanged (the other tests of the turn rules
 * pass unchanged).
 */
class TurnCountTest {

    @Test
    @DisplayName("TC-01 The turn number goes up by one every time the turn passes, and not for an extra roll")
    void theTurnNumberCountsPasses() {
        TurnManager turns = new TurnManager(3);
        assertEquals(0, turns.getTurnNumber());
        turns.afterRoll(6, true);
        turns.afterMove(6);                         // roll again: the same turn
        assertEquals(0, turns.getTurnNumber());
        turns.afterMove(2);
        assertEquals(1, turns.getTurnNumber());
        turns.afterRoll(3, false);                  // no move: the turn passes
        assertEquals(2, turns.getTurnNumber());
        turns.afterRoll(6, true);
        turns.afterRoll(6, true);
        turns.afterRoll(6, true);                   // three sixes: forfeited
        assertEquals(3, turns.getTurnNumber());
    }

    @Test
    @DisplayName("TC-02 A turn lost to Surprise event 5 is counted when it is skipped, once")
    void aSkippedTurnIsCountedWhenItIsSkipped() {
        TurnManager turns = new TurnManager(2);
        turns.loseNextTurn(0, false);               // player 0 will lose the next turn
        assertEquals(0, turns.getSkippedTurns(0), "not lost yet");
        assertEquals(1, turns.getCurrentPlayerIndex());
        turns.afterMove(2);                         // player 0 is skipped
        assertEquals(1, turns.getCurrentPlayerIndex());
        assertEquals(1, turns.getSkippedTurns(0));
        turns.afterMove(2);
        assertEquals(0, turns.getCurrentPlayerIndex(), "only once");
        assertEquals(1, turns.getSkippedTurns(0));
        assertEquals(0, turns.getSkippedTurns(1));
    }

    @Test
    @DisplayName("TC-03 Event 5 after a 6 loses the extra roll at once; a finished player is not 'skipped'")
    void aLostExtraRollCountsAndFinishedPlayersDoNot() {
        TurnManager turns = new TurnManager(3);
        turns.loseNextTurn(0, true);
        assertEquals(1, turns.getSkippedTurns(0));
        assertEquals(1, turns.getCurrentPlayerIndex());
        assertEquals(false, turns.losesNextTurn(0), "no mark is left");

        turns.markFinished(2);                      // player 2 is passed over from now on
        turns.afterMove(1);
        turns.afterMove(1);
        assertEquals(0, turns.getSkippedTurns(2));
        assertThrows(IllegalArgumentException.class, () -> turns.getSkippedTurns(3));
        assertThrows(IllegalArgumentException.class, () -> turns.getSkippedTurns(-1));
    }
}
