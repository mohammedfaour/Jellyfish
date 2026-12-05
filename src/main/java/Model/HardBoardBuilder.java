package Model;

import java.util.List;
import java.util.Random;

/**
 * Builds the Hard board (SRS FR-B-03, FR-B-04, FR-B-05): one step of the Template Method
 * in {@link BoardBuilder}.
 * <ul>
 *   <li>The Easy ring (52), the Medium ring (64) and an outer ring of 72 squares:
 *       188 route squares.</li>
 *   <li>4 Start squares, one in each corner of the outermost ring, next to the castle.</li>
 *   <li>12 Arrow squares, three per colour: Hard ring to Medium ring, Medium ring to Easy
 *       ring, Easy ring into the home path. The square numbers are in {@link RingLayout}.</li>
 *   <li>At random: {@value #PROTECTION_COUNT} Protection squares,
 *       {@value #QUESTIONS_PER_LEVEL} Question squares of each level (9 in total) and
 *       {@value #SURPRISE_COUNT} Surprise squares (FR-B-06).</li>
 * </ul>
 * The corners of the Medium ring and the Easy board's Start squares are ordinary squares
 * on this board.
 */
public final class HardBoardBuilder extends BoardBuilder {

    /** Number of route squares: the Easy, Medium and Hard rings. */
    public static final int ROUTE_LENGTH =
            RingLayout.EASY_RING + RingLayout.MEDIUM_RING + RingLayout.HARD_RING;
    /** Number of Protection squares on the Hard board. */
    public static final int PROTECTION_COUNT = 12;
    /** Number of Question squares of each level on the Hard board. */
    public static final int QUESTIONS_PER_LEVEL = 3;
    /** Number of Surprise squares on the Hard board. */
    public static final int SURPRISE_COUNT = 3;

    /** @param random random source for the Protection, Question and Surprise squares */
    public HardBoardBuilder(Random random) {
        super(random);
    }

    @Override
    protected Difficulty difficulty() {
        return Difficulty.HARD;
    }

    @Override
    protected int routeLength() {
        return ROUTE_LENGTH;
    }

    @Override
    protected List<Integer> ringLengths() {
        return List.of(RingLayout.EASY_RING, RingLayout.MEDIUM_RING, RingLayout.HARD_RING);
    }

    @Override
    protected void placeStartAndArrowSquares() {
        for (PlayerColor color : PlayerColor.values()) {
            placeStart(color, RingLayout.hardRingCorner(color));
            placeArrowInwards(color, RingLayout.hardRingArrow(color),
                    RingLayout.mediumRingEntry(color));
            placeArrowInwards(color, RingLayout.mediumRingArrow(color),
                    RingLayout.easyRingEntry(color));
            placeArrow(color, RingLayout.homeArrow(color));
        }
    }

    @Override
    protected int protectionCount() {
        return PROTECTION_COUNT;
    }

    @Override
    protected int questionCountPerLevel() {
        return QUESTIONS_PER_LEVEL;
    }

    @Override
    protected int surpriseCount() {
        return SURPRISE_COUNT;
    }
}
