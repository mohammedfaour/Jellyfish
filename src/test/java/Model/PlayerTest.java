package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link Player}. */
class PlayerTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));

    @Test
    void playerRemembersItsNameAndColour() {
        Player player = new Player("Dana", PlayerColor.BLUE);

        assertEquals("Dana", player.getName());
        assertEquals(PlayerColor.BLUE, player.getColor());
    }

    @Test
    void playerHasFourPiecesOfItsColourNumberedInOrder() {
        Player player = new Player("Dana", PlayerColor.BLUE);
        List<Piece> pieces = player.getPieces();

        assertEquals(Player.PIECES_PER_PLAYER, pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            assertEquals(PlayerColor.BLUE, pieces.get(i).getColor());
            assertEquals(i, pieces.get(i).getNumber());
        }
    }

    @Test
    void allPiecesStartInTheCastle() {
        Player player = new Player("Dana", PlayerColor.BLUE);

        for (Piece piece : player.getPieces()) {
            assertTrue(piece.isInCastle());
        }
    }

    @Test
    void playerWinsOnlyWhenAllFourPiecesAreFinished() {
        Player player = new Player("Dana", PlayerColor.RED);
        int finish = board.getFinishProgress(PlayerColor.RED);

        assertFalse(player.hasWon(board));
        for (int i = 0; i < Player.PIECES_PER_PLAYER - 1; i++) {
            player.getPieces().get(i).moveTo(finish);
        }
        assertFalse(player.hasWon(board), "three finished pieces are not enough");

        player.getPieces().get(Player.PIECES_PER_PLAYER - 1).moveTo(finish);
        assertTrue(player.hasWon(board));
    }

    @Test
    void pieceListCannotBeChangedFromOutside() {
        Player player = new Player("Dana", PlayerColor.RED);

        assertThrows(UnsupportedOperationException.class, () -> player.getPieces().clear());
    }

    @Test
    void invalidPlayersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Player(null, PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new Player("", PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new Player("   ", PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new Player("Dana", null));
    }
}
