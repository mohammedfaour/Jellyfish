package Model;

/**
 * One of a player's four pieces.
 * <p>
 * A piece's place is stored as its <i>progress</i>: the number of steps it has made since
 * it left the castle (see {@link Board}). {@link #IN_CASTLE} means it has not left yet.
 * The board turns progress into a square with {@link Board#getSquareAtProgress}, so a
 * piece does not need to know about route indexes, Arrow squares or home paths.
 * <p>
 * Pieces are created by {@link Player}. Only classes in the {@code Model} package can move
 * a piece, so every move goes through the game rules in {@link MoveService}.
 */
public class Piece {

    /** Progress value of a piece that is still in its castle. */
    public static final int IN_CASTLE = -1;

    private final PlayerColor color;
    private final int number;
    private int progress = IN_CASTLE;

    /**
     * Package-private: pieces are created by {@link Player}.
     *
     * @param color  colour of the player that owns the piece
     * @param number position of the piece in its player's list, starting at 0
     */
    Piece(PlayerColor color, int number) {
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        if (number < 0) {
            throw new IllegalArgumentException("number must not be negative: " + number);
        }
        this.color = color;
        this.number = number;
    }

    /** @return the colour of the player that owns this piece */
    public PlayerColor getColor() {
        return color;
    }

    /** @return the position of this piece in its player's list, starting at 0 */
    public int getNumber() {
        return number;
    }

    /** @return steps made since leaving the castle, or {@link #IN_CASTLE} */
    public int getProgress() {
        return progress;
    }

    /** @return true if the piece has not left its castle yet */
    public boolean isInCastle() {
        return progress == IN_CASTLE;
    }

    /**
     * @param board the board of the game
     * @return true if the piece stands on its colour's finish square
     */
    public boolean isFinished(Board board) {
        checkBoard(board);
        return progress == board.getFinishProgress(color);
    }

    /**
     * @param board the board of the game
     * @return the square the piece stands on, or {@code null} while it is in the castle
     */
    public Square getSquare(Board board) {
        checkBoard(board);
        return isInCastle() ? null : board.getSquareAtProgress(color, progress);
    }

    /**
     * Puts the piece at a new progress value. The game rules (whether the move is allowed,
     * whether it passes the finish) are checked by {@link MoveService} before this is called.
     *
     * @param newProgress 0 or more; use {@link #returnToCastle()} to send a piece back
     * @throws IllegalArgumentException if newProgress is negative
     */
    void moveTo(int newProgress) {
        if (newProgress < 0) {
            throw new IllegalArgumentException("progress must not be negative: " + newProgress);
        }
        this.progress = newProgress;
    }

    /** Sends the piece back to its castle, e.g. after it was captured. */
    void returnToCastle() {
        this.progress = IN_CASTLE;
    }

    private static void checkBoard(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("board must not be null");
        }
    }

    @Override
    public String toString() {
        return color.getDisplayName() + " piece " + (number + 1)
                + (isInCastle() ? " (castle)" : " (progress " + progress + ")");
    }
}
