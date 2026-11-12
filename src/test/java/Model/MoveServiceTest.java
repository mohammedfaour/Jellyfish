package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Unit tests for {@link MoveService}: leaving the castle, moving, finishing and capturing. */
class MoveServiceTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final MoveService rules = new MoveService(board, List.of(red, green));

    private final Piece red0 = red.getPieces().get(0);
    private final Piece red1 = red.getPieces().get(1);
    private final Piece green0 = green.getPieces().get(0);
    private final Piece green1 = green.getPieces().get(1);

    /** @return the progress at which a piece of this colour stands on a route square, or -1 */
    private int progressAt(PlayerColor color, int routeIndex) {
        int progress = Math.floorMod(routeIndex - board.getStartIndex(color), board.getRouteLength());
        return progress <= board.getStepsToArrow(color) ? progress : -1;
    }

    /** @return a regular route square that Red and Green can both reach, at least 3 steps into Red's route */
    private int regularSquareForRedAndGreen() {
        for (int index : board.getRouteIndexesOfType(SquareType.REGULAR)) {
            if (progressAt(PlayerColor.RED, index) >= 3 && progressAt(PlayerColor.GREEN, index) >= 0) {
                return index;
            }
        }
        return fail("no suitable regular square");
    }

    @Test
    void pieceLeavesTheCastleOnlyWithASix() {
        for (int roll = 1; roll <= 5; roll++) {
            assertFalse(rules.canMove(red0, roll), "roll " + roll);
        }
        assertTrue(rules.canMove(red0, MoveService.ENTRY_ROLL));
    }

    @Test
    void leavingTheCastlePutsThePieceOnItsStartSquare() {
        MoveResult result = rules.apply(red0, 6);

        assertEquals(0, red0.getProgress());
        StartSquare start = assertInstanceOf(StartSquare.class, red0.getSquare(board));
        assertEquals(PlayerColor.RED, start.getColor());
        assertTrue(result.leftCastle());
        assertEquals(Piece.IN_CASTLE, result.fromProgress());
        assertEquals(0, result.toProgress());
    }

    @Test
    void pieceOnTheBoardMovesForwardByTheRoll() {
        red0.moveTo(10);

        MoveResult result = rules.apply(red0, 4);

        assertEquals(14, red0.getProgress());
        assertEquals(10, result.fromProgress());
        assertEquals(14, result.toProgress());
        assertFalse(result.leftCastle());
        assertFalse(result.finished());
    }

    @Test
    void pieceTurnsIntoItsHomePathAtItsArrow() {
        int arrow = board.getStepsToArrow(PlayerColor.RED);
        red0.moveTo(arrow - 2);

        MoveResult result = rules.apply(red0, 4);

        HomeSquare home = assertInstanceOf(HomeSquare.class, red0.getSquare(board));
        assertEquals(PlayerColor.RED, home.getColor());
        assertEquals(2, home.getIndex());
        assertFalse(result.capturedAny(), "the home path is private, nobody can be captured there");
    }

    @Test
    void finishNeedsTheExactRoll() {
        int finish = board.getFinishProgress(PlayerColor.RED);
        red0.moveTo(finish - 3);

        assertFalse(rules.canMove(red0, 4), "a roll that passes the finish is not allowed");
        assertTrue(rules.canMove(red0, 3));

        MoveResult result = rules.apply(red0, 3);
        assertTrue(result.finished());
        assertTrue(red0.isFinished(board));
    }

    @Test
    void finishedPieceCannotMove() {
        red0.moveTo(board.getFinishProgress(PlayerColor.RED));

        for (int roll = 1; roll <= 6; roll++) {
            assertFalse(rules.canMove(red0, roll), "roll " + roll);
        }
    }

    @Test
    void legalMovesListsOnlyPiecesThatCanMove() {
        assertTrue(rules.legalMoves(red, 3).isEmpty(), "no 6 and every piece in the castle");
        assertEquals(red.getPieces(), rules.legalMoves(red, 6));

        red1.moveTo(10);
        assertEquals(List.of(red1), rules.legalMoves(red, 3));
    }

    @Test
    void landingOnAnOpponentOnARegularSquareSendsItToItsCastle() {
        int square = regularSquareForRedAndGreen();
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 3);

        MoveResult result = rules.apply(red0, 3);

        assertSame(board.getRouteSquare(square), red0.getSquare(board));
        assertTrue(green0.isInCastle());
        assertEquals(List.of(green0), result.captured());
    }

    @Test
    void twoOpponentPiecesOnTheSquareAreNotCaptured() {
        // Only a lone piece is captured (FR-M-03); a pair is a Double Block (FR-M-06, It. 2).
        int square = regularSquareForRedAndGreen();
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        green1.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 3);

        MoveResult result = rules.apply(red0, 3);

        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
        assertFalse(green1.isInCastle());
    }

    @Test
    void noCaptureOnAProtectionSquare() {
        for (int square : board.getRouteIndexesOfType(SquareType.PROTECTION)) {
            int redProgress = progressAt(PlayerColor.RED, square);
            int greenProgress = progressAt(PlayerColor.GREEN, square);
            if (redProgress >= 3 && greenProgress >= 0) {
                green0.moveTo(greenProgress);
                red0.moveTo(redProgress - 3);

                MoveResult result = rules.apply(red0, 3);

                assertSame(green0.getSquare(board), red0.getSquare(board), "both share the star");
                assertFalse(result.capturedAny());
                assertFalse(green0.isInCastle());
                return;
            }
        }
        fail("no Protection square that Red and Green can both reach");
    }

    @Test
    void noCaptureOnAnotherColoursStartSquare() {
        int greenStart = board.getStartIndex(PlayerColor.GREEN);
        green0.moveTo(0);
        red0.moveTo(progressAt(PlayerColor.RED, greenStart) - 3);

        MoveResult result = rules.apply(red0, 3);

        assertSame(green0.getSquare(board), red0.getSquare(board));
        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
    }

    @Test
    void leavingTheCastleDoesNotCaptureAnOpponentOnTheStartSquare() {
        green0.moveTo(progressAt(PlayerColor.GREEN, board.getStartIndex(PlayerColor.RED)));

        MoveResult result = rules.apply(red0, 6);

        assertSame(green0.getSquare(board), red0.getSquare(board));
        assertFalse(result.capturedAny());
    }

    @Test
    void ownPiecesCanShareASquare() {
        int square = regularSquareForRedAndGreen();
        red1.moveTo(progressAt(PlayerColor.RED, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 3);

        MoveResult result = rules.apply(red0, 3);

        assertSame(red1.getSquare(board), red0.getSquare(board));
        assertFalse(result.capturedAny());
        assertFalse(red1.isInCastle());
    }

    @Test
    void illegalMovesAndRollsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> rules.apply(red0, 3));
        assertTrue(red0.isInCastle(), "a rejected move changes nothing");
        assertThrows(IllegalArgumentException.class, () -> rules.canMove(red0, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.canMove(null, 6));
        assertThrows(IllegalArgumentException.class, () -> rules.legalMoves(null, 6));
    }
}
