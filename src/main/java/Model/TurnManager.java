package Model;

/**
 * Decides whose turn it is (players take turns in setup order).
 * <ul>
 *   <li>A {@value #BONUS_ROLL} gives the same player another roll, even if no piece could
 *       move with it.</li>
 *   <li>The {@value #MAX_SIXES_IN_A_ROW}rd {@value #BONUS_ROLL} in a row ends the turn at
 *       once, without a move.</li>
 *   <li>Any other roll ends the turn after the move, or at once if no piece can move.</li>
 *   <li>A player who has finished all four pieces is skipped from then on
 *       ({@link #markFinished}, SRS FR-M-11).</li>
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
    private final boolean[] finished;
    private int finishedCount;
    private int currentPlayer;
    private int sixesInARow;

    /** @param playerCount number of players in the game, 1 or more */
    TurnManager(int playerCount) {
        if (playerCount < 1) {
            throw new IllegalArgumentException("playerCount must be 1 or more: " + playerCount);
        }
        this.playerCount = playerCount;
        this.finished = new boolean[playerCount];
    }

    /**
     * Takes a player who has finished all pieces out of the turn order (SRS FR-M-11).
     * If it is that player's turn, the turn passes at once, even after a six.
     *
     * @param playerIndex index of the player, in setup order
     * @throws IllegalArgumentException if the index is not a player
     * @throws IllegalStateException    if the player was already marked, or is the last
     *                                  player still playing (the game is over then)
     */
    void markFinished(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= playerCount) {
            throw new IllegalArgumentException("no player " + playerIndex);
        }
        if (finished[playerIndex]) {
            throw new IllegalStateException("player " + playerIndex + " already finished");
        }
        if (getPlayersStillPlaying() == 1) {
            throw new IllegalStateException("the last player still playing cannot finish");
        }
        finished[playerIndex] = true;
        finishedCount++;
        if (playerIndex == currentPlayer) {
            passTurn();
        }
    }

    /** @return true if the player has finished and is skipped */
    public boolean isFinished(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= playerCount) {
            throw new IllegalArgumentException("no player " + playerIndex);
        }
        return finished[playerIndex];
    }

    /** @return number of players who still take turns */
    public int getPlayersStillPlaying() {
        return playerCount - finishedCount;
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

    /** Gives the turn to the next player who has not finished. */
    private void passTurn() {
        do {
            currentPlayer = (currentPlayer + 1) % playerCount;
        } while (finished[currentPlayer]); // ends: markFinished keeps one player playing
        sixesInARow = 0;
    }
}
