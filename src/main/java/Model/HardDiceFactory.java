package Model;

import java.util.Random;

/**
 * Dice of the Hard level: the regular die and the UltraBoost die (SRS FR-G-06, FR-G-09).
 * Concrete creator of the Factory Method pattern, see {@link DiceFactory}.
 */
public final class HardDiceFactory extends DiceFactory {

    @Override
    protected Dice createMultiplierDie(Random random) {
        return new UltraBoostDie(random);
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.HARD;
    }
}
