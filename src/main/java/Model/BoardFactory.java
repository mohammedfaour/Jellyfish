package Model;

import java.util.Random;

/**
 * Creates the board for a difficulty level (Factory pattern, SRS DC-03).
 * The rest of the game asks for "a board for this difficulty" and does not need to
 * know how each board is built.
 * <p>
 * The building itself is done by a {@link BoardBuilder} subclass (Template Method
 * pattern): this factory only chooses which builder to use. The Easy board is described in
 * {@link EasyBoardBuilder}. Medium and Hard boards are planned for Iteration 2.
 */
public final class BoardFactory {

    /** Number of squares on the Easy shared route. Same as {@link EasyBoardBuilder#ROUTE_LENGTH}. */
    public static final int EASY_ROUTE_LENGTH = EasyBoardBuilder.ROUTE_LENGTH;
    /** Number of Protection squares on the Easy board. Same as {@link EasyBoardBuilder#PROTECTION_COUNT}. */
    public static final int EASY_PROTECTION_COUNT = EasyBoardBuilder.PROTECTION_COUNT;

    private BoardFactory() {
        // static factory only
    }

    /**
     * Creates the board for the chosen difficulty.
     *
     * @param difficulty level chosen in the game setup
     * @param random     random source for the random special squares
     * @return a new board
     * @throws UnsupportedOperationException for Medium and Hard (Iteration 2)
     */
    public static Board createBoard(Difficulty difficulty, Random random) {
        if (difficulty == null) {
            throw new IllegalArgumentException("difficulty must not be null");
        }
        return builderFor(difficulty, random).build();
    }

    /** Creates an Easy board using a new random source. */
    public static Board createEasy() {
        return createEasy(new Random());
    }

    /**
     * Creates an Easy board.
     *
     * @param random random source for the Protection squares; pass a seeded
     *               {@code Random} in tests to get the same board every time
     * @return a new Easy board
     */
    public static Board createEasy(Random random) {
        return new EasyBoardBuilder(random).build();
    }

    private static BoardBuilder builderFor(Difficulty difficulty, Random random) {
        switch (difficulty) {
            case EASY:
                return new EasyBoardBuilder(random);
            case MEDIUM:
            case HARD:
            default:
                throw new UnsupportedOperationException(
                        difficulty + " board is planned for Iteration 2");
        }
    }
}
