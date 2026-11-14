package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * The movement rules: which pieces may move with a roll, and what a move does.
 * <ul>
 *   <li>A piece leaves its castle only with a {@value #ENTRY_ROLL}, onto its Start square.</li>
 *   <li>A piece on the board moves forward by the roll. It must land exactly on the finish
 *       square: a roll that would pass it means this piece cannot move.</li>
 *   <li>A finished piece never moves again.</li>
 *   <li>Landing on a square that is not protected sends every opponent piece on it back to
 *       its castle. Start, Protection and Home squares are protected, so pieces there are
 *       safe. A player's own pieces may share a square.</li>
 * </ul>
 * The turn onto the home path at the Arrow square needs no rule here:
 * {@link Board#getSquareAtProgress} already maps progress past the Arrow to the home path.
 * <p>
 * Created by {@link Game}; {@link #apply} is package-private so that every move goes
 * through the game.
 */
public class MoveService {

    /** The roll a piece needs to leave its castle. */
    public static final int ENTRY_ROLL = 6;

    private final Board board;
    private final List<Player> players;

    /**
     * @param board   the board of the game
     * @param players all players in the game, used to find pieces that can be captured
     */
    MoveService(Board board, List<Player> players) {
        if (board == null || players == null) {
            throw new IllegalArgumentException("board and players must not be null");
        }
        this.board = board;
        this.players = List.copyOf(players);
    }

    /**
     * @param piece the piece to move
     * @param roll  the value rolled, 1 or more
     * @return true if the rules allow this piece to move with this roll
     */
    public boolean canMove(Piece piece, int roll) {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        checkRoll(roll);
        if (piece.isInCastle()) {
            return roll == ENTRY_ROLL;
        }
        if (piece.isFinished(board)) {
            return false;
        }
        return piece.getProgress() + roll <= board.getFinishProgress(piece.getColor());
    }

    /**
     * @param player the player whose turn it is
     * @param roll   the value rolled, 1 or more
     * @return the player's pieces that can move with this roll, in piece order; empty if none
     */
    public List<Piece> legalMoves(Player player, int roll) {
        if (player == null) {
            throw new IllegalArgumentException("player must not be null");
        }
        List<Piece> result = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            if (canMove(piece, roll)) {
                result.add(piece);
            }
        }
        return result;
    }

    /**
     * Moves a piece and captures opponent pieces on the square it lands on.
     *
     * @param piece the piece to move
     * @param roll  the value rolled
     * @return what happened
     * @throws IllegalArgumentException if the rules do not allow this move
     */
    MoveResult apply(Piece piece, int roll) {
        if (!canMove(piece, roll)) {
            throw new IllegalArgumentException(piece + " cannot move " + roll);
        }
        int from = piece.getProgress();
        int to = piece.isInCastle() ? 0 : from + roll;
        piece.moveTo(to);

        List<Piece> captured = new ArrayList<>();
        Square landed = piece.getSquare(board);
        if (!landed.isProtected()) {
            for (Player player : players) {
                if (player.getColor() == piece.getColor()) {
                    continue;
                }
                for (Piece other : player.getPieces()) {
                    // Route squares are shared objects, so the same place means the same object.
                    if (!other.isInCastle() && other.getSquare(board) == landed) {
                        other.returnToCastle();
                        captured.add(other);
                    }
                }
            }
        }
        return new MoveResult(piece, from, to, captured, piece.isFinished(board));
    }

    private static void checkRoll(int roll) {
        if (roll < 1) {
            throw new IllegalArgumentException("roll must be 1 or more: " + roll);
        }
    }
}
