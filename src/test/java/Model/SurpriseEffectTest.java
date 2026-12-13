package Model;

import Model.QuestionEffectResult.Limit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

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
 * Developer: Modafar Abu Ria. Every test is deterministic: pieces are placed directly and the
 * die value of event 2 is passed in.
 */
class SurpriseEffectTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final MoveService moves = new MoveService(board, List.of(red, green));
    private final SurpriseEffect effect = new SurpriseEffect(board, List.of(red, green),
            moves.getDoubleBlockRules(), moves.getCaptureRules());

    private final Piece red0 = red.getPieces().get(0);
    private final Piece red1 = red.getPieces().get(1);
    private final Piece green0 = green.getPieces().get(0);
    private final Piece green1 = green.getPieces().get(1);
    private final Piece green2 = green.getPieces().get(2);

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

    // SE-01 (FR-S-03)
    @Test
    void goToFinishMovesThePieceStraightToItsFinish() {
        red0.moveTo(20);

        SurpriseResult result = effect.goToFinish(red, red0);

        assertTrue(red0.isFinished(board));
        assertEquals(SurpriseEvent.GO_TO_FINISH, result.event());
        assertSame(red0, result.movedPiece());
        assertEquals(20, result.fromProgress());
        assertEquals(board.getFinishProgress(PlayerColor.RED), result.toProgress());
        assertTrue(result.finished());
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

    // SE-03 (FR-S-05)
    @Test
    void backToCastleReturnsThePieceToItsCastle() {
        red0.moveTo(17);

        SurpriseResult result = effect.backToCastle(red, red0);

        assertTrue(red0.isInCastle());
        assertEquals(SurpriseEvent.BACK_TO_CASTLE, result.event());
        assertEquals(17, result.fromProgress());
        assertEquals(Piece.IN_CASTLE, result.toProgress());
        assertTrue(result.moved());
    }

    // SE-04 (FR-S-05)
    @Test
    void backToCastleDissolvesTheDoubleBlockThePieceWasPartOf() {
        red0.moveTo(17);
        red1.moveTo(17);
        Square square = red0.getSquare(board);
        assertTrue(moves.getDoubleBlockRules().isDoubleBlock(square));

        effect.backToCastle(red, red0);

        assertFalse(moves.getDoubleBlockRules().isDoubleBlock(square));
    }

    // SE-05 (FR-S-06)
    @Test
    void backThreeMovesThePieceBackThreeSteps() {
        red0.moveTo(20);

        SurpriseResult result = effect.backThree(red, red0);

        assertEquals(17, red0.getProgress());
        assertEquals(SurpriseEvent.BACK_THREE, result.event());
        assertEquals(Limit.NONE, result.limit());
    }

    // SE-06 (FR-S-06)
    @Test
    void backThreeStopsAtTheOwnersStartSquare() {
        red0.moveTo(2);

        SurpriseResult result = effect.backThree(red, red0);

        assertEquals(0, red0.getProgress());
        assertFalse(red0.isInCastle(), "never back to the castle");
        assertEquals(Limit.STOPPED_AT_START, result.limit());
    }

    // SE-07 (FR-S-06)
    @Test
    void backThreeStopsBeforeAnOpponentsDoubleBlock() {
        red0.moveTo(20);
        int blocked = 18;
        green0.moveTo(progressAt(PlayerColor.GREEN, blocked));
        green1.moveTo(progressAt(PlayerColor.GREEN, blocked));

        SurpriseResult result = effect.backThree(red, red0);

        assertEquals(19, red0.getProgress());
        assertEquals(Limit.STOPPED_BEFORE_BLOCK, result.limit());
    }

    // SE-08 (FR-S-06)
    @Test
    void backThreeCapturesALoneOpponentWhereItLands() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) + 3);

        SurpriseResult result = effect.backThree(red, red0);

        assertEquals(List.of(green0), result.captured());
        assertTrue(green0.isInCastle());
    }

    // SE-09 (FR-S-06)
    @Test
    void backThreeCapturesNothingOnAProtectedSquare() {
        int star = squareOfType(SquareType.PROTECTION);
        green0.moveTo(progressAt(PlayerColor.GREEN, star));
        red0.moveTo(progressAt(PlayerColor.RED, star) + 3);

        SurpriseResult result = effect.backThree(red, red0);

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
    }

    // SE-10 (FR-S-04)
    @Test
    void opponentStepsAreHalfTheRollRoundedUp() {
        int[] expected = {1, 1, 2, 2, 3, 3};
        for (int roll = 1; roll <= 6; roll++) {
            assertEquals(expected[roll - 1], SurpriseEffect.opponentSteps(roll), "roll " + roll);
        }
        assertThrows(IllegalArgumentException.class, () -> SurpriseEffect.opponentSteps(0));
        assertThrows(IllegalArgumentException.class, () -> SurpriseEffect.opponentSteps(7));
    }

    // SE-11 (FR-S-04)
    @Test
    void moveOpponentBackMovesTheChosenPieceBackHalfTheRoll() {
        red0.moveTo(10);
        green0.moveTo(20);

        SurpriseResult result = effect.moveOpponentBack(red, red0, green0, 5);

        assertEquals(17, green0.getProgress(), "5 rounded up to 3 steps back");
        assertEquals(10, red0.getProgress(), "the triggering piece does not move");
        assertEquals(SurpriseEvent.MOVE_OPPONENT_BACK, result.event());
        assertSame(green0, result.movedPiece());
        assertEquals(5, result.dieRoll());
    }

    // SE-12 (FR-S-04)
    @Test
    void moveOpponentBackStopsAtTheOpponentsStartSquare() {
        red0.moveTo(10);
        green0.moveTo(1);

        SurpriseResult result = effect.moveOpponentBack(red, red0, green0, 6);

        assertEquals(0, green0.getProgress());
        assertEquals(Limit.STOPPED_AT_START, result.limit());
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
    void moveOpponentBackRejectsIneligibleTargetsAndChangesNothing() {
        red0.moveTo(10);
        red1.moveTo(12);
        green2.moveTo(board.getFinishProgress(PlayerColor.GREEN));

        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, red1, 4), "own piece");
        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, green0, 4), "castle piece");
        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, green2, 4), "finished piece");
        assertThrows(IllegalArgumentException.class,
                () -> effect.moveOpponentBack(red, red0, null, 4));
        assertEquals(12, red1.getProgress());
        assertTrue(green0.isInCastle());
    }

    // SE-15 (FR-S-07, FR-S-08, FR-S-09)
    @Test
    void noMoveReportsTheEventWithoutMovingAnyPiece() {
        red0.moveTo(10);

        SurpriseResult result = effect.noMove(SurpriseEvent.LOSE_NEXT_TURN, red, red0);

        assertEquals(SurpriseEvent.LOSE_NEXT_TURN, result.event());
        assertSame(red, result.player());
        assertSame(red0, result.piece());
        assertNull(result.movedPiece());
        assertFalse(result.moved());
        assertEquals(10, red0.getProgress());
    }

    // SE-16 (FR-S-03..06, input validation)
    @Test
    void effectsRejectPiecesThatAreNotOnTheBoardOrNotThePlayers() {
        green0.moveTo(10);
        red1.moveTo(board.getFinishProgress(PlayerColor.RED));

        assertThrows(IllegalArgumentException.class, () -> effect.backThree(red, red0), "castle");
        assertThrows(IllegalArgumentException.class, () -> effect.goToFinish(red, red1), "finished");
        assertThrows(IllegalArgumentException.class, () -> effect.backToCastle(red, green0),
                "another player's piece");
        assertThrows(IllegalArgumentException.class,
                () -> effect.noMove(null, green, green0));
        assertThrows(IllegalArgumentException.class,
                () -> effect.eligibleTargets(new Player("Noa", PlayerColor.BLUE)));
    }
}
