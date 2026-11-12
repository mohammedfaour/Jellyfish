package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * The capture rules (SRS FR-M-03..05, user story US-4), used by {@link MoveService} after
 * a piece has moved.
 * <ul>
 *   <li><b>Lone piece (FR-M-03).</b> When a piece <i>lands</i> on a square where an opponent
 *       has exactly one piece, that piece is captured and goes back to its castle.
 *       Two pieces of the same opponent on one square form a Double Block and are not
 *       captured (the Double Block movement rules, FR-M-06..08, come in Iteration 2).</li>
 *   <li><b>Protected squares (FR-M-04).</b> Nothing is captured on a protected square:
 *       Start, Protection and Home squares (and Surprise squares from Iteration 2), as
 *       decided by {@link Square#isProtected()}.</li>
 *   <li><b>Only the landing square counts (FR-M-05).</b> Pieces the moving piece passes on
 *       its way are never captured. A player's own pieces are never captured, so they may
 *       share a square.</li>
 * </ul>
 * Only classes in the {@code Model} package can capture, so every capture goes through
 * the game.
 */
public class CaptureRules {

    private final Board board;
    private final List<Player> players;

    /**
     * @param board   the board of the game
     * @param players all players in the game
     */
    CaptureRules(Board board, List<Player> players) {
        if (board == null || players == null) {
            throw new IllegalArgumentException("board and players must not be null");
        }
        this.board = board;
        this.players = List.copyOf(players);
    }

    /**
     * Lists the opponent pieces that a piece standing on its current square would capture,
     * without changing anything. The board view can use it, for example, to warn a player.
     *
     * @param mover a piece that stands on the board (not in its castle)
     * @return the opponent pieces that would be captured, in player and piece order;
     *         empty if none
     * @throws IllegalArgumentException if the piece is null or still in its castle
     */
    public List<Piece> capturablePieces(Piece mover) {
        if (mover == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        if (mover.isInCastle()) {
            throw new IllegalArgumentException(mover + " is not on the board");
        }
        Square landed = mover.getSquare(board);
        List<Piece> result = new ArrayList<>();
        if (landed.isProtected()) {
            return result; // FR-M-04
        }
        for (Player opponent : players) {
            if (opponent.getColor() == mover.getColor()) {
                continue; // own pieces are never captured
            }
            List<Piece> there = piecesOn(opponent, landed);
            if (there.size() == 1) {
                result.add(there.get(0)); // FR-M-03: only a lone piece
            }
        }
        return result;
    }

    /**
     * Captures the opponent pieces on the square the piece has just landed on and sends
     * them back to their castles.
     *
     * @param mover the piece that has just moved
     * @return the captured pieces (empty if none)
     */
    List<Piece> captureAt(Piece mover) {
        List<Piece> captured = capturablePieces(mover);
        for (Piece piece : captured) {
            piece.returnToCastle();
        }
        return captured;
    }

    /** @return the player's pieces standing on the given square */
    private List<Piece> piecesOn(Player player, Square square) {
        List<Piece> result = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            // Route squares are shared objects, so the same place means the same object.
            if (!piece.isInCastle() && piece.getSquare(board) == square) {
                result.add(piece);
            }
        }
        return result;
    }
}
