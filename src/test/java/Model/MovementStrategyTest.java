package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the Strategy pattern: {@link MovementStrategy}, {@link RegularMovement}
 * (FR-G-10), {@link MultiplierMovement} (FR-G-11), {@link DiceRoll}, and the strategy as used
 * by its context {@link MoveService}.
 */
class MovementStrategyTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final Piece onRoute = red.getPieces().get(0);
    private final RegularMovement regular = new RegularMovement();
    private final MultiplierMovement multiplier = new MultiplierMovement();

    MovementStrategyTest() {
        onRoute.moveTo(5);
    }

    // ---- RegularMovement (FR-G-10) ----

    @Test
    void regularMovementMovesByTheRegularDie() {
        for (int value = 1; value <= 6; value++) {
            assertEquals(value, regular.steps(onRoute, board, DiceRoll.regularOnly(value)));
        }
    }

    @Test
    void regularMovementIgnoresAMultiplierValue() {
        assertEquals(4, regular.steps(onRoute, board, new DiceRoll(4, 3)));
    }

    // ---- MultiplierMovement (FR-G-11) ----

    @Test
    void multiplierMovementMovesRegularTimesNMinusOne() {
        for (int value = 1; value <= 6; value++) {
            for (int n = 1; n <= 6; n++) {
                assertEquals(value * (n - 1),
                        multiplier.steps(onRoute, board, new DiceRoll(value, n)),
                        "regular " + value + ", N " + n);
            }
        }
    }

    @Test
    void multiplierOfOneGivesZeroSteps() {
        for (int value = 1; value <= 6; value++) {
            assertEquals(0, multiplier.steps(onRoute, board, new DiceRoll(value, 1)));
        }
    }

    @Test
    void boundaryValuesOfBoostAndUltraBoost() {
        assertEquals(12, multiplier.steps(onRoute, board, new DiceRoll(6, BoostDie.MAX_VALUE)));
        assertEquals(30, multiplier.steps(onRoute, board, new DiceRoll(6, UltraBoostDie.MAX_VALUE)));
        assertEquals(1, multiplier.steps(onRoute, board, new DiceRoll(1, 2)));
    }

    @Test
    void pieceOnItsHomePathMovesByTheRegularDieOnly() {
        // Ludo Project V2: on the home path the multiplier is not used.
        int arrow = board.getStepsToArrow(PlayerColor.RED);
        onRoute.moveTo(arrow + 1);

        assertEquals(2, multiplier.steps(onRoute, board, new DiceRoll(2, 3)));
        assertEquals(2, multiplier.steps(onRoute, board, new DiceRoll(2, 1)), "N = 1 too");
    }

    @Test
    void pieceOnItsArrowSquareIsStillOnTheRoute() {
        onRoute.moveTo(board.getStepsToArrow(PlayerColor.RED));

        assertEquals(4, multiplier.steps(onRoute, board, new DiceRoll(2, 3)));
    }

    @Test
    void multiplierMovementNeedsTheMultiplierDie() {
        assertThrows(IllegalArgumentException.class,
                () -> multiplier.steps(onRoute, board, DiceRoll.regularOnly(4)));
    }

    @Test
    void strategiesRejectInvalidArguments() {
        Piece inCastle = red.getPieces().get(1);
        for (MovementStrategy strategy : List.of(regular, multiplier)) {
            assertThrows(IllegalArgumentException.class,
                    () -> strategy.steps(inCastle, board, new DiceRoll(6, 2)), "castle");
            assertThrows(IllegalArgumentException.class,
                    () -> strategy.steps(null, board, new DiceRoll(6, 2)));
            assertThrows(IllegalArgumentException.class,
                    () -> strategy.steps(onRoute, null, new DiceRoll(6, 2)));
            assertThrows(IllegalArgumentException.class,
                    () -> strategy.steps(onRoute, board, null));
        }
    }

    @Test
    void strategiesDescribeThemselves() {
        assertFalse(regular.usesMultiplierDie());
        assertTrue(multiplier.usesMultiplierDie());
        assertEquals("Regular", regular.getName());
        assertEquals("Multiplier", multiplier.getName());
        assertEquals("Regular movement", regular.toString());
    }

    // ---- Strategy selection from the dice of the Factory Method ----

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void strategyIsChosenFromTheDiceOfEachLevel(Difficulty difficulty) {
        DiceSet dice = DiceFactory.forDifficulty(difficulty).createDice(new Random(1));

        MovementStrategy strategy = MovementStrategy.forDice(dice);

        if (difficulty == Difficulty.EASY) {
            assertInstanceOf(RegularMovement.class, strategy);
        } else {
            assertInstanceOf(MultiplierMovement.class, strategy);
        }
        assertEquals(dice.hasMultiplierDie(), strategy.usesMultiplierDie());
    }

    @Test
    void forDiceRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> MovementStrategy.forDice(null));
    }

    @Test
    void realBoostAndUltraBoostRollsFollowTheFormula() {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            DiceSet dice = DiceFactory.forDifficulty(difficulty).createDice(new Random(7));
            Dice multiplierDie = dice.getMultiplierDie().orElseThrow();
            for (int i = 0; i < 1000; i++) {
                int value = dice.getStepDie().roll();
                int n = multiplierDie.roll();
                int steps = multiplier.steps(onRoute, board, new DiceRoll(value, n));
                assertEquals(value * (n - 1), steps);
                assertTrue(steps >= 0 && steps <= 6 * (multiplierDie.getMaxValue() - 1));
            }
        }
    }

    // ---- The context: MoveService uses whichever strategy it is given ----

    @Test
    void contextGivesDifferentTargetsWithDifferentStrategies() {
        MoveService moves = new MoveService(board, List.of(red, green), new RegularMovement());
        DiceRoll roll = new DiceRoll(3, 3);

        assertEquals(8, moves.targetProgress(onRoute, roll).getAsInt(), "regular: 5 + 3");

        moves.setMovementStrategy(new MultiplierMovement());
        assertEquals(11, moves.targetProgress(onRoute, roll).getAsInt(), "multiplier: 5 + 3 x 2");
        assertEquals(6, moves.stepsFor(onRoute, roll));
    }

    @Test
    void zeroStepsIsNoMoveButASixStillLetsAPieceLeaveTheCastle() {
        MoveService moves = new MoveService(board, List.of(red, green), new MultiplierMovement());
        Piece inCastle = red.getPieces().get(1);

        assertFalse(moves.canMove(onRoute, new DiceRoll(6, 1)), "6 x 0 = 0 steps");
        assertTrue(moves.canMove(inCastle, new DiceRoll(6, 1)), "FR-G-12: N is ignored");
        assertFalse(moves.canMove(inCastle, new DiceRoll(5, 3)), "only a regular 6 enters");
        assertEquals(List.of(inCastle, red.getPieces().get(2), red.getPieces().get(3)),
                moves.legalMoves(red, new DiceRoll(6, 1)));
    }

    @Test
    void onASixThePlayerMayEnterOrMoveByTheMultipliedSteps() {
        // FR-G-13: with a regular 6 both actions are offered.
        MoveService moves = new MoveService(board, List.of(red, green), new MultiplierMovement());

        List<Piece> legal = moves.legalMoves(red, new DiceRoll(6, 2));

        assertEquals(red.getPieces(), legal);
        MoveResult moved = moves.apply(onRoute, new DiceRoll(6, 2));
        assertEquals(11, moved.toProgress(), "5 + 6 x 1");
    }

    @Test
    void multipliedStepsMustStillFinishExactly() {
        MoveService moves = new MoveService(board, List.of(red, green), new MultiplierMovement());
        int arrow = board.getStepsToArrow(PlayerColor.RED);
        onRoute.moveTo(arrow - 2);

        assertFalse(moves.canMove(onRoute, new DiceRoll(5, 3)), "10 steps pass the finish");
        assertTrue(moves.canMove(onRoute, new DiceRoll(4, 2)), "4 steps reach home step 2");
    }

    // ---- DiceRoll ----

    @Test
    void diceRollValidatesAndDescribesItsValues() {
        DiceRoll easy = DiceRoll.regularOnly(6);
        assertTrue(easy.isSix());
        assertFalse(easy.hasMultiplier());
        assertEquals("6", easy.toString());

        DiceRoll medium = new DiceRoll(2, 3);
        assertFalse(medium.isSix());
        assertTrue(medium.hasMultiplier());
        assertEquals("2 x N=3", medium.toString());

        assertThrows(IllegalArgumentException.class, () -> DiceRoll.regularOnly(0));
        assertThrows(IllegalArgumentException.class, () -> new DiceRoll(3, -1));
    }
}
