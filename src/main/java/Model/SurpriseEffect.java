package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * Carries out the Surprise events that move a piece (SRS FR-S-03..06). The events that
 * change the turn order (FR-S-07, FR-S-08) are handled by {@link Game} and
 * {@link TurnManager}; for them this class only builds the report ({@link #noMove}).
 * <ul>
 *   <li><b>Event 1, FR-S-03.</b> The piece goes straight to its finish square, without the
 *       exact roll that ordinary movement needs (the exception named in FR-M-09).</li>
 *   <li><b>Event 2, FR-S-04 as changed by Ludo V2.</b> The player chooses an opponent's
 *       piece that is on the route or its home path ({@link #eligibleTargets}); a regular
 *       die is rolled and that piece moves <b>back</b> half the roll, rounded up
 *       ({@link #opponentSteps}). The SRS says forward and rounded down; the client's V2 text
 *       says back and rounded up. V2 is used, pending the Product Owner's confirmation
 *       (change request).</li>
 *   <li><b>Event 3, FR-S-05.</b> The piece goes back to its castle.</li>
 *   <li><b>Event 4, FR-S-06.</b> The piece moves back three steps.</li>
 * </ul>
 * Backward moves follow the special-move rules ({@link SpecialMove}, assumption A5): they
 * stop at the owner's Start square and before an opponent's Double Block, and may capture a
 * lone opponent piece where they land. They never start another Question or Surprise event
 * (FR-S-09).
 */
public class SurpriseEffect {

    /** Number of steps event 4 moves the piece back (FR-S-06). */
    public static final int BACK_THREE_STEPS = 3;

    private final Board board;
    private final List<Player> players;
    private final SpecialMove specialMove;

    /**
     * @param board        the board of the game
     * @param players      all players in the game
     * @param blockRules   the Double Block rules of the game
     * @param captureRules the capture rules of the game
     */
    SurpriseEffect(Board board, List<Player> players, DoubleBlockRules blockRules,
                   CaptureRules captureRules) {
        if (board == null || players == null) {
            throw new IllegalArgumentException("board and players must not be null");
        }
        this.board = board;
        this.players = List.copyOf(players);
        this.specialMove = new SpecialMove(board, blockRules, captureRules);
    }

    /**
     * @param roll the regular die, 1-6
     * @return how far event 2 moves the opponent's piece back: half the roll, rounded up
     *         (1-2 give 1, 3-4 give 2, 5-6 give 3)
     * @throws IllegalArgumentException if roll is not 1-6
     */
    public static int opponentSteps(int roll) {
        if (roll < RegularDie.MIN_VALUE || roll > RegularDie.MAX_VALUE) {
            throw new IllegalArgumentException("roll must be 1-6: " + roll);
        }
        return (roll + 1) / 2;
    }

    /**
     * Event 1 (FR-S-03): moves the piece straight to its finish square.
     *
     * @param player the player whose piece landed on the Surprise square
     * @param piece  that piece
     * @return what happened
     */
    SurpriseResult goToFinish(Player player, Piece piece) {
        checkOwnPieceOnBoard(player, piece);
        int from = piece.getProgress();
        int finish = board.getFinishProgress(piece.getColor());
        piece.moveTo(finish);
        return new SurpriseResult(SurpriseEvent.GO_TO_FINISH, player, piece, piece, from,
                finish, 0, List.of(), true, QuestionEffectResult.Limit.NONE);
    }

    /**
     * Event 3 (FR-S-05): sends the piece back to its castle.
     *
     * @param player the player whose piece landed on the Surprise square
     * @param piece  that piece
     * @return what happened
     */
    SurpriseResult backToCastle(Player player, Piece piece) {
        checkOwnPieceOnBoard(player, piece);
        int from = piece.getProgress();
        piece.returnToCastle();
        return new SurpriseResult(SurpriseEvent.BACK_TO_CASTLE, player, piece, piece, from,
                Piece.IN_CASTLE, 0, List.of(), false, QuestionEffectResult.Limit.NONE);
    }

    /**
     * Event 4 (FR-S-06): moves the piece back {@value #BACK_THREE_STEPS} steps with the
     * special-move rules.
     *
     * @param player the player whose piece landed on the Surprise square
     * @param piece  that piece
     * @return what happened
     */
    SurpriseResult backThree(Player player, Piece piece) {
        checkOwnPieceOnBoard(player, piece);
        SpecialMove.Outcome moved = specialMove.moveBy(piece, -BACK_THREE_STEPS);
        return new SurpriseResult(SurpriseEvent.BACK_THREE, player, piece, piece,
                moved.fromProgress(), moved.toProgress(), 0, moved.captured(), false,
                moved.limit());
    }

    /**
     * The pieces event 2 may move: every piece of the other players that is on the route or
     * its home path. Pieces in a castle or already finished cannot be chosen, and neither
     * can the player's own pieces.
     *
     * @param player the player who chooses
     * @return the eligible pieces, in player and piece order; empty if there are none
     */
    public List<Piece> eligibleTargets(Player player) {
        checkPlayer(player);
        List<Piece> result = new ArrayList<>();
        for (Player opponent : players) {
            if (opponent == player) {
                continue;
            }
            for (Piece piece : opponent.getPieces()) {
                if (!piece.isInCastle() && !piece.isFinished(board)) {
                    result.add(piece);
                }
            }
        }
        return result;
    }

    /**
     * Event 2 (FR-S-04, Ludo V2): moves the chosen opponent piece back half the roll,
     * rounded up, with the special-move rules.
     *
     * @param player the player whose piece landed on the Surprise square
     * @param piece  that piece
     * @param target the chosen opponent piece, one of {@link #eligibleTargets}
     * @param roll   the regular die rolled for the event, 1-6
     * @return what happened
     * @throws IllegalArgumentException if the target is not eligible or the roll is not 1-6
     */
    SurpriseResult moveOpponentBack(Player player, Piece piece, Piece target, int roll) {
        checkOwnPieceOnBoard(player, piece);
        if (target == null || !eligibleTargets(player).contains(target)) {
            throw new IllegalArgumentException(target + " cannot be chosen for this event");
        }
        SpecialMove.Outcome moved = specialMove.moveBy(target, -opponentSteps(roll));
        return new SurpriseResult(SurpriseEvent.MOVE_OPPONENT_BACK, player, piece, target,
                moved.fromProgress(), moved.toProgress(), roll, moved.captured(), false,
                moved.limit());
    }

    /**
     * The report of an event that moves no piece: event 5 (FR-S-07), event 6 (FR-S-08), or
     * event 2 when no opponent piece is eligible (FR-S-04: "no movement effect").
     *
     * @param event  the event
     * @param player the player whose piece landed on the Surprise square
     * @param piece  that piece
     * @return a report with no moved piece
     */
    SurpriseResult noMove(SurpriseEvent event, Player player, Piece piece) {
        checkOwnPieceOnBoard(player, piece);
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        return new SurpriseResult(event, player, piece, null, 0, 0, 0, List.of(), false,
                QuestionEffectResult.Limit.NONE);
    }

    private void checkOwnPieceOnBoard(Player player, Piece piece) {
        checkPlayer(player);
        if (piece == null || !player.getPieces().contains(piece)) {
            throw new IllegalArgumentException(piece + " is not a piece of " + player);
        }
        if (piece.isInCastle() || piece.isFinished(board)) {
            throw new IllegalArgumentException(piece + " is not on the route or home path");
        }
    }

    private void checkPlayer(Player player) {
        if (player == null || !players.contains(player)) {
            throw new IllegalArgumentException(player + " is not in this game");
        }
    }
}
