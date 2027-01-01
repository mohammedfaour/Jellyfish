package Model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A capture that happened in a finished game (bonus, FR-TT-04 proposed). */
class CaptureTest {

    @Test
    void theCapturedPieceIsFoundByColourAndNumberInAnyReplay() {
        Game game = GameTapeTest.newGame(Difficulty.EASY, 2, 1);
        Player second = game.getPlayers().get(1);
        Capture capture = new Capture(game.getPlayers().get(0).getColor(), second.getColor(), 2, 7);
        assertEquals(second.getPieces().get(2), capture.victimIn(game).orElseThrow());
    }

    @Test
    void aColourThatDoesNotPlayHasNoPiece() {
        Game game = GameTapeTest.newGame(Difficulty.EASY, 2, 1);
        PlayerColor absent = null;
        for (PlayerColor color : PlayerColor.values()) {
            if (game.getPlayers().stream().noneMatch(player -> player.getColor() == color)) {
                absent = color;
            }
        }
        Capture capture = new Capture(game.getPlayers().get(0).getColor(), absent, 0, 7);
        assertTrue(capture.victimIn(game).isEmpty());
    }

    @Test
    void theSquareIsTheOneWhereTheAttackerLanded() {
        Game game = GameTapeTest.newGame(Difficulty.EASY, 2, 1);
        Piece attacker = game.getPlayers().get(0).getPieces().get(0);
        Piece victim = game.getPlayers().get(1).getPieces().get(3);
        Capture capture = Capture.of(game, attacker, 9, victim);
        assertEquals(game.getBoard().getSquareAtProgress(attacker.getColor(), 9).getIndex(), capture.square());
        assertEquals(attacker.getColor(), capture.by());
        assertEquals(3, capture.victimNumber());
    }

    @Test
    void captureOfAnOwnPieceOrWithMissingValuesIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Capture(PlayerColor.RED, PlayerColor.RED, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Capture(null, PlayerColor.RED, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Capture(PlayerColor.RED, null, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Capture(PlayerColor.RED, PlayerColor.BLUE, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Capture(PlayerColor.RED, PlayerColor.BLUE, 0, -1));
    }
}
