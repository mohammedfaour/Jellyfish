package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The game board: the shared route that all pieces travel clockwise, plus a six-square
 * home path for each colour (SRS FR-B-01, FR-M-02).
 * <p>
 * Boards are created only by {@link BoardFactory}. After creation a board does not change;
 * piece positions are kept by the pieces, not by the board.
 * <p>
 * <b>Progress.</b> To make movement simple, a piece's place can be described by its
 * <i>progress</i>: the number of steps it has made since it left the castle.
 * Progress 0 is the colour's Start square. Progress grows along the route up to the
 * colour's Arrow square ({@link #getStepsToArrow(PlayerColor)}); the next six values are
 * the home path, and {@link #getFinishProgress(PlayerColor)} is the finish square.
 * {@link #getSquareAtProgress(PlayerColor, int)} turns a progress value into a square.
 */
public class Board {

    /** Number of squares on each colour's home path, including the finish square. */
    public static final int HOME_PATH_LENGTH = 6;

    private final Difficulty difficulty;
    private final List<Square> route;
    private final Map<PlayerColor, List<HomeSquare>> homePaths;
    private final Map<PlayerColor, Integer> startIndexes;
    private final Map<PlayerColor, Integer> arrowIndexes;

    /**
     * Package-private: use {@link BoardFactory}.
     *
     * @param difficulty   level this board belongs to
     * @param route        squares of the shared route in clockwise order
     * @param homePaths    six home squares for each colour, step 1 first
     * @param startIndexes route index of each colour's Start square
     * @param arrowIndexes route index of each colour's Arrow square
     */
    Board(Difficulty difficulty, List<Square> route,
          Map<PlayerColor, List<HomeSquare>> homePaths,
          Map<PlayerColor, Integer> startIndexes,
          Map<PlayerColor, Integer> arrowIndexes) {
        if (difficulty == null || route == null || homePaths == null
                || startIndexes == null || arrowIndexes == null) {
            throw new IllegalArgumentException("board parts must not be null");
        }
        for (PlayerColor color : PlayerColor.values()) {
            if (!startIndexes.containsKey(color) || !arrowIndexes.containsKey(color)) {
                throw new IllegalArgumentException("missing start or arrow for " + color);
            }
            List<HomeSquare> path = homePaths.get(color);
            if (path == null || path.size() != HOME_PATH_LENGTH) {
                throw new IllegalArgumentException("home path of " + color + " must have "
                        + HOME_PATH_LENGTH + " squares");
            }
        }
        this.difficulty = difficulty;
        this.route = Collections.unmodifiableList(new ArrayList<>(route));
        Map<PlayerColor, List<HomeSquare>> paths = new EnumMap<>(PlayerColor.class);
        homePaths.forEach((c, p) -> paths.put(c, Collections.unmodifiableList(new ArrayList<>(p))));
        this.homePaths = Collections.unmodifiableMap(paths);
        this.startIndexes = Collections.unmodifiableMap(new EnumMap<>(startIndexes));
        this.arrowIndexes = Collections.unmodifiableMap(new EnumMap<>(arrowIndexes));
    }

    /** @return the difficulty this board was built for */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** @return number of squares on the shared route (52 on Easy) */
    public int getRouteLength() {
        return route.size();
    }

    /** @return all route squares in clockwise order (read-only) */
    public List<Square> getRoute() {
        return route;
    }

    /**
     * @param index route index, 0 to {@code getRouteLength() - 1}
     * @return the square at that index
     * @throws IndexOutOfBoundsException if the index is not on the route
     */
    public Square getRouteSquare(int index) {
        return route.get(index);
    }

    /**
     * @param index any route index
     * @return the next index clockwise (wraps from the last square to 0)
     */
    public int nextRouteIndex(int index) {
        checkRouteIndex(index);
        return (index + 1) % route.size();
    }

    /** @return the route index of the colour's Start square */
    public int getStartIndex(PlayerColor color) {
        return startIndexes.get(color);
    }

    /** @return the route index of the colour's Arrow square */
    public int getArrowIndex(PlayerColor color) {
        return arrowIndexes.get(color);
    }

    /** @return the colour's six home squares, step 1 first and the finish last (read-only) */
    public List<HomeSquare> getHomePath(PlayerColor color) {
        return homePaths.get(color);
    }

    /** @return route indexes of all squares of the given type, in route order */
    public List<Integer> getRouteIndexesOfType(SquareType type) {
        List<Integer> result = new ArrayList<>();
        for (Square square : route) {
            if (square.getType() == type) {
                result.add(square.getIndex());
            }
        }
        return result;
    }

    /**
     * @return number of steps from the colour's Start square to its Arrow square
     *         (50 on Easy)
     */
    public int getStepsToArrow(PlayerColor color) {
        int start = getStartIndex(color);
        int arrow = getArrowIndex(color);
        return Math.floorMod(arrow - start, route.size());
    }

    /** @return the progress value of the colour's finish square (56 on Easy) */
    public int getFinishProgress(PlayerColor color) {
        return getStepsToArrow(color) + HOME_PATH_LENGTH;
    }

    /**
     * Converts a piece's progress into the square it stands on.
     *
     * @param color    colour of the piece
     * @param progress steps made since leaving the castle, 0 to {@link #getFinishProgress}
     * @return the square for that progress
     * @throws IllegalArgumentException if progress is outside 0..finish
     */
    public Square getSquareAtProgress(PlayerColor color, int progress) {
        int finish = getFinishProgress(color);
        if (progress < 0 || progress > finish) {
            throw new IllegalArgumentException("progress must be 0-" + finish + ": " + progress);
        }
        int stepsToArrow = getStepsToArrow(color);
        if (progress <= stepsToArrow) {
            return route.get((getStartIndex(color) + progress) % route.size());
        }
        return homePaths.get(color).get(progress - stepsToArrow - 1);
    }

    private void checkRouteIndex(int index) {
        if (index < 0 || index >= route.size()) {
            throw new IndexOutOfBoundsException("route index " + index);
        }
    }
}
