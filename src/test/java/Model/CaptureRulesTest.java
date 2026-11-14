package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Unit tests for {@link CaptureRules} (SRS FR-M-03..05, US-4): one test per edge case,
 * as required by the high control level in SDP 5.3.4.
 */
class CaptureRulesTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final Player yellow = new Player("Lior", PlayerColor.YELLOW);
    private final MoveService moves = new MoveService(board, List.of(red, green, yellow));
    private final CaptureRules captures = moves.getCaptureRules();

    private final Piece red0 = red.getPieces().get(0);
    private final Piece red1 = red.getPieces().get(1);
    private final Piece green0 = green.getPieces().get(0);
    private final Piece green1 = green.getPieces().get(1);
    private final Piece yellow0 = yellow.getPieces().get(0);

    /** @return progress at which a piece of this colour stands on a route square, or -1 */
    private int progressAt(PlayerColor color, int routeIndex) {
        int progress = Math.floorMod(routeIndex - board.getStartIndex(color), board.getRouteLength());
        return progress <= board.getStepsToArrow(color) ? progress : -1;
    }

    /** @return a route square of the type that Red reaches with progress >= 4 and Green can stand on */
    private int squareOfType(SquareType type) {
        for (int index : board.getRouteIndexesOfType(type)) {
            if (progressAt(PlayerColor.RED, index) >= 4 && progressAt(PlayerColor.GREEN, index) >= 0) {
                return index;
            }
        }
        return fail("no " + type + " square that Red and Green can both reach");
    }

    /** Like {@link #squareOfType}, but Yellow can also stand on the square. */
    private int squareForThreeColours(SquareType type) {
        for (int index : board.getRouteIndexesOfType(type)) {
            if (progressAt(PlayerColor.RED, index) >= 4 && progressAt(PlayerColor.GREEN, index) >= 0
                    && progressAt(PlayerColor.YELLOW, index) >= 0) {
                return index;
            }
        }
        return fail("no " + type + " square that Red, Green and Yellow can all reach");
    }

    // ---- FR-M-03: exactly one opponent piece on an unprotected landing square is captured ----

    @Test
    void loneOpponentPieceOnTheLandingSquareGoesBackToItsCastle() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 2);

        MoveResult result = moves.apply(red0, 2);

        assertEquals(List.of(green0), result.captured());
        assertTrue(green0.isInCastle());
        assertEquals(Piece.IN_CASTLE, green0.getProgress());
        assertFalse(red0.isInCastle(), "the capturing piece stays on the square");
    }

    @Test
    void capturedPieceMustRollASixToComeBack() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 1);
        moves.apply(red0, 1);

        for (int roll = 1; roll <= 5; roll++) {
            assertFalse(moves.canMove(green0, roll), "roll " + roll);
        }
        assertTrue(moves.canMove(green0, 6));
    }

    @Test
    void opponentOnAnotherColoursArrowSquareCanBeCaptured() {
        // Arrow squares are not protected (FR-B-07); Yellow's arrow is a normal square for Red and Green.
        int yellowArrow = board.getArrowIndex(PlayerColor.YELLOW);
        green0.moveTo(progressAt(PlayerColor.GREEN, yellowArrow));
        red0.moveTo(progressAt(PlayerColor.RED, yellowArrow) - 3);

        MoveResult result = moves.apply(red0, 3);

        assertEquals(List.of(green0), result.captured());
    }

    @Test
    void onlyTheLonePieceIsCapturedWhenAnotherOpponentHasAPairElsewhere() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        green1.moveTo(progressAt(PlayerColor.GREEN, square) + 1); // a different square

        MoveResult result = moves.apply(placeRedBefore(square, 3), 3);

        assertEquals(List.of(green0), result.captured());
        assertFalse(green1.isInCastle());
    }

    @Test
    void pairOfOpponentPiecesIsNotCaptured() {
        // Two pieces of one colour are a Double Block (FR-M-06, Iteration 2): never captured.
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        green1.moveTo(progressAt(PlayerColor.GREEN, square));

        MoveResult result = moves.apply(placeRedBefore(square, 3), 3);

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
        assertFalse(green1.isInCastle());
    }

    @Test
    void twoSinglePiecesOfDifferentOpponentsAreNotCaptured() {
        // FR-M-03 captures only when the square holds exactly one opponent piece in total.
        int square = squareForThreeColours(SquareType.REGULAR);
        int yellowProgress = progressAt(PlayerColor.YELLOW, square);
        if (yellowProgress < 0) {
            fail("Yellow cannot stand on square " + square);
        }
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        yellow0.moveTo(yellowProgress);

        MoveResult result = moves.apply(placeRedBefore(square, 3), 3);

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
        assertFalse(yellow0.isInCastle());
    }

    // ---- FR-M-04 (protected squares) and FR-M-05 (different colours share them) ----

    @Test
    void threeColoursCanShareAProtectionSquare() {
        int star = squareForThreeColours(SquareType.PROTECTION);
        int yellowProgress = progressAt(PlayerColor.YELLOW, star);
        if (yellowProgress < 0) {
            fail("Yellow cannot stand on square " + star);
        }
        green0.moveTo(progressAt(PlayerColor.GREEN, star));
        yellow0.moveTo(yellowProgress);

        MoveResult result = moves.apply(placeRedBefore(star, 1), 1);

        assertFalse(result.capturedAny());
        assertEquals(star, red0.getSquare(board).getIndex());
        assertSame(green0.getSquare(board), yellow0.getSquare(board));
    }

    @Test
    void noCaptureOnAProtectionSquare() {
        int star = squareOfType(SquareType.PROTECTION);
        green0.moveTo(progressAt(PlayerColor.GREEN, star));

        MoveResult result = moves.apply(placeRedBefore(star, 2), 2);

        assertFalse(result.capturedAny());
        assertSame(green0.getSquare(board), red0.getSquare(board), "both pieces share the star");
    }

    @Test
    void noCaptureOnAStartSquare() {
        int greenStart = board.getStartIndex(PlayerColor.GREEN);
        green0.moveTo(0);

        MoveResult result = moves.apply(placeRedBefore(greenStart, 4), 4);

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
    }

    @Test
    void enteringTheBoardDoesNotCaptureAnOpponentOnTheStartSquare() {
        green0.moveTo(progressAt(PlayerColor.GREEN, board.getStartIndex(PlayerColor.RED)));

        MoveResult result = moves.apply(red0, MoveService.ENTRY_ROLL);

        assertTrue(result.leftCastle());
        assertFalse(result.capturedAny());
    }

    @Test
    void noCaptureOnTheHomePathOrTheFinish() {
        int finish = board.getFinishProgress(PlayerColor.RED);
        red1.moveTo(finish);
        red0.moveTo(finish - 2);

        MoveResult result = moves.apply(red0, 2);

        assertTrue(result.finished());
        assertFalse(result.capturedAny());
        assertTrue(red1.isFinished(board), "own finished piece stays finished");
    }

    // ---- FR-M-04: passing over does not capture; own pieces are never captured ----

    @Test
    void passingOverAnOpponentDoesNotCaptureIt() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 2);

        MoveResult result = moves.apply(red0, 4); // jumps two squares past Green

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
        assertEquals(progressAt(PlayerColor.GREEN, square), green0.getProgress());
    }

    @Test
    void ownPieceOnTheLandingSquareIsNeverCaptured() {
        int square = squareOfType(SquareType.REGULAR);
        red1.moveTo(progressAt(PlayerColor.RED, square));

        MoveResult result = moves.apply(placeRedBefore(square, 3), 3);

        assertFalse(result.capturedAny());
        assertFalse(red1.isInCastle());
        assertSame(red1.getSquare(board), red0.getSquare(board));
    }

    @Test
    void capturesOnlyTheOpponentWhenOwnPieceIsAlsoThere() {
        int square = squareOfType(SquareType.REGULAR);
        red1.moveTo(progressAt(PlayerColor.RED, square));
        green0.moveTo(progressAt(PlayerColor.GREEN, square));

        MoveResult result = moves.apply(placeRedBefore(square, 3), 3);

        assertEquals(List.of(green0), result.captured());
        assertFalse(red1.isInCastle());
    }

    @Test
    void piecesInTheCastleAreNeverCaptured() {
        // A castle piece has no square, so it can never match the landing square.
        int square = squareOfType(SquareType.REGULAR);
        moves.apply(placeRedBefore(square, 3), 3);

        assertTrue(yellow0.isInCastle());
        assertTrue(green0.isInCastle());
    }

    // ---- query method and input checks ----

    @Test
    void capturablePiecesDoesNotChangeTheGame() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square));

        assertEquals(List.of(green0), captures.capturablePieces(red0));
        assertFalse(green0.isInCastle(), "only a query");
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> captures.capturablePieces(null));
        assertThrows(IllegalArgumentException.class, () -> captures.capturablePieces(red0),
                "a piece in the castle stands on no square");
        assertThrows(IllegalArgumentException.class, () -> new CaptureRules(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CaptureRules(board, null));
    }

    /** Puts red0 {@code steps} squares before a route square and returns it. */
    private Piece placeRedBefore(int routeIndex, int steps) {
        int progress = progressAt(PlayerColor.RED, routeIndex) - steps;
        if (progress < 0) {
            fail("square " + routeIndex + " is too close to Red's start");
        }
        red0.moveTo(progress);
        return red0;
    }
}
