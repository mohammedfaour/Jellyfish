package Model;

import java.util.List;
import java.util.OptionalInt;

/**
 * Moves the piece that answered a question (SRS FR-Q-06..09, user story US-8).
 * <ul>
 *   <li><b>FR-Q-06.</b> A correct answer moves the piece forward and a wrong answer moves it
 *       back by 1, 2 or 3 steps for an Easy, Medium or Hard question
 *       ({@link #stepsFor(QuestionLevel)}).</li>
 *   <li><b>FR-Q-07.</b> Going back never passes the owner's Start square: the piece stops
 *       there instead of returning to its castle.</li>
 *   <li><b>FR-Q-08.</b> The move follows the board rules: it stops on the square before an
 *       opponent's Double Block, forward or back (assumption A5); a forward move that would
 *       pass the finish square does not happen; protected squares stay protected.</li>
 *   <li><b>FR-Q-09.</b> The piece may capture a lone opponent piece where it lands
 *       ({@link CaptureRules}). This is a secondary move: it never triggers another Question
 *       or Surprise event, even if it lands on such a square. This class only moves the
 *       piece and has no way to start an event, so a chain of events cannot happen.</li>
 * </ul>
 * The question itself (choosing it, showing it, checking the answer) belongs to the
 * question system (FR-Q-01..05); this class only receives the level and whether the answer
 * was correct. {@link Game#applyQuestionEffect} is the entry point for the game.
 */
public class QuestionEffect {

    private final Board board;
    private final DoubleBlockRules blockRules;
    private final CaptureRules captureRules;

    /**
     * @param board        the board of the game
     * @param blockRules   the Double Block rules of the game
     * @param captureRules the capture rules of the game
     */
    QuestionEffect(Board board, DoubleBlockRules blockRules, CaptureRules captureRules) {
        if (board == null || blockRules == null || captureRules == null) {
            throw new IllegalArgumentException("board and rules must not be null");
        }
        this.board = board;
        this.blockRules = blockRules;
        this.captureRules = captureRules;
    }

    /**
     * @param level the level of the question
     * @return how many steps an answer to a question of this level moves the piece:
     *         Easy 1, Medium 2, Hard 3 (FR-Q-06)
     */
    public static int stepsFor(QuestionLevel level) {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        switch (level) {
            case EASY:
                return 1;
            case MEDIUM:
                return 2;
            case HARD:
                return 3;
            default:
                throw new IllegalStateException("no steps defined for " + level);
        }
    }

    /**
     * Moves the piece forward (correct answer) or back (wrong answer), then captures a lone
     * opponent piece on the landing square.
     *
     * @param piece   the piece standing on the Question square
     * @param level   the level of the question
     * @param correct true if the player answered correctly
     * @return what happened
     * @throws IllegalArgumentException if piece or level is null, or the piece is in its
     *                                  castle or already finished
     */
    QuestionEffectResult apply(Piece piece, QuestionLevel level, boolean correct) {
        if (piece == null || level == null) {
            throw new IllegalArgumentException("piece and level must not be null");
        }
        if (piece.isInCastle() || piece.isFinished(board)) {
            throw new IllegalArgumentException(piece + " is not on the route or home path");
        }
        int steps = stepsFor(level);
        int from = piece.getProgress();
        int to;
        QuestionEffectResult.Limit limit = QuestionEffectResult.Limit.NONE;

        if (correct) {
            to = from + steps;
            if (to > board.getFinishProgress(piece.getColor())) {
                to = from;                                       // FR-Q-08: no overshoot
                limit = QuestionEffectResult.Limit.OVERSHOOT_NO_MOVE;
            }
        } else {
            to = from - steps;
            if (to < 0) {
                to = 0;                                          // FR-Q-07: own Start square
                limit = QuestionEffectResult.Limit.STOPPED_AT_START;
            }
        }

        OptionalInt block = blockRules.firstBlockOnPath(piece.getColor(), from, to);
        if (block.isPresent()) {                                 // FR-Q-08: stop before it
            to = block.getAsInt() + (correct ? -1 : 1);
            limit = QuestionEffectResult.Limit.STOPPED_BEFORE_BLOCK;
        }

        List<Piece> captured = List.of();
        if (to != from) {
            piece.moveTo(to);
            captured = captureRules.captureAt(piece);            // FR-Q-09
        }
        return new QuestionEffectResult(piece, level, correct, from, to, captured,
                piece.isFinished(board), limit);
    }
}
