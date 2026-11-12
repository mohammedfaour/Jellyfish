package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * The capture rules (SRS FR-M-03..05, user story US-4), used by {@link MoveService} after
 * a piece has moved.
 * <ul>
 *   <li><b>FR-M-03.</b> Landing on an unprotected square that holds <i>exactly one</i>
 *       opponent piece captures that piece and returns it to its owner's castle
 *       (assumption A2). With two or more opponent pieces on the square nothing is captured:
 *       two pieces of one player are a Double Block (FR-M-06; the rules that stop pieces from
 *       landing on or passing a block, FR-M-07, come in Iteration 2).</li>
 *   <li><b>FR-M-04.</b> Only the landing square counts: a piece that is passed over is never
 *       captured, and nothing on a protected square can be captured. Start, Protection and
 *       Home squares are protected now, Surprise squares in Iteration 2 (FR-B-07); this is
 *       decided by {@link Square#isProtected()}.</li>
 *   <li><b>FR-M-05.</b> Different-coloured pieces may therefore stand together on a protected
 *       square. A player's own pieces are never captured.</li>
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
     * Tells which opponent piece a piece standing on its current square captures, without
     * changing anything. The board view can use it, for example, to warn a player.
     *
     * @param mover a piece that stands on the board (not in its castle)
     * @return a list with the one opponent piece that is captured, or an empty list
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
        if (landed.isProtected()) {
            return List.of(); // FR-M-04, FR-M-05
        }
        List<Piece> opponents = new ArrayList<>();
        for (Player player : players) {
            if (player.getColor() == mover.getColor()) {
                continue; // own pieces are never captured
            }
            for (Piece piece : player.getPieces()) {
                // Route squares are shared objects, so the same place means the same object.
                if (!piece.isInCastle() && piece.getSquare(board) == landed) {
                    opponents.add(piece);
                }
            }
        }
        return opponents.size() == 1 ? List.of(opponents.get(0)) : List.of(); // FR-M-03
    }

    /**
     * Captures the opponent piece on the square the piece has just landed on, if the rules
     * allow it, and sends it back to its castle.
     *
     * @param mover the piece that has just moved
     * @return the captured piece in a list, or an empty list
     */
    List<Piece> captureAt(Piece mover) {
        List<Piece> captured = capturablePieces(mover);
        for (Piece piece : captured) {
            piece.returnToCastle();
        }
        return captured;
    }
}
