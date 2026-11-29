package Model;

import java.util.Random;

/**
 * Creates the dice for one difficulty level (Factory Method pattern, GoF, Practice 5;
 * SRS FR-G-06, DC-03).
 * <p>
 * Every level rolls the regular die; Medium adds the Boost die and Hard the UltraBoost
 * die. Which die is added is decided by a subclass, not by the code that uses the dice:
 * <ul>
 *   <li><b>Creator</b>: this class. It declares the factory method
 *       {@link #createMultiplierDie(Random)} and uses it in {@link #createDice(Random)}.</li>
 *   <li><b>Concrete creators</b>: {@link EasyDiceFactory} (no multiplier die),
 *       {@link MediumDiceFactory} ({@link BoostDie}), {@link HardDiceFactory}
 *       ({@link UltraBoostDie}).</li>
 *   <li><b>Product</b>: {@link Dice}, with the concrete products {@link RegularDie},
 *       {@link BoostDie} and {@link UltraBoostDie}.</li>
 * </ul>
 * {@link Game} asks the factory of its level for a {@link DiceSet} and never names a die
 * class, so a new level or a new die needs a new factory subclass and no change to the
 * game.
 */
public abstract class DiceFactory {

    /**
     * Returns the factory for a difficulty level. This is the only place that matches a
     * level to its dice.
     *
     * @param difficulty the level chosen in the game setup
     * @return the factory of that level
     * @throws IllegalArgumentException if difficulty is null
     */
    public static DiceFactory forDifficulty(Difficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("difficulty must not be null");
        }
        switch (difficulty) {
            case EASY:
                return new EasyDiceFactory();
            case MEDIUM:
                return new MediumDiceFactory();
            case HARD:
                return new HardDiceFactory();
            default:
                throw new IllegalStateException("no dice defined for " + difficulty);
        }
    }

    /**
     * Creates the dice of this level. The steps are the same on every level; only the
     * factory method {@link #createMultiplierDie(Random)} differs.
     *
     * @param random random source for the dice; pass a seeded {@code Random} in tests to
     *               get the same rolls every time
     * @return new dice, not shared with any other game
     * @throws IllegalArgumentException if random is null
     */
    public final DiceSet createDice(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        return new DiceSet(createStepDie(random), createMultiplierDie(random));
    }

    /**
     * Creates the die that gives the number of steps: the regular die on every level
     * (FR-G-07). Subclasses do not need to change it.
     *
     * @param random random source for the die
     * @return a new regular die
     */
    protected Dice createStepDie(Random random) {
        return new RegularDie(random);
    }

    /**
     * Factory method: creates the die rolled together with the regular die, whose value N
     * makes the piece move regular &times; (N &minus; 1) steps (FR-G-11).
     *
     * @param random random source for the die
     * @return a new multiplier die, or {@code null} if this level has none
     */
    protected abstract Dice createMultiplierDie(Random random);

    /** @return the level this factory creates dice for */
    public abstract Difficulty getDifficulty();

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
