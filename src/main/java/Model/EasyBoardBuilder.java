package Model;

import java.util.Random;

/**
 * Builds the Easy board (SRS FR-B-01, FR-B-04, FR-B-05): one step of the Template Method
 * in {@link BoardBuilder}.
 * <ul>
 *   <li>A shared route of {@value #ROUTE_LENGTH} squares. Index 0 is Red's Start square and
 *       indexes grow clockwise.</li>
 *   <li>Start squares (fixed): Red 0, Green 13, Yellow 26, Blue 39, in the clockwise order
 *       of {@link PlayerColor}.</li>
 *   <li>Arrow squares (fixed), {@value #ARROW_BEFORE_START} squares before each Start:
 *       Red 50, Green 11, Yellow 24, Blue 37.</li>
 *   <li>{@value #PROTECTION_COUNT} Protection squares at random. No Question or Surprise
 *       squares.</li>
 * </ul>
 */
public final class EasyBoardBuilder extends BoardBuilder {

    /** Number of squares on the Easy shared route. */
    public static final int ROUTE_LENGTH = 52;
    /** Number of Protection squares on the Easy board. */
    public static final int PROTECTION_COUNT = 4;
    /** Distance between two neighbouring Start squares. */
    private static final int ARM_LENGTH = ROUTE_LENGTH / 4;
    /** An Arrow square lies this many squares before the Start square of the same colour. */
    private static final int ARROW_BEFORE_START = 2;

    /** @param random random source for the Protection squares */
    public EasyBoardBuilder(Random random) {
        super(random);
    }

    @Override
    protected Difficulty difficulty() {
        return Difficulty.EASY;
    }

    @Override
    protected int routeLength() {
        return ROUTE_LENGTH;
    }

    @Override
    protected void placeStartAndArrowSquares() {
        PlayerColor[] colors = PlayerColor.values(); // clockwise order
        for (int i = 0; i < colors.length; i++) {
            int start = i * ARM_LENGTH;
            placeStart(colors[i], start);
            placeArrow(colors[i], Math.floorMod(start - ARROW_BEFORE_START, ROUTE_LENGTH));
        }
    }

    @Override
    protected int protectionCount() {
        return PROTECTION_COUNT;
    }
}
