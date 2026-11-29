package Model;

/**
 * The values of one roll: the regular die and, on the Medium and Hard levels, the
 * multiplier die (Boost or UltraBoost) rolled with it (SRS FR-G-06).
 * <p>
 * A {@code DiceRoll} only holds the values. How many steps a piece moves with them is
 * decided by the game's {@link MovementStrategy} (FR-G-10, FR-G-11).
 *
 * @param regular    the regular die, 1 or more
 * @param multiplier the multiplier die N, 1 or more, or {@link #NO_MULTIPLIER} on a level
 *                   without one (Easy)
 */
public record DiceRoll(int regular, int multiplier) {

    /** Value of {@link #multiplier()} when no multiplier die was rolled. */
    public static final int NO_MULTIPLIER = 0;

    /**
     * @throws IllegalArgumentException if regular is below 1 or multiplier is negative
     */
    public DiceRoll {
        if (regular < 1) {
            throw new IllegalArgumentException("regular die must be 1 or more: " + regular);
        }
        if (multiplier < 0) {
            throw new IllegalArgumentException("multiplier die must not be negative: " + multiplier);
        }
    }

    /**
     * @param regular the regular die, 1 or more
     * @return a roll of the regular die only (the Easy level)
     */
    public static DiceRoll regularOnly(int regular) {
        return new DiceRoll(regular, NO_MULTIPLIER);
    }

    /** @return true if a Boost or UltraBoost die was rolled with the regular die */
    public boolean hasMultiplier() {
        return multiplier != NO_MULTIPLIER;
    }

    /**
     * @return true if the regular die shows 6. Only the regular die decides leaving the
     *         castle and the extra roll (FR-G-12, FR-G-14).
     */
    public boolean isSix() {
        return regular == MoveService.ENTRY_ROLL;
    }

    @Override
    public String toString() {
        return hasMultiplier() ? regular + " x N=" + multiplier : String.valueOf(regular);
    }
}
