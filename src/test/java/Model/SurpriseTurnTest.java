package Model;

import Model.TurnManager.Outcome;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Surprise event 5 in {@link TurnManager} (SRS FR-S-07, assumption A7): the player loses the
 * next turn opportunity exactly once, with 2, 3 and 4 players, finished players and
 * consecutive losses.
 */
class SurpriseTurnTest {

    /** Lets every player in turn roll a 3 with no legal move and records who played. */
    private static List<Integer> nextPlayers(TurnManager turns, int count) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            order.add(turns.getCurrentPlayerIndex());
            assertEquals(Outcome.TURN_PASSED, turns.afterRoll(3, false));
        }
        return order;
    }

    @Test
    void withTwoPlayersTheOtherPlayerPlaysTwiceInARow() {
        TurnManager turns = new TurnManager(2);

        turns.loseNextTurn(0, false);

        assertTrue(turns.losesNextTurn(0));
        assertEquals(List.of(1, 1, 0, 1, 0), nextPlayers(turns, 5));
        assertFalse(turns.losesNextTurn(0), "the penalty is used once");
    }

    @Test
    void withThreePlayersTheLoserIsSkippedOnce() {
        TurnManager turns = new TurnManager(3);

        turns.loseNextTurn(0, false);

        assertEquals(List.of(1, 2, 1, 2, 0, 1), nextPlayers(turns, 6));
    }

    @Test
    void withFourPlayersAFinishedPlayerAndTheLoserAreBothSkipped() {
        TurnManager turns = new TurnManager(4);
        turns.markFinished(2);

        turns.loseNextTurn(0, false);

        assertEquals(List.of(1, 3, 1, 3, 0), nextPlayers(turns, 5));
    }

    @Test
    void afterASixOnlyTheExtraRollIsLost() {
        TurnManager turns = new TurnManager(3);
        assertEquals(Outcome.CHOOSE_PIECE, turns.afterRoll(6, true));   // the triggering move

        turns.loseNextTurn(0, true);

        assertEquals(1, turns.getCurrentPlayerIndex(), "the extra roll is lost");
        assertFalse(turns.losesNextTurn(0), "no second penalty later");
        assertEquals(0, turns.getSixesInARow());
        assertEquals(List.of(1, 2, 0), nextPlayers(turns, 3));
    }

    @Test
    void twoPlayersLosingInARowEachLoseOneTurn() {
        TurnManager turns = new TurnManager(3);
        turns.loseNextTurn(0, false);                     // player 0 owes a turn; 1 plays
        assertEquals(1, turns.getCurrentPlayerIndex());

        turns.loseNextTurn(1, false);                     // player 1 owes a turn too

        assertEquals(List.of(2, 2, 0, 1), nextPlayers(turns, 4));
    }

    @Test
    void aLoserWhoFinishesIsSimplySkippedFromThenOn() {
        TurnManager turns = new TurnManager(3);
        turns.loseNextTurn(0, false);

        turns.markFinished(0);

        assertEquals(List.of(1, 2, 1, 2), nextPlayers(turns, 4));
    }

    @Test
    void onlyTheCurrentPlayerCanLoseTheNextTurn() {
        TurnManager turns = new TurnManager(3);

        assertThrows(IllegalArgumentException.class, () -> turns.loseNextTurn(2, false));
        assertEquals(0, turns.getCurrentPlayerIndex(), "a rejected call changes nothing");
        assertFalse(turns.losesNextTurn(2), "and marks nobody");
    }

    @Test
    void askingAboutAPlayerWhoDoesNotExistIsRejected() {
        TurnManager turns = new TurnManager(3);

        assertThrows(IllegalArgumentException.class, () -> turns.losesNextTurn(3));
        assertThrows(IllegalArgumentException.class, () -> turns.losesNextTurn(-1));
    }
}
