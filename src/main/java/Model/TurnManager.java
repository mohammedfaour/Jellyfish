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
 *       ({@link #markFinished}, SRS FR-M-12).</li>
 *   <li>A player hit by Surprise event 5 loses the next turn once ({@link #loseNextTurn},
 *       SRS FR-S-07).</li>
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
    private final boolean[] losesNextTurn;
    private int finishedCount;
    private int currentPlayer;
    private int sixesInARow;
    /** How many times the turn has passed (bonus, Exercise 7: the Match Report counts turns). */
    private int turnNumber;
    /** Turn opportunities each player lost to Surprise event 5 (bonus, Exercise 7). */
    private final int[] skippedTurns;

    /** @param playerCount number of players in the game, 1 or more */
    TurnManager(int playerCount) {
        if (playerCount < 1) {
            throw new IllegalArgumentException("playerCount must be 1 or more: " + playerCount);
        }
        this.playerCount = playerCount;
        this.finished = new boolean[playerCount];
        this.losesNextTurn = new boolean[playerCount];
        this.skippedTurns = new int[playerCount];
    }

    /**
     * Surprise event 5 (SRS FR-S-07): the current player loses the next turn opportunity,
     * exactly once. The turn passes now.
     * <ul>
     *   <li>If the move that triggered the event earned an extra roll (a regular 6), that
     *       extra roll is the opportunity that is lost (assumption A7).</li>
     *   <li>Otherwise the player's next regular turn is skipped once.</li>
     * </ul>
     *
     * @param playerIndex      the player whose turn it is
     * @param extraRollPending true if the triggering move was made with a regular 6
     * @throws IllegalArgumentException if the index is not the current player
     */
    void loseNextTurn(int playerIndex, boolean extraRollPending) {
        if (playerIndex != currentPlayer) {
            throw new IllegalArgumentException("player " + playerIndex
                    + " is not the current player " + currentPlayer);
        }
        if (!extraRollPending) {
            losesNextTurn[playerIndex] = true;
        } else {
            skippedTurns[playerIndex]++;   // the extra roll is the opportunity lost (A7)
        }
        passTurn();
    }

    /**
     * Bonus, Exercise 7 (Match Report): how many times the turn has passed since the game
     * began. A player's turn begins when this number changes; extra rolls after a 6 and the
     * special roll of Surprise event 6 belong to the same turn.
     *
     * @return 0 for the first turn of the game, then one more after every pass
     */
    public int getTurnNumber() {
        return turnNumber;
    }

    /**
     * Bonus, Exercise 7 (Match Report): the turn opportunities the player has lost to
     * Surprise event 5, counted when they are lost: a skipped regular turn, or the extra roll
     * of a 6 (assumption A7). A mark that is still waiting when the game ends is not counted.
     *
     * @param playerIndex the player
     * @return how many opportunities were lost, 0 or more
     */
    public int getSkippedTurns(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= playerCount) {
            throw new IllegalArgumentException("no player " + playerIndex);
        }
        return skippedTurns[playerIndex];
    }

    /** @return true if the player will lose their next turn (SRS FR-S-07) */
    public boolean losesNextTurn(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= playerCount) {
            throw new IllegalArgumentException("no player " + playerIndex);
        }
        return losesNextTurn[playerIndex];
    }

    /**
     * Takes a player who has finished all pieces out of the turn order (SRS FR-M-12).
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

    /**
     * Gives the turn to the next player who has not finished. A player who loses a turn
     * (FR-S-07) is skipped once and the mark is cleared.
     */
    private void passTurn() {
        boolean skip;
        do {
            currentPlayer = (currentPlayer + 1) % playerCount;
            skip = finished[currentPlayer] || losesNextTurn[currentPlayer];
            if (losesNextTurn[currentPlayer] && !finished[currentPlayer]) {
                skippedTurns[currentPlayer]++;
            }
            losesNextTurn[currentPlayer] = false;
        } while (skip); // ends: one player keeps playing, and each mark is used only once
        sixesInARow = 0;
        turnNumber++;
    }
}
