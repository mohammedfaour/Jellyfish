package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Builds a {@link Board} (Template Method pattern, Practice 5).
 * <p>
 * {@link #build()} is the template method. It is {@code final}, so every difficulty builds
 * its board with the same steps in the same order:
 * <ol>
 *   <li>create an empty route of {@link #routeLength()} squares;</li>
 *   <li>{@link #placeStartAndArrowSquares()}: the fixed squares, different for each
 *       difficulty (SRS FR-B-05);</li>
 *   <li>place the Protection, Question and Surprise squares on random free squares, as many
 *       as the difficulty asks for (FR-B-04, FR-B-06);</li>
 *   <li>make every square that is still empty a Regular square;</li>
 *   <li>create the six-square home path of each colour;</li>
 *   <li>put the parts together into a {@link Board}.</li>
 * </ol>
 * Each difficulty is a subclass that fills in the steps that differ: {@link #difficulty()},
 * {@link #routeLength()}, {@link #placeStartAndArrowSquares()} and {@link #protectionCount()},
 * and, when it has them, {@link #questionCountPerLevel()} and {@link #surpriseCount()}.
 * The common steps are private, so a subclass cannot change them.
 * <p>
 * {@link BoardFactory} chooses the builder for the difficulty the players picked.
 */
public abstract class BoardBuilder {

    private final Random random;

    private Square[] route;
    private Map<PlayerColor, Integer> startIndexes;
    private Map<PlayerColor, Integer> arrowIndexes;
    private Map<Integer, Integer> arrowTargets;
    private Map<PlayerColor, List<HomeSquare>> homePaths;

    /**
     * @param random random source for the random squares; pass a seeded {@code Random} in
     *               tests to get the same board every time
     */
    protected BoardBuilder(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    /**
     * The template method: builds a new board in the fixed order of steps.
     * Each call builds a new board; its random squares come from the next values of the
     * random source.
     *
     * @return the new board
     * @throws IllegalStateException if a subclass places two squares on the same index, or
     *                               asks for more random squares than there are free squares
     */
    public final Board build() {
        createEmptyRoute();
        placeStartAndArrowSquares();
        placeRandomSquares();
        fillRegularSquares();
        createHomePaths();
        return assemble();
    }

    // ---- Steps each difficulty fills in -------------------------------------------------

    /** @return the difficulty of the boards this builder makes */
    protected abstract Difficulty difficulty();

    /** @return the number of squares on the shared route, all rings together */
    protected abstract int routeLength();

    /**
     * Optional step: boards with outer rings (Medium, Hard) list their rings here.
     *
     * @return the number of squares of each ring, innermost first; they must add up to
     *         {@link #routeLength()}. The default is one ring of the whole route.
     */
    protected List<Integer> ringLengths() {
        return List.of(routeLength());
    }

    /**
     * Places each colour's Start and Arrow squares at their fixed indexes, using
     * {@link #placeStart} and {@link #placeArrow}.
     */
    protected abstract void placeStartAndArrowSquares();

    /** @return the number of Protection squares (SRS FR-B-04) */
    protected abstract int protectionCount();

    /**
     * Optional step: boards without Question squares keep the default.
     *
     * @return the number of Question squares of each level (SRS FR-B-04)
     */
    protected int questionCountPerLevel() {
        return 0;
    }

    /**
     * Optional step: boards without Surprise squares keep the default.
     *
     * @return the number of Surprise squares (SRS FR-B-04)
     */
    protected int surpriseCount() {
        return 0;
    }

    // ---- Helpers for subclasses ------------------------------------------------------------

    /** Puts the Start square of a colour on the route. */
    protected final void placeStart(PlayerColor color, int index) {
        put(new StartSquare(index, color));
        startIndexes.put(color, index);
    }

    /** Puts the Arrow square that leads a colour into its home path on the route. */
    protected final void placeArrow(PlayerColor color, int index) {
        put(new ArrowSquare(index, color));
        arrowIndexes.put(color, index);
    }

    /**
     * Puts an Arrow square of a colour on an outer ring; it leads that colour's pieces to
     * the square {@code leadsTo} on the next ring inwards (SRS FR-B-08).
     */
    protected final void placeArrowInwards(PlayerColor color, int index, int leadsTo) {
        put(new ArrowSquare(index, color));
        arrowTargets.put(index, leadsTo);
    }

    // ---- Common steps -----------------------------------------------------------------------

    private void createEmptyRoute() {
        route = new Square[routeLength()];
        startIndexes = new EnumMap<>(PlayerColor.class);
        arrowIndexes = new EnumMap<>(PlayerColor.class);
        arrowTargets = new HashMap<>();
    }

    /** Protection, Question and Surprise squares go on random squares that are still free. */
    private void placeRandomSquares() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < route.length; i++) {
            if (route[i] == null) {
                free.add(i);
            }
        }
        int needed = protectionCount()
                + questionCountPerLevel() * QuestionLevel.values().length
                + surpriseCount();
        if (needed > free.size()) {
            throw new IllegalStateException(needed + " random squares do not fit on "
                    + free.size() + " free squares");
        }
        Collections.shuffle(free, random);

        int next = 0;
        for (int k = 0; k < protectionCount(); k++) {
            put(new ProtectionSquare(free.get(next++)));
        }
        for (QuestionLevel level : QuestionLevel.values()) {
            for (int k = 0; k < questionCountPerLevel(); k++) {
                put(new QuestionSquare(free.get(next++), level));
            }
        }
        for (int k = 0; k < surpriseCount(); k++) {
            put(new SurpriseSquare(free.get(next++)));
        }
    }

    private void fillRegularSquares() {
        for (int i = 0; i < route.length; i++) {
            if (route[i] == null) {
                route[i] = new RegularSquare(i);
            }
        }
    }

    private void createHomePaths() {
        homePaths = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            List<HomeSquare> path = new ArrayList<>();
            for (int step = 1; step <= Board.HOME_PATH_LENGTH; step++) {
                path.add(new HomeSquare(step, color));
            }
            homePaths.put(color, path);
        }
    }

    private Board assemble() {
        try {
            return new Board(difficulty(), List.of(route), ringLengths(), homePaths,
                    startIndexes, arrowIndexes, arrowTargets);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new IllegalStateException("the steps did not make a valid board: "
                    + e.getMessage(), e);
        }
    }

    private void put(Square square) {
        int index = square.getIndex();
        if (index >= route.length) {
            throw new IllegalStateException("index " + index + " is outside the route of "
                    + route.length + " squares");
        }
        if (route[index] != null) {
            throw new IllegalStateException("square " + index + " is already " + route[index]);
        }
        route[index] = square;
    }
}
