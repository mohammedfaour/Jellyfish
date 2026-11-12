package Model;

/**
 * Decides whose turn it is (players take turns in setup order).
 * <ul>
 *   <li>A {@value #BONUS_ROLL} gives the same player another roll, even if no piece could
 *       move with it.</li>
 *   <li>The {@value #MAX_SIXES_IN_A_ROW}rd {@value #BONUS_ROLL} in a row ends the turn at
 *       once, without a move.</li>
 *   <li>Any other roll ends the turn after the move, or at once if no piece can move.</li>
 * </ul>
 * Created by {@link Game}, which calls {@link #afterRoll} and {@link #afterMove}.
 */
public class TurnManager {

    /** The roll that earns another roll. */
    public static final int BONUS_ROLL = 6;
    /** This many bonus rolls in a row end the turn without a move. */
    public static final int MAX_SIXES_IN_A_ROW = 3;

    /** What the game does next. */
    public enum Outcome {
        /** The current player must choose a piece to move. */
        CHOOSE_PIECE,
        /** The current player rolls again. */
        ROLL_AGAIN,
        /** The turn passed to the next player. */
        TURN_PASSED,
        /** Three sixes in a row: the turn passed to the next player without a move. */
        TURN_FORFEITED
    }

    private final int playerCount;
    private int currentPlayer;
    private int sixesInARow;

    /** @param playerCount number of players in the game, 1 or more */
    TurnManager(int playerCount) {
        if (playerCount < 1) {
            throw new IllegalArgumentException("playerCount must be 1 or more: " + playerCount);
        }
        this.playerCount = playerCount;
    }

    /** @return index of the player whose turn it is, in setup order */
    public int getCurrentPlayerIndex() {
        return currentPlayer;
    }

    /** @return how many sixes the current player has rolled in a row this turn */
    public int getSixesInARow() {
        return sixesInARow;
    }

    /**
     * Called after every roll.
     *
     * @param roll         the value rolled
     * @param hasLegalMove true if at least one of the player's pieces can move with it
     * @return what happens next
     */
    Outcome afterRoll(int roll, boolean hasLegalMove) {
        if (roll == BONUS_ROLL) {
            sixesInARow++;
            if (sixesInARow == MAX_SIXES_IN_A_ROW) {
                passTurn();
                return Outcome.TURN_FORFEITED;
            }
        }
        if (hasLegalMove) {
            return Outcome.CHOOSE_PIECE;
        }
        if (roll == BONUS_ROLL) {
            return Outcome.ROLL_AGAIN;
        }
        passTurn();
        return Outcome.TURN_PASSED;
    }

    /**
     * Called after the player moved a piece.
     *
     * @param roll the value that was used for the move
     * @return {@link Outcome#ROLL_AGAIN} after a six, otherwise {@link Outcome#TURN_PASSED}
     */
    Outcome afterMove(int roll) {
        if (roll == BONUS_ROLL) {
            return Outcome.ROLL_AGAIN;
        }
        passTurn();
        return Outcome.TURN_PASSED;
    }

    private void passTurn() {
        currentPlayer = (currentPlayer + 1) % playerCount;
        sixesInARow = 0;
    }
}
