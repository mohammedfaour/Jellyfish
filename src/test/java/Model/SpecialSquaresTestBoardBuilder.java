package Model;

import java.util.Random;

/**
 * Test-only board: the Easy layout (52 route squares, same Start and Arrow squares) with
 * Question and Surprise squares added, so question effects can be tested before the Medium
 * and Hard boards exist. It is one more concrete step of the Template Method in
 * {@link BoardBuilder}; production code never uses it.
 */
final class SpecialSquaresTestBoardBuilder extends BoardBuilder {

    private static final int ARM_LENGTH = EasyBoardBuilder.ROUTE_LENGTH / 4;

    SpecialSquaresTestBoardBuilder(Random random) {
        super(random);
    }

    /** @return a board with 4 Protection, 2 Question squares per level and 2 Surprise squares */
    static Board create(long seed) {
        return new SpecialSquaresTestBoardBuilder(new Random(seed)).build();
    }

    /** Only a label: this is NOT the Medium board (FR-B-02), which M. Daher builds. */
    @Override
    protected Difficulty difficulty() {
        return Difficulty.MEDIUM;
    }

    @Override
    protected int routeLength() {
        return EasyBoardBuilder.ROUTE_LENGTH;
    }

    @Override
    protected void placeStartAndArrowSquares() {
        PlayerColor[] colors = PlayerColor.values();
        for (int i = 0; i < colors.length; i++) {
            int start = i * ARM_LENGTH;
            placeStart(colors[i], start);
            placeArrow(colors[i], Math.floorMod(start - 2, EasyBoardBuilder.ROUTE_LENGTH));
        }
    }

    @Override
    protected int protectionCount() {
        return EasyBoardBuilder.PROTECTION_COUNT;
    }

    @Override
    protected int questionCountPerLevel() {
        return 2;
    }

    @Override
    protected int surpriseCount() {
        return 2;
    }
}
