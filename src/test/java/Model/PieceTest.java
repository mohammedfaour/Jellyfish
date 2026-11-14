package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link Piece}. */
class PieceTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));

    @Test
    void newPieceStartsInTheCastle() {
        Piece piece = new Piece(PlayerColor.RED, 0);

        assertTrue(piece.isInCastle());
        assertEquals(Piece.IN_CASTLE, piece.getProgress());
        assertNull(piece.getSquare(board));
        assertFalse(piece.isFinished(board));
    }

    @Test
    void pieceRemembersItsColourAndNumber() {
        Piece piece = new Piece(PlayerColor.YELLOW, 3);

        assertEquals(PlayerColor.YELLOW, piece.getColor());
        assertEquals(3, piece.getNumber());
    }

    @Test
    void progressZeroIsTheStartSquareOfThePiecesColour() {
        Piece piece = new Piece(PlayerColor.GREEN, 0);
        piece.moveTo(0);

        assertFalse(piece.isInCastle());
        StartSquare start = assertInstanceOf(StartSquare.class, piece.getSquare(board));
        assertEquals(PlayerColor.GREEN, start.getColor());
        assertEquals(board.getStartIndex(PlayerColor.GREEN), start.getIndex());
    }

    @Test
    void progressIsCountedFromThePiecesOwnStartSquare() {
        Piece green = new Piece(PlayerColor.GREEN, 0);
        green.moveTo(10);

        // Green starts at route index 13, so 10 steps later it is on index 23.
        assertSame(board.getRouteSquare(23), green.getSquare(board));
    }

    @Test
    void pieceTurnsIntoItsHomePathAfterItsArrow() {
        Piece blue = new Piece(PlayerColor.BLUE, 0);

        blue.moveTo(board.getStepsToArrow(PlayerColor.BLUE));
        assertInstanceOf(ArrowSquare.class, blue.getSquare(board));

        blue.moveTo(board.getStepsToArrow(PlayerColor.BLUE) + 1);
        HomeSquare firstHome = assertInstanceOf(HomeSquare.class, blue.getSquare(board));
        assertEquals(PlayerColor.BLUE, firstHome.getColor());
        assertEquals(1, firstHome.getIndex());
    }

    @Test
    void pieceIsFinishedOnlyOnTheFinishSquare() {
        Piece piece = new Piece(PlayerColor.RED, 0);
        int finish = board.getFinishProgress(PlayerColor.RED);

        piece.moveTo(finish - 1);
        assertFalse(piece.isFinished(board));

        piece.moveTo(finish);
        assertTrue(piece.isFinished(board));
        HomeSquare square = assertInstanceOf(HomeSquare.class, piece.getSquare(board));
        assertTrue(square.isFinish());
    }

    @Test
    void returnToCastleSendsThePieceBack() {
        Piece piece = new Piece(PlayerColor.RED, 0);
        piece.moveTo(20);

        piece.returnToCastle();

        assertTrue(piece.isInCastle());
        assertNull(piece.getSquare(board));
    }

    @Test
    void invalidPiecesAndMovesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Piece(null, 0));
        assertThrows(IllegalArgumentException.class, () -> new Piece(PlayerColor.RED, -1));

        Piece piece = new Piece(PlayerColor.RED, 0);
        assertThrows(IllegalArgumentException.class, () -> piece.moveTo(-1));
        assertThrows(IllegalArgumentException.class, () -> piece.getSquare(null));
        assertThrows(IllegalArgumentException.class, () -> piece.isFinished(null));
    }
}
