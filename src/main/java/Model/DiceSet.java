package Model;

import java.util.Optional;

/**
 * The dice of one game: the step die, which every level rolls, and the multiplier die of
 * the Medium and Hard levels (SRS FR-G-06). Created by a {@link DiceFactory}.
 * <p>
 * The multiplier die is optional because the Easy level has none; callers ask
 * {@link #getMultiplierDie()} instead of checking for {@code null}.
 */
public final class DiceSet {

    private final Dice stepDie;
    private final Dice multiplierDie;

    /**
     * @param stepDie       the die that gives the number of steps; must not be null
     * @param multiplierDie the Boost or UltraBoost die, or {@code null} for a level
     *                      without one (tests may pass a scripted die)
     * @throws IllegalArgumentException if stepDie is null
     */
    public DiceSet(Dice stepDie, Dice multiplierDie) {
        if (stepDie == null) {
            throw new IllegalArgumentException("stepDie must not be null");
        }
        this.stepDie = stepDie;
        this.multiplierDie = multiplierDie;
    }

    /** @return the regular die, rolled on every turn of every level (FR-G-07) */
    public Dice getStepDie() {
        return stepDie;
    }

    /** @return the Boost or UltraBoost die, or empty on the Easy level */
    public Optional<Dice> getMultiplierDie() {
        return Optional.ofNullable(multiplierDie);
    }

    /** @return true on the levels that roll a multiplier die (Medium, Hard) */
    public boolean hasMultiplierDie() {
        return multiplierDie != null;
    }

    @Override
    public String toString() {
        return hasMultiplierDie()
                ? stepDie.getName() + " + " + multiplierDie.getName()
                : stepDie.getName();
    }
}
