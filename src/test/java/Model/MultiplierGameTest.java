package Model;

import Model.TurnManager.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests: {@link Game} as the client that chooses the movement strategy and rolls
 * the multiplier die (FR-G-06, FR-G-10..14). The Medium and Hard boards are not built yet, so
 * the multiplier dice are played on the Easy board; the movement rules do not depend on the
 * board's size.
 */
class MultiplierGameTest {

    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

    /** A game whose regular and multiplier dice return the given values in order. */
    private static Game gameWith(int[] regular, int[] multiplier) {
        DiceSet dice = new DiceSet(new ScriptedDie(regular), new ScriptedDie(multiplier));
        return new Game(TWO_PLAYERS, dice, new Random(2026));
    }

    private static Piece piece(Game game, int player, int number) {
        return game.getPlayers().get(player).getPieces().get(number);
    }

    @Test
    void easyGameUsesRegularMovementAndRollsNoMultiplier() {
        Game game = new Game(TWO_PLAYERS, new ScriptedDie(3), new Random(2026));

        RollResult roll = game.roll();

        assertInstanceOf(RegularMovement.class, game.getMovementStrategy());
        assertFalse(roll.hasMultiplier());
        assertEquals(DiceRoll.NO_MULTIPLIER, roll.multiplierValue());
        assertEquals(DiceRoll.regularOnly(3), game.getLastDiceRoll());
    }

    @Test
    void gameWithAMultiplierDieUsesMultiplierMovement() {
        Game game = gameWith(new int[] {2}, new int[] {3});
        Piece first = piece(game, 0, 0);
        first.moveTo(5);

        RollResult roll = game.roll();

        assertInstanceOf(MultiplierMovement.class, game.getMovementStrategy());
        assertTrue(roll.hasMultiplier());
        assertEquals(2, roll.value());
        assertEquals(3, roll.multiplierValue());
        assertEquals(new DiceRoll(2, 3), roll.diceRoll());
        assertEquals(4, game.stepsFor(first), "2 x (3 - 1)");

        MoveResult moved = game.move(first);
        assertEquals(9, moved.toProgress());
    }

    @Test
    void multiplierOfOnePassesTheTurnWhenNothingCanEnter() {
        Game game = gameWith(new int[] {4}, new int[] {1});
        piece(game, 0, 0).moveTo(5);

        RollResult roll = game.roll();

        assertEquals(Outcome.TURN_PASSED, roll.outcome(), "4 x 0 = 0 steps (FR-G-16)");
        assertSame(game.getPlayers().get(1), game.getCurrentPlayer());
    }

    @Test
    void regularSixWithMultiplierOneStillEntersAndRollsAgain() {
        Game game = gameWith(new int[] {6, 2}, new int[] {1, 2});
        Piece onBoard = piece(game, 0, 0);
        onBoard.moveTo(5);

        RollResult six = game.roll();
        assertFalse(six.legalMoves().contains(onBoard), "6 x 0 = 0 steps");
        assertEquals(3, six.legalMoves().size(), "the castle pieces may enter (FR-G-12)");

        game.move(piece(game, 0, 1));
        assertSame(game.getPlayers().get(0), game.getCurrentPlayer(), "a regular 6 rolls again");
    }

    @Test
    void threeSixesAreCountedOnTheRegularDieOnly() {
        Game game = gameWith(new int[] {6, 6, 6}, new int[] {2, 3, 1});
        Piece first = piece(game, 0, 0);

        game.roll();
        game.move(first);                        // enters
        game.roll();
        game.move(first);                        // 6 x 2 = 12 steps
        RollResult third = game.roll();

        assertEquals(Outcome.TURN_FORFEITED, third.outcome());
        assertEquals(12, first.getProgress());
    }

    @Test
    void homePathPieceMovesByTheRegularDieWhileRoutePieceIsMultiplied() {
        // Ludo Project V2: the player chooses between the two step counts of one roll.
        Game game = gameWith(new int[] {2}, new int[] {3});
        Piece onRoute = piece(game, 0, 0);
        Piece onHomePath = piece(game, 0, 1);
        int arrow = game.getBoard().getStepsToArrow(PlayerColor.RED);
        onRoute.moveTo(10);
        onHomePath.moveTo(arrow + 1);

        RollResult roll = game.roll();

        assertEquals(List.of(onRoute, onHomePath), roll.legalMoves());
        assertEquals(4, game.stepsFor(onRoute));
        assertEquals(2, game.stepsFor(onHomePath));
        assertEquals(arrow + 3, game.move(onHomePath).toProgress());
    }

    @Test
    void mediumAndHardDiceFromTheFactoryDriveTheStrategy() {
        for (Difficulty level : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            DiceSet dice = DiceFactory.forDifficulty(level).createDice(new Random(3));
            Game game = new Game(TWO_PLAYERS, dice, new Random(2026));

            RollResult roll = game.roll();

            assertInstanceOf(MultiplierMovement.class, game.getMovementStrategy());
            Dice multiplierDie = dice.getMultiplierDie().orElseThrow();
            assertTrue(roll.multiplierValue() >= multiplierDie.getMinValue()
                    && roll.multiplierValue() <= multiplierDie.getMaxValue(), level.name());
        }
    }

    @Test
    void stepsAreUnknownBeforeTheFirstRoll() {
        Game game = gameWith(new int[] {2}, new int[] {2});

        assertNull(game.getLastDiceRoll());
        assertThrows(IllegalStateException.class, () -> game.stepsFor(piece(game, 0, 0)));
    }
}
