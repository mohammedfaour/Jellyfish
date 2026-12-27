package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The animations (bonus): a moving piece walks square by square, and the dice roll. */
class AnimationTest {

    @Test
    void aShortMoveShowsEverySquareAndEndsOnTheTarget() {
        assertEquals(List.of(11, 12, 13, 14), MoveAnimation.frames(10, 14, 12));
    }

    @Test
    void leavingTheCastleShowsOnlyTheStartSquare() {
        assertEquals(List.of(0), MoveAnimation.frames(-1, 0, 12));
    }

    @Test
    void aLongMoveSkipsSquaresButAlwaysEndsOnTheTarget() {
        List<Integer> frames = MoveAnimation.frames(5, 35, 12);

        assertEquals(12, frames.size(), "never more than the limit");
        assertEquals(35, frames.get(frames.size() - 1));
        for (int i = 1; i < frames.size(); i++) {
            assertTrue(frames.get(i) > frames.get(i - 1), "the piece only walks forward");
        }
    }

    @Test
    void aMoveBackWalksBackwardsAndNoMoveShowsNothing() {
        assertEquals(List.of(19, 18, 17), MoveAnimation.frames(20, 17, 12));
        assertTrue(MoveAnimation.frames(8, 8, 12).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> MoveAnimation.frames(1, 5, 0));
    }

    @Test
    void aRollingDieAlreadyKnowsItsValue() {
        DieView die = new DieView(false);

        die.roll(5, 6);

        assertEquals(5, die.getValue(), "the value is known at once; only the picture rolls");
        assertTrue(die.isRolling());
        die.setValue(2);
        assertFalse(die.isRolling(), "setting a value stops the rolling");
    }

    @Test
    void aMovedPieceWalksAndANewGameStopsTheWalk() {
        Game game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN)));
        BoardView board = new BoardView();
        board.showGame(game);
        Model.Piece piece = game.getPlayers().get(0).getPieces().get(0);

        board.pieceMoved(game, game.getPlayers().get(0),
                new Model.MoveResult(piece, 3, 9, List.of(), false, false));
        assertTrue(board.isAnimating());

        board.showGame(game);
        assertFalse(board.isAnimating());
    }
}
