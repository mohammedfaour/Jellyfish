package Model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * The Double Block rules (SRS FR-M-06..08, user story US-7).
 * <ul>
 *   <li><b>FR-M-06.</b> Two pieces of the same player on one square of any type form a
 *       Double Block. Three or four pieces of one player on a square also block.</li>
 *   <li><b>FR-M-07.</b> An opponent's piece may neither land on nor pass through a Double
 *       Block, in either direction (Ludo Project V2: the block closes the square
 *       "forward or backward"). The owner's own pieces may pass and join it.</li>
 *   <li><b>FR-M-08.</b> Blocks are never stored. They are worked out from where the pieces
 *       stand every time they are needed, so a block disappears as soon as one of its
 *       pieces moves away (or is sent back to its castle), and the block state can never
 *       disagree with the piece positions.</li>
 * </ul>
 * Pieces on the finish square are finished (FR-M-11) and form no block. Home path squares
 * belong to one colour, so a block there can never stop an opponent.
 * <p>
 * {@link MoveService} and {@link QuestionEffect} use {@link #firstBlockOnPath} to check
 * every square a piece would cross, not only the square it would land on.
 */
public class DoubleBlockRules {

    /** Number of pieces of one player on a square that form a Double Block. */
    public static final int BLOCK_SIZE = 2;

    private final Board board;
    private final List<Player> players;

    /**
     * @param board   the board of the game
     * @param players all players in the game
     */
    DoubleBlockRules(Board board, List<Player> players) {
        if (board == null || players == null) {
            throw new IllegalArgumentException("board and players must not be null");
        }
        this.board = board;
        this.players = List.copyOf(players);
    }

    /**
     * @param square a square of the board
     * @return true if the pieces of one player form a Double Block on it (FR-M-06)
     */
    public boolean isDoubleBlock(Square square) {
        checkSquare(square);
        for (Player player : players) {
            if (piecesOn(player, square).size() >= BLOCK_SIZE) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param square a square of the board
     * @param mover  colour of a piece that wants to land on or pass the square
     * @return true if an opponent of {@code mover} has a Double Block on the square
     *         (FR-M-07); the mover's own block never stops it
     */
    public boolean blocks(Square square, PlayerColor mover) {
        checkSquare(square);
        if (mover == null) {
            throw new IllegalArgumentException("mover must not be null");
        }
        for (Player player : players) {
            if (player.getColor() != mover && piecesOn(player, square).size() >= BLOCK_SIZE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Walks a piece's path one square at a time and finds the first square closed by an
     * opponent's Double Block (FR-M-07). The walk goes forward when {@code to > from} and
     * backward when {@code to < from}; the start square is not checked, the target is.
     *
     * @param mover colour of the moving piece
     * @param from  progress the piece starts from, 0 or more
     * @param to    progress it would reach, 0 to the finish
     * @return the progress of the first blocked square on the way, or empty if the whole
     *         path is free
     */
    public OptionalInt firstBlockOnPath(PlayerColor mover, int from, int to) {
        if (mover == null) {
            throw new IllegalArgumentException("mover must not be null");
        }
        if (from < 0) {
            throw new IllegalArgumentException("from must not be negative: " + from);
        }
        int direction = Integer.signum(to - from);
        for (int progress = from + direction; direction != 0; progress += direction) {
            if (blocks(board.getSquareAtProgress(mover, progress), mover)) {
                return OptionalInt.of(progress);
            }
            if (progress == to) {
                break;
            }
        }
        return OptionalInt.empty();
    }

    /**
     * @return every Double Block on the board, in player order and then in the order the
     *         blocks were found; pieces on the finish square are not included
     */
    public List<DoubleBlock> getBlocks() {
        List<DoubleBlock> result = new ArrayList<>();
        for (Player player : players) {
            Map<Square, List<Piece>> bySquare = new LinkedHashMap<>();
            for (Piece piece : player.getPieces()) {
                if (!piece.isInCastle() && !piece.isFinished(board)) {
                    bySquare.computeIfAbsent(piece.getSquare(board), s -> new ArrayList<>())
                            .add(piece);
                }
            }
            bySquare.forEach((square, pieces) -> {
                if (pieces.size() >= BLOCK_SIZE) {
                    result.add(new DoubleBlock(player.getColor(), square, pieces));
                }
            });
        }
        return result;
    }

    /** @return the player's pieces standing on the square, finished pieces excluded */
    private List<Piece> piecesOn(Player player, Square square) {
        List<Piece> result = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            // Route squares are shared objects, so the same place means the same object.
            if (!piece.isInCastle() && !piece.isFinished(board)
                    && piece.getSquare(board) == square) {
                result.add(piece);
            }
        }
        return result;
    }

    private static void checkSquare(Square square) {
        if (square == null) {
            throw new IllegalArgumentException("square must not be null");
        }
    }
}
