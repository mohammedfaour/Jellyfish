package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A player in a game: a name, a colour and four pieces that start in the castle.
 * <p>
 * Players are created by {@link Game} from the {@link GameConfig}. The setup rules for
 * names and colours (length, no repeats) are checked there; a player only rejects
 * values that can never be valid.
 */
public class Player {

    /** Number of pieces every player has. */
    public static final int PIECES_PER_PLAYER = 4;

    private final String name;
    private final PlayerColor color;
    private final List<Piece> pieces;

    /**
     * Package-private: players are created by {@link Game}.
     *
     * @param name  name shown on the screen; must not be blank
     * @param color colour of the player's pieces
     */
    Player(String name, PlayerColor color) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.name = name;
        this.color = color;
        List<Piece> list = new ArrayList<>();
        for (int i = 0; i < PIECES_PER_PLAYER; i++) {
            list.add(new Piece(color, i));
        }
        this.pieces = Collections.unmodifiableList(list);
    }

    /** @return the player's name */
    public String getName() {
        return name;
    }

    /** @return the colour of the player's pieces */
    public PlayerColor getColor() {
        return color;
    }

    /** @return the player's four pieces, numbered 0 to 3 (read-only) */
    public List<Piece> getPieces() {
        return pieces;
    }

    /**
     * @param board the board of the game
     * @return how many of the player's pieces are on the finish square, 0 to 4 (SRS FR-M-10)
     */
    public int getFinishedPieceCount(Board board) {
        int count = 0;
        for (Piece piece : pieces) {
            if (piece.isFinished(board)) {
                count++;
            }
        }
        return count;
    }

    /**
     * @param board the board of the game
     * @return true if all of the player's pieces are on the finish square
     */
    public boolean hasWon(Board board) {
        for (Piece piece : pieces) {
            if (!piece.isFinished(board)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return name + " (" + color.getDisplayName() + ")";
    }
}
