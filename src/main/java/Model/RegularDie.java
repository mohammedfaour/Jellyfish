package Model;

import java.util.Random;

/**
 * The regular six-sided die used on every difficulty level.
 * Produces 1-6 with equal probability (SRS FR-G-07).
 * <p>
 * The random source can be passed in, so unit tests can use a fixed seed and get the
 * same sequence of rolls every time.
 */
public class RegularDie implements Dice {

    public static final int MIN_VALUE = 1;
    public static final int MAX_VALUE = 6;

    private final Random random;
    private int lastValue;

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
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    @Override
    public int roll() {
        lastValue = MIN_VALUE + random.nextInt(MAX_VALUE - MIN_VALUE + 1);
        return lastValue;
    }

    @Override
    public int getMinValue() {
        return MIN_VALUE;
    }

    @Override
    public int getMaxValue() {
        return MAX_VALUE;
    }

    @Override
    public int getLastValue() {
        return lastValue;
    }

    @Override
    public String getName() {
        return "Regular";
    }
}
