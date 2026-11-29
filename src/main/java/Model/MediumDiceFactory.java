package Model;

import java.util.Random;

/**
 * Dice of the Medium level: the regular die and the Boost die (SRS FR-G-06, FR-G-08).
 * Concrete creator of the Factory Method pattern, see {@link DiceFactory}.
 */
public final class MediumDiceFactory extends DiceFactory {

    @Override
    protected Dice createMultiplierDie(Random random) {
        return new BoostDie(random);
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.MEDIUM;
    }
}
