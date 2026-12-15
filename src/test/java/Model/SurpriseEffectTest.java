package Model;

import Model.QuestionEffectResult.Limit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Exercise 6 unit tests of one class: {@link SurpriseEffect}, the effects of the Surprise
 * events that move a piece (SRS FR-S-03..06; FR-S-04 as changed by Ludo V2).
 * Developer: Modafar Abu Ria.
 * <p>
 * Every test is small and independent: {@link #setUp()} builds a new board, two players and
 * a new {@code SurpriseEffect} before each test (JUnit 5 also creates a new instance of this
 * class for every test), pieces are placed directly, and the die value of event 2 is passed
 * in, so no test depends on another one or on chance. Each invalid input is its own test, so
 * one failure does not hide another. Nothing is written outside memory, so no
 * {@code @AfterEach} clean-up is needed.
 */
class SurpriseEffectTest {

    private Board board;
    private Player red;
    private Player green;
    private MoveService moves;
    private SurpriseEffect effect;

    private Piece red0;
    private Piece red1;
    private Piece green0;
    private Piece green1;
    private Piece green2;

    /** Test fixture: a seeded Easy board, Dana (Red) and Omar (Green), all pieces at home. */
    @BeforeEach
    void setUp() {
        board = BoardFactory.createEasy(new Random(2026));
        red = new Player("Dana", PlayerColor.RED);
        green = new Player("Omar", PlayerColor.GREEN);
        moves = new MoveService(board, List.of(red, green));
        effect = new SurpriseEffect(board, List.of(red, green),
                moves.getDoubleBlockRules(), moves.getCaptureRules());
        red0 = red.getPieces().get(0);
        red1 = red.getPieces().get(1);
        green0 = green.getPieces().get(0);
        green1 = green.getPieces().get(1);
        green2 = green.getPieces().get(2);
    }

    /** @return progress at which a piece of this colour stands on a route square, or -1 */
    private int progressAt(PlayerColor color, int routeIndex) {
        int progress = Math.floorMod(routeIndex - board.getStartIndex(color), board.getRouteLength());
        return progress <= board.getStepsToArrow(color) ? progress : -1;
    }

    /** @return a route square of the type with Red progress 10-45 and Green able to stand on it */
    private int squareOfType(SquareType type) {
        for (int index : board.getRouteIndexesOfType(type)) {
            int redProgress = progressAt(PlayerColor.RED, index);
            if (redProgress >= 10 && redProgress <= 45 && progressAt(PlayerColor.GREEN, index) >= 0) {
                return index;
            }
        }
        return fail("no suitable " + type + " square");
    }

    // ---- Event 1 (FR-S-03) ----

    // SE-01 (FR-S-03)
    @Test
    void goToFinishMovesThePieceStraightToItsFinish() {
        red0.moveTo(20);

        SurpriseResult result = effect.goToFinish(red, red0);

        assertAll("event 1 from progress 20",
                () -> assertTrue(red0.isFinished(board)),
                () -> assertEquals(SurpriseEvent.GO_TO_FINISH, result.event()),
                () -> assertSame(red0, result.movedPiece()),
                () -> assertEquals(20, result.fromProgress()),
                () -> assertEquals(board.getFinishProgress(PlayerColor.RED), result.toProgress()),
                () -> assertTrue(result.finished()));
    }

    // SE-02 (FR-S-03)
    @Test
    void goToFinishIgnoresTheExactRollAndDoubleBlocksOnTheWay() {
        // FR-M-09 names event 1 as the exception to exact movement.
        red0.moveTo(5);
        int blocked = 8;                                   // Red progress 8 = route index 8
        green0.moveTo(progressAt(PlayerColor.GREEN, blocked));
        green1.moveTo(progressAt(PlayerColor.GREEN, blocked));

        effect.goToFinish(red, red0);

        assertTrue(red0.isFinished(board));
    }

    // ---- Event 3 (FR-S-05) ----

    // SE-03 (FR-S-05)
    @Test
    void backToCastleReturnsThePieceToItsCastle() {
        red0.moveTo(17);

        SurpriseResult result = effect.backToCastle(red, red0);

        assertAll("event 3 from progress 17",
                () -> assertTrue(red0.isInCastle()),
                () -> assertEquals(SurpriseEvent.BACK_TO_CASTLE, result.event()),
                () -> assertEquals(17, result.fromProgress()),
                () -> assertEquals(Piece.IN_CASTLE, result.toProgress()),
                () -> assertTrue(result.moved()));
    }

    // SE-04 (FR-S-05)
    @Test
    void backToCastleDissolvesTheDoubleBlockThePieceWasPartOf() {
        red0.moveTo(17);
        red1.moveTo(17);
        Square square = red0.getSquare(board);
        assertTrue(moves.getDoubleBlockRules().isDoubleBlock(square), "precondition: a block");

        effect.backToCastle(red, red0);

        assertFalse(moves.getDoubleBlockRules().isDoubleBlock(square));
    }

    // ---- Event 4 (FR-S-06) ----

    // SE-05 (FR-S-06)
    @Test
    void backThreeMovesThePieceBackThreeSteps() {
        red0.moveTo(20);

        SurpriseResult result = effect.backThree(red, red0);

        assertAll("event 4 from progress 20",
                () -> assertEquals(17, red0.getProgress()),
                () -> assertEquals(SurpriseEvent.BACK_THREE, result.event()),
                () -> assertEquals(Limit.NONE, result.limit()));
    }

    // SE-06 (FR-S-06)
    @Test
    void backThreeStopsAtTheOwnersStartSquare() {
        red0.moveTo(2);

        SurpriseResult result = effect.backThree(red, red0);

        assertAll("event 4 from progress 2",
                () -> assertEquals(0, red0.getProgress()),
                () -> assertFalse(red0.isInCastle(), "never back to the castle"),
                () -> assertEquals(Limit.STOPPED_AT_START, result.limit()));
    }

    // SE-07 (FR-S-06)
    @Test
    void backThreeStopsBeforeAnOpponentsDoubleBlock() {
        red0.moveTo(20);
        int blocked = 18;
        green0.moveTo(progressAt(PlayerColor.GREEN, blocked));
        green1.moveTo(progressAt(PlayerColor.GREEN, blocked));

        SurpriseResult result = effect.backThree(red, red0);

        assertAll("event 4 with a Green block 2 squares behind",
                () -> assertEquals(19, red0.getProgress()),
                () -> assertEquals(Limit.STOPPED_BEFORE_BLOCK, result.limit()));
    }

    // SE-08 (FR-S-06)
    @Test
    void backThreeCapturesALoneOpponentWhereItLands() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) + 3);

        SurpriseResult result = effect.backThree(red, red0);

        assertAll("capture on a Regular square",
                () -> assertEquals(List.of(green0), result.captured()),
                () -> assertTrue(green0.isInCastle()));
    }

    // SE-09 (FR-S-06)
    @Test
    void backThreeCapturesNothingOnAProtectedSquare() {
        int star = squareOfType(SquareType.PROTECTION);
        green0.moveTo(progressAt(PlayerColor.GREEN, star));
        red0.moveTo(progressAt(PlayerColor.RED, star) + 3);

        SurpriseResult result = effect.backThree(red, red0);

        assertAll("no capture on a Protection square",
                () -> assertFalse(result.capturedAny()),
                () -> assertFalse(green0.isInCastle()));
    }

    // ---- Event 2 (FR-S-04 as changed by Ludo V2) ----

    // SE-10 (FR-S-04)
    @ParameterizedTest(name = "roll {0} -> {1} step(s) back")
    @CsvSource({"1, 1", "2, 1", "3, 2", "4, 2", "5, 3", "6, 3"})
    void opponentStepsAreHalfTheRollRoundedUp(int roll, int expectedSteps) {
        assertEquals(expectedSteps, SurpriseEffect.opponentSteps(roll));
    }

    // SE-17 (FR-S-04)
    @ParameterizedTest(name = "roll {0} is rejected")
    @ValueSource(ints = {0, 7})
    void opponentStepsRejectRollsOutsideOneToSix(int roll) {
        assertThrows(IllegalArgumentException.class, () -> SurpriseEffect.opponentSteps(roll));
    }

    // SE-11 (FR-S-04)
    @Test
    void moveOpponentBackMovesTheChosenPieceBackHalfTheRoll() {
        red0.moveTo(10);
        green0.moveTo(20);

        SurpriseResult result = effect.moveOpponentBack(red, red0, green0, 5);

        assertAll("event 2, roll 5",
                () -> assertEquals(17, green0.getProgress(), "5 rounded up to 3 steps back"),
                () -> assertEquals(10, red0.getProgress(), "the triggering piece does not move"),
                () -> assertEquals(SurpriseEvent.MOVE_OPPONENT_BACK, result.event()),
                () -> assertSame(green0, result.movedPiece()),
                () -> assertEquals(5, result.dieRoll()));
    }

    // SE-12 (FR-S-04)
    @Test
    void moveOpponentBackStopsAtTheOpponentsStartSquare() {
        red0.moveTo(10);
        green0.moveTo(1);

        SurpriseResult result = effect.moveOpponentBack(red, red0, green0, 6);

        assertAll("event 2, roll 6, opponent at progress 1",
                () -> assertEquals(0, green0.getProgress()),
                () -> assertEquals(Limit.STOPPED_AT_START, result.limit()));
    }

    // SE-13 (FR-S-04)
    @Test
    void eligibleTargetsAreOpponentPiecesOnTheRouteOrHomePathOnly() {
        green0.moveTo(20);                                              // on the route
        green1.moveTo(board.getStepsToArrow(PlayerColor.GREEN) + 2);    // on its home path
        green2.moveTo(board.getFinishProgress(PlayerColor.GREEN));      // finished
        red0.moveTo(10);                                                // own piece

        assertEquals(List.of(green0, green1), effect.eligibleTargets(red),
                "no own piece, no castle piece, no finished piece");
    }

    // SE-14 (FR-S-04)
    @Test
    void moveOpponentBackRejectsThePlayersOwnPiece() {
        red0.moveTo(10);
        red1.moveTo(12);

        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, red1, 4));
        assertEquals(12, red1.getProgress(), "the rejected piece did not move");
    }

    // SE-18 (FR-S-04)
    @Test
    void moveOpponentBackRejectsAnOpponentPieceInItsCastle() {
        red0.moveTo(10);

        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, green0, 4));
        assertTrue(green0.isInCastle(), "the rejected piece stayed in its castle");
    }

    // SE-19 (FR-S-04)
    @Test
    void moveOpponentBackRejectsAFinishedOpponentPiece() {
        red0.moveTo(10);
        int finish = board.getFinishProgress(PlayerColor.GREEN);
        green2.moveTo(finish);

        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, green2, 4));
        assertEquals(finish, green2.getProgress(), "the rejected piece stayed finished");
    }

    // SE-20 (FR-S-04)
    @Test
    void moveOpponentBackRejectsANullTarget() {
        red0.moveTo(10);

        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, null, 4));
    }

    // ---- Events 5 and 6: report only (FR-S-07..09) ----

    // SE-15 (FR-S-07, FR-S-08, FR-S-09)
    @Test
    void noMoveReportsTheEventWithoutMovingAnyPiece() {
        red0.moveTo(10);

        SurpriseResult result = effect.noMove(SurpriseEvent.LOSE_NEXT_TURN, red, red0);

        assertAll("report of event 5",
                () -> assertEquals(SurpriseEvent.LOSE_NEXT_TURN, result.event()),
                () -> assertSame(red, result.player()),
                () -> assertSame(red0, result.piece()),
                () -> assertNull(result.movedPiece()),
                () -> assertFalse(result.moved()),
                () -> assertEquals(10, red0.getProgress()));
    }

    // ---- Invalid input: one test per kind (FR-S-03..06) ----

    // SE-16 (FR-S-06)
    @Test
    void effectsRejectAPieceInItsCastle() {
        assertThrows(IllegalArgumentException.class, () -> effect.backThree(red, red0));
        assertTrue(red0.isInCastle(), "the rejected piece stayed in its castle");
    }

    // SE-21 (FR-S-03)
    @Test
    void effectsRejectAFinishedPiece() {
        red1.moveTo(board.getFinishProgress(PlayerColor.RED));

        assertThrows(IllegalArgumentException.class, () -> effect.goToFinish(red, red1));
    }

    // SE-22 (FR-S-05)
    @Test
    void effectsRejectAnotherPlayersPiece() {
        green0.moveTo(10);

        assertThrows(IllegalArgumentException.class, () -> effect.backToCastle(red, green0));
        assertEquals(10, green0.getProgress(), "the other player's piece did not move");
    }

    // SE-23 (FR-S-09)
    @Test
    void noMoveRejectsANullEvent() {
        green0.moveTo(10);

        assertThrows(IllegalArgumentException.class, () -> effect.noMove(null, green, green0));
    }

    // SE-24 (FR-S-04)
    @Test
    void eligibleTargetsRejectAPlayerWhoIsNotInTheGame() {
        assertThrows(IllegalArgumentException.class,
                () -> effect.eligibleTargets(new Player("Noa", PlayerColor.BLUE)));
    }
}
