package Model;

import java.util.Random;

/**
 * The regular six-sided die, also called the step die, used on every difficulty level.
 * Produces 1-6 with equal probability (SRS FR-G-07).
 * <p>
 * The random source can be passed in, so unit tests can use a fixed seed and get the
 * same sequence of rolls every time.
 */
public class RegularDie extends UniformDie {

    public static final int MIN_VALUE = 1;
    public static final int MAX_VALUE = 6;

    /** Creates a die with its own random source (used in the real game). */
    public RegularDie() {
        this(new Random());
    }

    /**
     * Creates a die that uses the given random source.
     *
     * @param random random source; must not be null
     * @throws IllegalArgumentException if random is null
     */
    public RegularDie(Random random) {
        super(MIN_VALUE, MAX_VALUE, random);
    }

    @Override
    public String getName() {
        return "Regular";
    }
}
