package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * The movement rules: which pieces may move with a roll, and what a move does.
 * <ul>
 *   <li>A piece leaves its castle only when the regular die shows {@value #ENTRY_ROLL}, onto
 *       its Start square; a multiplier die is ignored for this (FR-G-12).</li>
 *   <li>A piece on the board moves forward by the step count of the game's
 *       {@link MovementStrategy} (FR-G-10, FR-G-11). A step count of 0 is no move.</li>
 *   <li>It must land exactly on the finish square: a roll that would pass it means this
 *       piece cannot move (FR-M-09, FR-M-10). A finished piece never moves again (FR-M-11).</li>
 *   <li>It may neither land on nor pass an opponent's Double Block (FR-M-07,
 *       {@link DoubleBlockRules}). <b>Ludo Project V2:</b> if no piece of the player can make
 *       a full move with the roll, a blocked piece may still move and stops on the square
 *       just before the block, even if it does not use all its steps.</li>
 *   <li>After the move, captures follow {@link CaptureRules} (FR-M-03..05).</li>
 * </ul>
 * <b>Strategy pattern.</b> This class is the <i>context</i>: it asks its
 * {@link MovementStrategy} how many steps a piece moves and applies all the other rules in
 * the same way for every level. The strategy can be replaced at run time with
 * {@link #setMovementStrategy}.
 * <p>
 * The {@code int} methods take a regular-die roll and are kept for the Easy level and for
 * existing callers; the {@link DiceRoll} methods also accept the multiplier die.
 * <p>
 * Created by {@link Game}; {@link #apply} is package-private so that every move goes
 * through the game.
 */
public class MoveService {

    /** The roll of the regular die a piece needs to leave its castle. */
    public static final int ENTRY_ROLL = 6;

    private final Board board;
    private final List<Player> players;
    private final CaptureRules captureRules;
    private final DoubleBlockRules blockRules;
    private MovementStrategy movementStrategy;

    /**
     * Creates the rules with {@link RegularMovement} (the Easy level).
     *
     * @param board   the board of the game
     * @param players all players in the game, used to find pieces that can be captured
     */
    MoveService(Board board, List<Player> players) {
        this(board, players, new RegularMovement());
    }

    /**
     * @param board            the board of the game
     * @param players          all players in the game
     * @param movementStrategy how a roll is turned into a step count
     */
    MoveService(Board board, List<Player> players, MovementStrategy movementStrategy) {
        if (board == null || players == null) {
            throw new IllegalArgumentException("board and players must not be null");
        }
        this.board = board;
        this.players = List.copyOf(players);
        this.captureRules = new CaptureRules(board, players);
        this.blockRules = new DoubleBlockRules(board, players);
        setMovementStrategy(movementStrategy);
    }

    /** @return the capture rules applied after every move (FR-M-03..05) */
    public CaptureRules getCaptureRules() {
        return captureRules;
    }

    /** @return the Double Block rules checked on every path (FR-M-06..08) */
    public DoubleBlockRules getDoubleBlockRules() {
        return blockRules;
    }

    /** @return the strategy that turns a roll into a step count */
    public MovementStrategy getMovementStrategy() {
        return movementStrategy;
    }

    /**
     * Replaces the movement strategy, e.g. for a special roll of a Surprise square
     * (FR-S-08, Iteration 3).
     *
     * @param movementStrategy the new strategy
     * @throws IllegalArgumentException if it is null
     */
    void setMovementStrategy(MovementStrategy movementStrategy) {
        if (movementStrategy == null) {
            throw new IllegalArgumentException("movementStrategy must not be null");
        }
        this.movementStrategy = movementStrategy;
    }

    /**
     * @param piece a piece on the board
     * @param roll  the rolled values
     * @return how many steps the strategy gives this piece for the roll, before any rule is
     *         checked (the side panel can show it, FR-G-11)
     */
    public int stepsFor(Piece piece, DiceRoll roll) {
        return movementStrategy.steps(piece, board, roll);
    }

    /**
     * @param piece the piece to move
     * @param roll  the regular die, 1 or more
     * @return true if the rules allow this piece to move with this roll
     */
    public boolean canMove(Piece piece, int roll) {
        return canMove(piece, DiceRoll.regularOnly(roll));
    }

    /**
     * @param piece the piece to move
     * @param roll  the rolled values
     * @return true if the rules allow this piece to move with this roll
     */
    public boolean canMove(Piece piece, DiceRoll roll) {
        return target(piece, roll).isPresent();
    }

    /**
     * @param player the player whose turn it is
     * @param roll   the regular die, 1 or more
     * @return the player's pieces that can move with this roll, in piece order; empty if none
     */
    public List<Piece> legalMoves(Player player, int roll) {
        return legalMoves(player, DiceRoll.regularOnly(roll));
    }

    /**
     * @param player the player whose turn it is
     * @param roll   the rolled values
     * @return the player's pieces that can move with this roll, in piece order; empty if none
     */
    public List<Piece> legalMoves(Player player, DiceRoll roll) {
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
     * @param piece a piece of the player whose turn it is
     * @param roll  the rolled values
     * @return the progress the piece would reach with this roll, or empty if it cannot move;
     *         lets the board view show where a piece would go
     */
    public OptionalInt targetProgress(Piece piece, DiceRoll roll) {
        return target(piece, roll);
    }

    /**
     * Moves a piece by a regular-die roll. See {@link #apply(Piece, DiceRoll)}.
     */
    MoveResult apply(Piece piece, int roll) {
        return apply(piece, DiceRoll.regularOnly(roll));
    }

    /**
     * Moves a piece, then captures a lone opponent piece on the square it lands on.
     *
     * @param piece the piece to move
     * @param roll  the rolled values
     * @return what happened
     * @throws IllegalArgumentException if the rules do not allow this move
     */
    MoveResult apply(Piece piece, DiceRoll roll) {
        OptionalInt target = target(piece, roll);
        if (target.isEmpty()) {
            throw new IllegalArgumentException(piece + " cannot move " + roll);
        }
        boolean stoppedByBlock = !piece.isInCastle() && fullMoveTarget(piece, roll).isEmpty();
        int from = piece.getProgress();
        int to = target.getAsInt();
        piece.moveTo(to);

        List<Piece> captured = captureRules.captureAt(piece);
        return new MoveResult(piece, from, to, captured, piece.isFinished(board), stoppedByBlock);
    }

    /**
     * Where the piece goes with this roll: its full move if that is legal, otherwise the
     * square before a Double Block when no piece of its player can make a full move
     * (Ludo Project V2), otherwise nowhere.
     */
    private OptionalInt target(Piece piece, DiceRoll roll) {
        checkPieceAndRoll(piece, roll);
        OptionalInt full = fullMoveTarget(piece, roll);
        if (full.isPresent() || piece.isInCastle()) {
            return full;
        }
        for (Piece own : ownerOf(piece).getPieces()) {
            if (fullMoveTarget(own, roll).isPresent()) {
                return OptionalInt.empty(); // the player has a full move, so no partial move
            }
        }
        return stopBeforeBlockTarget(piece, roll);
    }

    /** @return the target of a complete move by the step count, if every rule allows it */
    private OptionalInt fullMoveTarget(Piece piece, DiceRoll roll) {
        if (piece.isInCastle()) {
            Square start = board.getSquareAtProgress(piece.getColor(), 0);
            boolean canEnter = roll.isSix() && !blockRules.blocks(start, piece.getColor());
            return canEnter ? OptionalInt.of(0) : OptionalInt.empty();
        }
        OptionalInt to = reachableTarget(piece, roll);
        if (to.isEmpty() || blockRules.firstBlockOnPath(piece.getColor(), piece.getProgress(),
                to.getAsInt()).isPresent()) {
            return OptionalInt.empty();
        }
        return to;
    }

    /** @return the square before the first block, if the full move is blocked and it moves */
    private OptionalInt stopBeforeBlockTarget(Piece piece, DiceRoll roll) {
        OptionalInt to = reachableTarget(piece, roll);
        if (to.isEmpty()) {
            return OptionalInt.empty();
        }
        OptionalInt block = blockRules.firstBlockOnPath(piece.getColor(), piece.getProgress(),
                to.getAsInt());
        if (block.isEmpty() || block.getAsInt() - 1 <= piece.getProgress()) {
            return OptionalInt.empty(); // not blocked, or the block is right in front of it
        }
        return OptionalInt.of(block.getAsInt() - 1);
    }

    /**
     * @return progress + step count for a piece on the board, if it moves at all and does
     *         not pass the finish (FR-M-09); Double Blocks are not checked here
     */
    private OptionalInt reachableTarget(Piece piece, DiceRoll roll) {
        if (piece.isFinished(board)) {
            return OptionalInt.empty();
        }
        int steps = movementStrategy.steps(piece, board, roll);
        int to = piece.getProgress() + steps;
        if (steps < 1 || to > board.getFinishProgress(piece.getColor())) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(to);
    }

    private Player ownerOf(Piece piece) {
        for (Player player : players) {
            if (player.getPieces().contains(piece)) {
                return player;
            }
        }
        throw new IllegalArgumentException(piece + " is not in this game");
    }

    private static void checkPieceAndRoll(Piece piece, DiceRoll roll) {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        if (roll == null) {
            throw new IllegalArgumentException("roll must not be null");
        }
    }
}
