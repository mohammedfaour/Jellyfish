package Model;

/**
 * Concrete strategy for the Medium and Hard levels (SRS FR-G-11): a piece on the shared
 * route moves regular &times; (N &minus; 1) steps, where N is the Boost (1-3) or
 * UltraBoost (1-6) die. N = 1 gives 0 steps, so that piece cannot move with this roll.
 * <p>
 * <b>Home path (Ludo Project V2, notes).</b> A piece that is already on its home path moves
 * by the regular die only, without the multiplier. A player with pieces on the route and on
 * the home path therefore gets two different step counts from the same roll and chooses
 * which piece to move. See {@link MovementStrategy}.
 */
public final class MultiplierMovement implements MovementStrategy {

    /**
     * @return regular &times; (N &minus; 1) for a piece on the route, or the regular value
     *         for a piece on its home path
     * @throws IllegalArgumentException if the roll has no multiplier value
     */
    @Override
    public int steps(Piece piece, Board board, DiceRoll roll) {
        MovementArguments.check(piece, board, roll);
        if (!roll.hasMultiplier()) {
            throw new IllegalArgumentException("multiplier movement needs the Boost or "
                    + "UltraBoost die: " + roll);
        }
        if (isOnHomePath(piece, board)) {
            return roll.regular();
        }
        return roll.regular() * (roll.multiplier() - 1);
    }

    /** @return true if the piece has passed its Arrow square and is on its home path */
    static boolean isOnHomePath(Piece piece, Board board) {
        return piece.getProgress() > board.getStepsToArrow(piece.getColor());
    }

    @Override
    public boolean usesMultiplierDie() {
        return true;
    }

    @Override
    public String getName() {
        return "Multiplier";
    }

    @Override
    public String toString() {
        return getName() + " movement";
    }
}
