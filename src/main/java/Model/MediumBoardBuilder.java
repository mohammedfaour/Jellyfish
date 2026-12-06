package Model;

import java.util.List;
import java.util.Random;

/**
 * Builds the Medium board (SRS FR-B-02, FR-B-04, FR-B-05): one step of the Template Method
 * in {@link BoardBuilder}.
 * <ul>
 *   <li>The Easy ring (52 squares) plus an outer ring of 64 squares: 116 route squares.</li>
 *   <li>4 Start squares, one in each corner of the outer ring, next to the castle.</li>
 *   <li>8 Arrow squares, two per colour: one from the outer ring to the Easy ring, one from
 *       the Easy ring into the home path. The square numbers are in {@link RingLayout}.</li>
 *   <li>At random: {@value #PROTECTION_COUNT} Protection squares,
 *       {@value #QUESTIONS_PER_LEVEL} Question squares of each level (6 in total) and
 *       {@value #SURPRISE_COUNT} Surprise squares (FR-B-06).</li>
 * </ul>
 * The Easy board's Start squares (0, 13, 26, 39) are ordinary squares on this board.
 */
public final class MediumBoardBuilder extends BoardBuilder {

    /** Number of route squares: the Easy ring plus the Medium ring. */
    public static final int ROUTE_LENGTH = RingLayout.EASY_RING + RingLayout.MEDIUM_RING;
    /** Number of Protection squares on the Medium board. */
    public static final int PROTECTION_COUNT = 8;
    /** Number of Question squares of each level on the Medium board. */
    public static final int QUESTIONS_PER_LEVEL = 2;
    /** Number of Surprise squares on the Medium board. */
    public static final int SURPRISE_COUNT = 2;

    /** @param random random source for the Protection, Question and Surprise squares */
    public MediumBoardBuilder(Random random) {
        super(random);
    }

    @Override
    protected Difficulty difficulty() {
        return Difficulty.MEDIUM;
    }

    @Override
    protected int routeLength() {
        return ROUTE_LENGTH;
    }

    @Override
    protected List<Integer> ringLengths() {
        return List.of(RingLayout.EASY_RING, RingLayout.MEDIUM_RING);
    }

    @Override
    protected void placeStartAndArrowSquares() {
        for (PlayerColor color : PlayerColor.values()) {
            placeStart(color, RingLayout.mediumRingCorner(color));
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
