package Model;

/**
 * Concrete strategy for the Easy level: a piece moves as many steps as the regular die
 * shows (SRS FR-G-10). See {@link MovementStrategy}.
 */
public final class RegularMovement implements MovementStrategy {

    /** @return the regular die value; a multiplier value, if any, is ignored */
    @Override
    public int steps(Piece piece, Board board, DiceRoll roll) {
        MovementArguments.check(piece, board, roll);
        return roll.regular();
    }

    @Override
    public boolean usesMultiplierDie() {
        return false;
    }

    @Override
    public String getName() {
        return "Regular";
    }

    @Override
    public String toString() {
        return getName() + " movement";
    }
}
