package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Creates the board for a difficulty level (Factory pattern, SRS DC-03).
 * The rest of the game asks for "a board for this difficulty" and does not need to
 * know how each board is built.
 * <p>
 * <b>Easy board</b> (SRS FR-B-01, FR-B-04, FR-B-05), following the layout picture in the
 * project file. Route index 0 is Red's Start square; indexes grow clockwise:
 * <ul>
 *   <li>Start squares (fixed): Red 0, Green 13, Yellow 26, Blue 39.</li>
 *   <li>Arrow squares (fixed), two squares before each Start: Red 50, Green 11,
 *       Yellow 24, Blue 37.</li>
 *   <li>4 Protection squares, placed at random on regular squares at the start of
 *       every game (FR-B-06).</li>
 *   <li>No Question or Surprise squares on Easy.</li>
 * </ul>
 * Medium and Hard boards are planned for Iteration 2.
 */
public final class BoardFactory {

    /** Number of squares on the Easy shared route. */
    public static final int EASY_ROUTE_LENGTH = 52;
    /** Number of Protection squares on the Easy board. */
    public static final int EASY_PROTECTION_COUNT = 4;
    /** Distance between two neighbouring Start squares on the Easy route. */
    private static final int EASY_ARM_LENGTH = EASY_ROUTE_LENGTH / 4;
    /** An Arrow square lies this many squares before the Start square of the same colour. */
    private static final int ARROW_BEFORE_START = 2;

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
        switch (difficulty) {
            case EASY:
                return createEasy(random);
            case MEDIUM:
            case HARD:
            default:
                throw new UnsupportedOperationException(
                        difficulty + " board is planned for Iteration 2");
        }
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
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        Map<PlayerColor, Integer> starts = new EnumMap<>(PlayerColor.class);
        Map<PlayerColor, Integer> arrows = new EnumMap<>(PlayerColor.class);
        PlayerColor[] colors = PlayerColor.values(); // clockwise order
        for (int i = 0; i < colors.length; i++) {
            int start = i * EASY_ARM_LENGTH;
            starts.put(colors[i], start);
            arrows.put(colors[i], Math.floorMod(start - ARROW_BEFORE_START, EASY_ROUTE_LENGTH));
        }

        Square[] route = new Square[EASY_ROUTE_LENGTH];
        for (PlayerColor color : colors) {
            route[starts.get(color)] = new StartSquare(starts.get(color), color);
            route[arrows.get(color)] = new ArrowSquare(arrows.get(color), color);
        }

        // Protection squares: random regular squares (not Start, not Arrow).
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < EASY_ROUTE_LENGTH; i++) {
            if (route[i] == null) {
                free.add(i);
            }
        }
        Collections.shuffle(free, random);
        for (int k = 0; k < EASY_PROTECTION_COUNT; k++) {
            int index = free.get(k);
            route[index] = new ProtectionSquare(index);
        }

        for (int i = 0; i < EASY_ROUTE_LENGTH; i++) {
            if (route[i] == null) {
                route[i] = new RegularSquare(i);
            }
        }

        return new Board(Difficulty.EASY, List.of(route), createHomePaths(), starts, arrows);
    }

    private static Map<PlayerColor, List<HomeSquare>> createHomePaths() {
        Map<PlayerColor, List<HomeSquare>> paths = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            List<HomeSquare> path = new ArrayList<>();
            for (int step = 1; step <= Board.HOME_PATH_LENGTH; step++) {
                path.add(new HomeSquare(step, color));
            }
            paths.put(color, path);
        }
        return paths;
    }
}
