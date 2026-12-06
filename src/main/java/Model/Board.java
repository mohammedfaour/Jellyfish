package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The game board: the shared route that all pieces travel clockwise, plus a six-square
 * home path for each colour (SRS FR-B-01..03, FR-M-02).
 * <p>
 * Boards are created only by a {@link BoardBuilder} (through {@link BoardFactory}). After
 * creation a board does not change; piece positions are kept by the pieces, not by the board.
 * <p>
 * <b>Rings.</b> The route is made of one or more rings, numbered one after the other:
 * Easy has one ring (indexes 0-51); Medium adds an outer ring of 64 (52-115); Hard adds
 * another outer ring of 72 (116-187). Each ring is travelled clockwise and wraps around.
 * A piece starts on its Start square on the outermost ring. When it reaches an Arrow square
 * of its own colour that leads inwards, its next step is onto the square of the next ring
 * that the arrow points to. The Arrow square on the Easy ring leads into the colour's home
 * path (FR-B-08).
 * <p>
 * <b>Progress.</b> To make movement simple, a piece's place can be described by its
 * <i>progress</i>: the number of steps it has made since it left the castle.
 * Progress 0 is the colour's Start square. Progress grows along the colour's path up to the
 * Arrow square into its home path ({@link #getStepsToArrow(PlayerColor)}); the next six
 * values are the home path, and {@link #getFinishProgress(PlayerColor)} is the finish square.
 * {@link #getSquareAtProgress(PlayerColor, int)} turns a progress value into a square.
 */
public class Board {

    /** Number of squares on each colour's home path, including the finish square. */
    public static final int HOME_PATH_LENGTH = 6;

    private final Difficulty difficulty;
    private final List<Square> route;
    private final int[] ringStarts;
    private final int[] ringLengths;
    private final Map<PlayerColor, List<HomeSquare>> homePaths;
    private final Map<PlayerColor, Integer> arrowIndexes;
    private final Map<Integer, Integer> arrowTargets;
    /** For each colour, the route indexes it visits: progress 0 to its home Arrow square. */
    private final Map<PlayerColor, List<Integer>> paths;

    /**
     * Package-private: use {@link BoardFactory}.
     *
     * @param difficulty   level this board belongs to
     * @param route        squares of all rings, ring after ring, each in clockwise order
     * @param ringLengths  number of squares of each ring, innermost (the Easy ring) first;
     *                     they must add up to the route length
     * @param homePaths    six home squares for each colour, step 1 first
     * @param startIndexes route index of each colour's Start square
     * @param arrowIndexes route index of each colour's Arrow square into its home path
     * @param arrowTargets for each Arrow square that leads to an inner ring: its route
     *                     index mapped to the route index it leads to
     * @throws IllegalArgumentException if the parts do not fit together, for example if a
     *                                  colour cannot reach its home Arrow square
     */
    Board(Difficulty difficulty, List<Square> route, List<Integer> ringLengths,
          Map<PlayerColor, List<HomeSquare>> homePaths,
          Map<PlayerColor, Integer> startIndexes,
          Map<PlayerColor, Integer> arrowIndexes,
          Map<Integer, Integer> arrowTargets) {
        if (difficulty == null || route == null || ringLengths == null || homePaths == null
                || startIndexes == null || arrowIndexes == null || arrowTargets == null) {
            throw new IllegalArgumentException("board parts must not be null");
        }
        this.difficulty = difficulty;
        this.route = Collections.unmodifiableList(new ArrayList<>(route));

        this.ringStarts = new int[ringLengths.size()];
        this.ringLengths = new int[ringLengths.size()];
        int total = 0;
        for (int k = 0; k < ringLengths.size(); k++) {
            if (ringLengths.get(k) == null || ringLengths.get(k) < 1) {
                throw new IllegalArgumentException("ring " + k + " needs at least one square");
            }
            this.ringStarts[k] = total;
            this.ringLengths[k] = ringLengths.get(k);
            total += ringLengths.get(k);
        }
        if (total != route.size() || ringLengths.isEmpty()) {
            throw new IllegalArgumentException("rings of " + total + " squares do not match "
                    + "a route of " + route.size());
        }

        for (Map.Entry<Integer, Integer> e : arrowTargets.entrySet()) {
            checkRouteIndex(e.getKey());
            checkRouteIndex(e.getValue());
            if (!(route.get(e.getKey()) instanceof ArrowSquare)) {
                throw new IllegalArgumentException("square " + e.getKey() + " leads inwards "
                        + "but is not an Arrow square");
            }
        }
        this.arrowTargets = Collections.unmodifiableMap(new HashMap<>(arrowTargets));

        Map<PlayerColor, List<HomeSquare>> homes = new EnumMap<>(PlayerColor.class);
        Map<PlayerColor, List<Integer>> colourPaths = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            if (!startIndexes.containsKey(color) || !arrowIndexes.containsKey(color)) {
                throw new IllegalArgumentException("missing start or arrow for " + color);
            }
            List<HomeSquare> home = homePaths.get(color);
            if (home == null || home.size() != HOME_PATH_LENGTH) {
                throw new IllegalArgumentException("home path of " + color + " must have "
                        + HOME_PATH_LENGTH + " squares");
            }
            homes.put(color, Collections.unmodifiableList(new ArrayList<>(home)));
            colourPaths.put(color, Collections.unmodifiableList(
                    tracePath(color, startIndexes.get(color), arrowIndexes.get(color))));
        }
        this.homePaths = Collections.unmodifiableMap(homes);
        this.arrowIndexes = Collections.unmodifiableMap(new EnumMap<>(arrowIndexes));
        this.paths = Collections.unmodifiableMap(colourPaths);
    }

    /**
     * Follows a colour's route from its Start square: clockwise around each ring, inwards at
     * each of its own Arrow squares that leads to an inner ring, up to its home Arrow square.
     */
    private List<Integer> tracePath(PlayerColor color, int start, int homeArrow) {
        checkRouteIndex(start);
        checkRouteIndex(homeArrow);
        List<Integer> path = new ArrayList<>();
        int index = start;
        path.add(index);
        while (index != homeArrow) {
            Integer inwards = arrowTargets.get(index);
            boolean ownArrow = route.get(index) instanceof ArrowSquare arrow
                    && arrow.redirects(color);
            index = (ownArrow && inwards != null) ? inwards : nextRouteIndex(index);
            path.add(index);
            if (path.size() > route.size()) {
                throw new IllegalArgumentException(color + " never reaches its home Arrow "
                        + "square " + homeArrow);
            }
        }
        return path;
    }

    /** @return the difficulty this board was built for */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** @return number of squares on the shared route, all rings together (52, 116 or 188) */
    public int getRouteLength() {
        return route.size();
    }

    /** @return all route squares, ring after ring, each ring clockwise (read-only) */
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

    /** @return number of rings: 1 on Easy, 2 on Medium, 3 on Hard */
    public int getRingCount() {
        return ringLengths.length;
    }

    /**
     * @param index any route index
     * @return the next index clockwise on the same ring (wraps from the ring's last square
     *         to its first)
     */
    public int nextRouteIndex(int index) {
        checkRouteIndex(index);
        int ring = ringOf(index);
        return ringStarts[ring] + (index - ringStarts[ring] + 1) % ringLengths[ring];
    }

    /**
     * @param index route index of an Arrow square
     * @return the route index on the next ring it leads to, or -1 if it leads into the
     *         home path (or is not such an Arrow square)
     */
    public int getArrowTarget(int index) {
        checkRouteIndex(index);
        return arrowTargets.getOrDefault(index, -1);
    }

    /** @return the route index of the colour's Start square */
    public int getStartIndex(PlayerColor color) {
        return paths.get(color).get(0);
    }

    /** @return the route index of the colour's Arrow square into its home path */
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
     * @return number of steps from the colour's Start square to its Arrow square into the
     *         home path (50 on Easy, 109 on Medium, 181 on Hard)
     */
    public int getStepsToArrow(PlayerColor color) {
        return paths.get(color).size() - 1;
    }

    /** @return the progress value of the colour's finish square (56, 115 or 187) */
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
            return route.get(paths.get(color).get(progress));
        }
        return homePaths.get(color).get(progress - stepsToArrow - 1);
    }

    private int ringOf(int index) {
        for (int k = ringStarts.length - 1; k >= 0; k--) {
            if (index >= ringStarts[k]) {
                return k;
            }
        }
        throw new IndexOutOfBoundsException("route index " + index);
    }

    private void checkRouteIndex(int index) {
        if (index < 0 || index >= route.size()) {
            throw new IndexOutOfBoundsException("route index " + index);
        }
    }
}
