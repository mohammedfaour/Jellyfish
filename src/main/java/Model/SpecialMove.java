package Model;

import java.util.List;
import java.util.OptionalInt;

/**
 * Moves a piece a fixed number of steps for a special effect: an answered question
 * (FR-Q-06..09) or a Surprise event (FR-S-04, FR-S-06). The rules are those of SRS
 * assumption A5 and FR-Q-07..09:
 * <ul>
 *   <li>going back never passes the owner's Start square; the piece stops there;</li>
 *   <li>going forward never passes the finish square; such a move is not made;</li>
 *   <li>the piece stops on the square before an opponent's Double Block, in either
 *       direction;</li>
 *   <li>a lone opponent piece on the landing square is captured, unless the square is
 *       protected ({@link CaptureRules}).</li>
 * </ul>
 * A special move never starts a Question or Surprise event (FR-Q-09, FR-S-09): this class
 * only moves the piece.
 */
final class SpecialMove {

    /**
     * What a special move did.
     *
     * @param fromProgress the piece's progress before the move
     * @param toProgress   its progress after the move (equal to {@code fromProgress} if it
     *                     did not move)
     * @param captured     the opponent piece captured on the landing square, may be empty
     * @param limit        why the piece moved less than asked, if it did
     */
    record Outcome(int fromProgress, int toProgress, List<Piece> captured,
                   QuestionEffectResult.Limit limit) {
    }

    private final Board board;
    private final DoubleBlockRules blockRules;
    private final CaptureRules captureRules;

    SpecialMove(Board board, DoubleBlockRules blockRules, CaptureRules captureRules) {
        if (board == null || blockRules == null || captureRules == null) {
            throw new IllegalArgumentException("board and rules must not be null");
        }
        this.board = board;
        this.blockRules = blockRules;
        this.captureRules = captureRules;
    }

    /**
     * Moves the piece {@code steps} squares: forward if positive, back if negative.
     *
     * @param piece a piece on the route or home path, not finished
     * @param steps signed number of steps
     * @return what happened
     * @throws IllegalArgumentException if the piece is null, in its castle or finished
     */
    Outcome moveBy(Piece piece, int steps) {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        if (piece.isInCastle() || piece.isFinished(board)) {
            throw new IllegalArgumentException(piece + " is not on the route or home path");
        }
        int from = piece.getProgress();
        int to = from + steps;
        QuestionEffectResult.Limit limit = QuestionEffectResult.Limit.NONE;

        if (to > board.getFinishProgress(piece.getColor())) {
            to = from;                                           // no overshoot
            limit = QuestionEffectResult.Limit.OVERSHOOT_NO_MOVE;
        } else if (to < 0) {
            to = 0;                                              // owner's Start square
            limit = QuestionEffectResult.Limit.STOPPED_AT_START;
        }

        OptionalInt block = blockRules.firstBlockOnPath(piece.getColor(), from, to);
        if (block.isPresent()) {                                 // stop before the block
            to = block.getAsInt() + (to > from ? -1 : 1);
            limit = QuestionEffectResult.Limit.STOPPED_BEFORE_BLOCK;
        }

        List<Piece> captured = List.of();
        if (to != from) {
            piece.moveTo(to);
            captured = captureRules.captureAt(piece);
        }
        return new Outcome(from, to, captured, limit);
    }
}
