package Model;

import java.util.Random;

/**
 * Dice of the Easy level: the regular die only (SRS FR-G-06, FR-G-10).
 * Concrete creator of the Factory Method pattern, see {@link DiceFactory}.
 */
public final class EasyDiceFactory extends DiceFactory {

    /** The Easy level rolls no multiplier die, so the piece moves by the regular die. */
    @Override
    protected Dice createMultiplierDie(Random random) {
        return null;
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.EASY;
    }
}
