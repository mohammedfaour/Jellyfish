package Model;

import java.util.Random;

/**
 * The Boost die of the Medium level: 1-3 with equal probability (SRS FR-G-08).
 * <p>
 * It is rolled together with the regular die. Its value N is a multiplier: the piece
 * moves regular &times; (N &minus; 1) steps, so N = 1 gives 0 steps (FR-G-11). The die
 * only produces N; the step count is worked out by the movement rules.
 */
public class BoostDie extends UniformDie {

    public static final int MIN_VALUE = 1;
    public static final int MAX_VALUE = 3;

    /** Creates a die with its own random source (used in the real game). */
    public BoostDie() {
        this(new Random());
    }

    /**
     * Creates a die that uses the given random source.
     *
     * @param random random source; must not be null
     * @throws IllegalArgumentException if random is null
     */
    public BoostDie(Random random) {
        super(MIN_VALUE, MAX_VALUE, random);
    }

    @Override
    public String getName() {
        return "Boost";
    }
}
