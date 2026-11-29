package Model;

import java.util.Random;

/**
 * A die whose values, from its smallest to its largest, are all equally likely.
 * The regular, Boost and UltraBoost dice differ only in their range and name, so they
 * share this roll implementation (SRS FR-G-07, FR-G-08, FR-G-09).
 * <p>
 * The random source is passed in, so unit tests can use a fixed seed and get the same
 * sequence of rolls every time.
 */
public abstract class UniformDie implements Dice {

    private final int minValue;
    private final int maxValue;
    private final Random random;
    private int lastValue;

    /**
     * @param minValue smallest value the die can produce, 1 or more
     * @param maxValue largest value the die can produce, at least {@code minValue}
     * @param random   random source; must not be null
     * @throws IllegalArgumentException if the range is invalid or random is null
     */
    protected UniformDie(int minValue, int maxValue, Random random) {
        if (minValue < 1 || maxValue < minValue) {
            throw new IllegalArgumentException(
                    "invalid range " + minValue + "-" + maxValue);
        }
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.random = random;
    }

    @Override
    public final int roll() {
        lastValue = minValue + random.nextInt(maxValue - minValue + 1);
        return lastValue;
    }

    @Override
    public final int getMinValue() {
        return minValue;
    }

    @Override
    public final int getMaxValue() {
        return maxValue;
    }

    @Override
    public final int getLastValue() {
        return lastValue;
    }

    @Override
    public String toString() {
        return getName() + " die (" + minValue + "-" + maxValue + ")";
    }
}
