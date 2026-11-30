package View;

import Model.Board;
import Model.Difficulty;
import Model.PlayerColor;

import java.awt.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Where every square of a board is drawn on the screen grid (FR-UI-04, risk R3).
 * <p>
 * The Model only knows the route order; this class turns a route index into a grid cell
 * (column, row). The cells of the route are read from a layout data file for each
 * difficulty ({@code /boards/easy.txt}, {@code medium.txt}, {@code hard.txt}), so a board
 * shape can be changed without changing code.
 * <ul>
 *   <li>Easy: a 15 x 15 grid with the 52-square route.</li>
 *   <li>Medium: a 17 x 17 grid - the Easy board plus an outer ring of 64 squares.</li>
 *   <li>Hard: a 19 x 19 grid - the Medium board plus another ring of 72 squares.</li>
 * </ul>
 * The castles, home paths and centre are the Easy ones, moved inwards by the width of the
 * extra rings. Castles: Red bottom-left, Green top-left, Yellow top-right, Blue
 * bottom-right.
 */
public final class BoardLayout {

    /** Grid size of the Easy board; bigger boards add rings around it. */
    public static final int EASY_GRID_SIZE = 15;
    /** Width of a castle, in cells. */
    public static final int CASTLE_SIZE = 6;
    /** First row and column of the 3 x 3 centre on the Easy grid. */
    private static final int EASY_CENTRE = 6;

    private static final Map<Difficulty, BoardLayout> CACHE = new EnumMap<>(Difficulty.class);

    private final int gridSize;
    private final int offset;
    private final List<Point> route;

    private BoardLayout(int gridSize, List<Point> route) {
        if (gridSize < EASY_GRID_SIZE || (gridSize - EASY_GRID_SIZE) % 2 != 0) {
            throw new IllegalArgumentException("grid size must be 15, 17, 19, ...: " + gridSize);
        }
        this.gridSize = gridSize;
        this.offset = (gridSize - EASY_GRID_SIZE) / 2;
        this.route = Collections.unmodifiableList(new ArrayList<>(route));
    }

    /**
     * @return the layout of the board of this difficulty, read once from its data file
     * @throws IllegalStateException if the file is missing or not valid
     */
    public static synchronized BoardLayout forDifficulty(Difficulty difficulty) {
        BoardLayout layout = CACHE.get(difficulty);
        if (layout == null) {
            String file = "/boards/" + difficulty.name().toLowerCase(Locale.ROOT) + ".txt";
            try (InputStream in = BoardLayout.class.getResourceAsStream(file)) {
                if (in == null) {
                    throw new IllegalStateException("board layout file not found: " + file);
                }
                layout = parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("cannot read board layout " + file, e);
            }
            CACHE.put(difficulty, layout);
        }
        return layout;
    }

    /**
     * Reads a layout: a line {@code grid N}, then one line {@code index column row} per route
     * square, indexes 0, 1, 2, ... in order. Empty lines and lines starting with # are
     * ignored.
     *
     * @throws IllegalArgumentException if the text is not a valid layout
     */
    static BoardLayout parse(Reader text) throws IOException {
        int gridSize = -1;
        List<Point> cells = new ArrayList<>();
        Set<Point> used = new HashSet<>();
        BufferedReader reader = new BufferedReader(text);
        String line;
        int lineNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+");
            try {
                if (parts[0].equals("grid") && parts.length == 2) {
                    gridSize = Integer.parseInt(parts[1]);
                    continue;
                }
                if (parts.length != 3 || gridSize < 0) {
                    throw new IllegalArgumentException("expected 'grid N' first, then "
                            + "'index column row'");
                }
                int index = Integer.parseInt(parts[0]);
                Point cell = new Point(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                if (index != cells.size()) {
                    throw new IllegalArgumentException("expected index " + cells.size());
                }
                if (cell.x < 0 || cell.y < 0 || cell.x >= gridSize || cell.y >= gridSize) {
                    throw new IllegalArgumentException("cell outside the grid");
                }
                if (!used.add(cell)) {
                    throw new IllegalArgumentException("cell used twice");
                }
                cells.add(cell);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("board layout line " + lineNumber + ": "
                        + e.getMessage(), e);
            }
        }
        if (gridSize < 0 || cells.isEmpty()) {
            throw new IllegalArgumentException("board layout has no grid size or no squares");
        }
        return new BoardLayout(gridSize, cells);
    }

    /** @return number of cells in each row and column */
    public int getGridSize() {
        return gridSize;
    }

    /** @return number of route squares in the layout */
    public int getRouteLength() {
        return route.size();
    }

    /** @return grid cell (x = column, y = row) of a route index */
    public Point routeCell(int index) {
        return new Point(route.get(index));
    }

    /**
     * @param step 1-6, as in {@link Model.HomeSquare#getIndex()}; step 6 is the finish,
     *             which lies in the colour's triangle of the centre
     * @return grid cell of that step on the colour's home path
     */
    public Point homeCell(PlayerColor color, int step) {
        if (step < 1 || step > Board.HOME_PATH_LENGTH) {
            throw new IllegalArgumentException("home step must be 1-6: " + step);
        }
        // On the Easy grid the home paths run from next to the Arrow towards the centre.
        Point p;
        switch (color) {
            case RED:
                p = new Point(7, 14 - step);
                break;
            case GREEN:
                p = new Point(step, 7);
                break;
            case YELLOW:
                p = new Point(7, step);
                break;
            case BLUE:
            default:
                p = new Point(14 - step, 7);
                break;
        }
        return moved(p);
    }

    /** @return top-left grid cell of the colour's 6 x 6 castle */
    public Point castleCorner(PlayerColor color) {
        switch (color) {
            case RED:
                return moved(new Point(0, 9));
            case GREEN:
                return moved(new Point(0, 0));
            case YELLOW:
                return moved(new Point(9, 0));
            case BLUE:
            default:
                return moved(new Point(9, 9));
        }
    }

    /** @return top-left grid cell of the 3 x 3 centre */
    public Point centreCorner() {
        return moved(new Point(EASY_CENTRE, EASY_CENTRE));
    }

    /**
     * The direction an Arrow square points: towards the centre of the board, across the
     * side of the board it is on.
     *
     * @return one of the arrow characters up, down, left or right
     */
    public String arrowTowardsCentre(Point cell) {
        int middle = (gridSize - 1) / 2;
        int dx = cell.x - middle;
        int dy = cell.y - middle;
        if (Math.abs(dx) > Math.abs(dy)) {
            return dx < 0 ? "→" : "←";
        }
        return dy < 0 ? "↓" : "↑";
    }

    /** Moves a cell of the Easy grid to the same place on this (maybe bigger) grid. */
    private Point moved(Point easyCell) {
        return new Point(easyCell.x + offset, easyCell.y + offset);
    }
}
