package Model;

/**
 * How many steps a piece moves with a roll: the <b>Strategy</b> in the Strategy design
 * pattern (GoF), used for the ordinary movement rules of SRS FR-G-10 and FR-G-11.
 * <ul>
 *   <li><b>Strategy</b>: this interface.</li>
 *   <li><b>Concrete strategies</b>: {@link RegularMovement} (Easy: steps = regular die,
 *       FR-G-10) and {@link MultiplierMovement} (Medium and Hard: steps = regular &times;
 *       (N &minus; 1), FR-G-11).</li>
 *   <li><b>Context</b>: {@link MoveService}. It asks its strategy for the step count and
 *       applies the rules that are the same for every level (exact finish, Double Blocks,
 *       captures) without knowing which formula was used.</li>
 *   <li><b>Client</b>: {@link Game}. It chooses the strategy at run time from the dice its
 *       level got from the {@link DiceFactory} ({@link #forDice(DiceSet)}).</li>
 * </ul>
 * This pattern is about the <i>movement algorithm</i>. It is separate from the {@link Dice}
 * interface and the {@link DiceFactory} (Factory Method), which decide which dice a level
 * rolls and how a die produces its value; a strategy only turns rolled values into steps.
 * <p>
 * Only ordinary movement uses a strategy. Leaving the castle depends on the regular die
 * alone (FR-G-12) and question effects move a fixed number of steps (FR-Q-06).
 */
public interface MovementStrategy {

    /**
     * Works out how many steps a piece on the board moves with this roll. The result does
     * not check whether the move is legal; {@link MoveService} does that.
     *
     * @param piece a piece on the board (not in its castle)
     * @param board the board of the game
     * @param roll  the rolled values
     * @return the number of steps, 0 or more; 0 means the piece cannot move with this roll
     * @throws IllegalArgumentException if an argument is null, the piece is in its castle,
     *                                  or the roll lacks a value this strategy needs
     */
    int steps(Piece piece, Board board, DiceRoll roll);

    /** @return true if this strategy needs the Boost or UltraBoost die to be rolled */
    boolean usesMultiplierDie();

    /** @return a short name for the screen and the reports, e.g. "Regular" */
    String getName();

    /**
     * Chooses the strategy for the dice of a game. The dice were created by the
     * {@link DiceFactory} of the chosen level, so this method does not repeat the
     * level-to-dice mapping: a dice set with a multiplier die moves by
     * regular &times; (N &minus; 1), otherwise by the regular die.
     *
     * @param dice the dice of the game
     * @return a new strategy for these dice
     * @throws IllegalArgumentException if dice is null
     */
    static MovementStrategy forDice(DiceSet dice) {
        if (dice == null) {
            throw new IllegalArgumentException("dice must not be null");
        }
        return dice.hasMultiplierDie() ? new MultiplierMovement() : new RegularMovement();
    }
}
