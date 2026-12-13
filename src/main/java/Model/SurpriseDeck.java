package Model;

import java.util.Random;
import java.util.function.IntSupplier;

/**
 * Draws one Surprise event each time a piece lands on a Surprise square (SRS FR-S-02).
 * <p>
 * The deck draws a percent value from 0 to 99 and maps it with
 * {@link SurpriseEvent#fromPercent}. In the game the percent comes from a
 * {@link java.util.Random}; tests pass a fixed sequence of percents, so every draw is known
 * in advance and no test depends on luck.
 */
public final class SurpriseDeck {

    private final IntSupplier percentSource;

    /**
     * @param random random source; pass a seeded {@code Random} for a repeatable game
     * @throws IllegalArgumentException if random is null
     */
    public SurpriseDeck(Random random) {
        this(percentsFrom(random));
    }

    /**
     * Package-private, for tests: draws from the given percent values.
     *
     * @param percentSource supplies values from 0 to 99
     */
    SurpriseDeck(IntSupplier percentSource) {
        if (percentSource == null) {
            throw new IllegalArgumentException("percentSource must not be null");
        }
        this.percentSource = percentSource;
    }

    private static IntSupplier percentsFrom(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        return () -> random.nextInt(SurpriseEvent.PERCENT_RANGE);
    }

    /**
     * @return the next event
     * @throws IllegalArgumentException if the percent source gives a value outside 0-99
     */
    public SurpriseEvent draw() {
        return SurpriseEvent.fromPercent(percentSource.getAsInt());
    }
}
