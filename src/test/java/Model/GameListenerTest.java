package Model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the Observer pattern: {@link Game} as subject, {@link GameListener} as observer. */
class GameListenerTest {

    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

    /** Writes down every event it is told about. */
    private static final class RecordingListener implements GameListener {
        final List<String> events = new ArrayList<>();
        RollResult lastRoll;
        MoveResult lastMove;
        Player lastMover;

        @Override
        public void diceRolled(Game game, RollResult roll) {
            events.add("roll " + roll.value());
            lastRoll = roll;
        }

        @Override
        public void pieceMoved(Game game, Player mover, MoveResult result) {
            events.add("move");
            lastMover = mover;
            lastMove = result;
        }

        @Override
        public void gameOver(Game game) {
            events.add("over");
        }
    }

    private static Game gameWithRolls(int... rolls) {
        return new Game(TWO_PLAYERS, new ScriptedDie(rolls), new Random(2026));
    }

    @Test
    void listenerIsToldAboutARollWithTheSameResultTheGameReturns() {
        Game game = gameWithRolls(3);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        RollResult roll = game.roll();

        assertEquals(List.of("roll 3"), listener.events);
        assertEquals(roll, listener.lastRoll);
    }

    @Test
    void listenerIsToldAboutAMoveAndWhoMoved() {
        Game game = gameWithRolls(6);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        Player dana = game.getCurrentPlayer();

        game.roll();
        MoveResult move = game.move(game.getLegalMoves().get(0));

        assertEquals(List.of("roll 6", "move"), listener.events);
        assertSame(dana, listener.lastMover);
        assertEquals(move, listener.lastMove);
    }

    @Test
    void everyRegisteredListenerIsTold() {
        Game game = gameWithRolls(2);
        RecordingListener first = new RecordingListener();
        RecordingListener second = new RecordingListener();
        game.addListener(first);
        game.addListener(second);

        game.roll();

        assertEquals(List.of("roll 2"), first.events);
        assertEquals(List.of("roll 2"), second.events);
    }

    @Test
    void addingTheSameListenerTwiceTellsItOnce() {
        Game game = gameWithRolls(4);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        game.addListener(listener);

        game.roll();

        assertEquals(List.of("roll 4"), listener.events);
    }

    @Test
    void removedListenerIsNoLongerTold() {
        Game game = gameWithRolls(1, 2);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        game.roll();

        game.removeListener(listener);
        game.roll();

        assertEquals(List.of("roll 1"), listener.events);
    }

    @Test
    void nullListenerIsRejected() {
        Game game = gameWithRolls();

        assertThrows(IllegalArgumentException.class, () -> game.addListener(null));
    }

    @Test
    void listenerIsToldOnceWhenTheGameIsOver() {
        Game game = new Game(TWO_PLAYERS, new RegularDie(new Random(7)), new Random(7));
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        for (int step = 0; step < 100_000 && !game.isOver(); step++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            } else {
                game.move(game.getLegalMoves().get(0));
            }
        }

        assertTrue(game.isOver());
        assertEquals(1, listener.events.stream().filter("over"::equals).count());
        assertEquals("over", listener.events.get(listener.events.size() - 1));
    }
}
