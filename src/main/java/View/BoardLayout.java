package View;

import Model.PlayerColor;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where every square of the Easy board is drawn on the 15x15 grid (FR-UI-04).
 * <p>
 * The Model only knows the route order (index 0 is Red's Start square, indexes grow
 * clockwise); this class turns a route index or a home step into a grid cell
 * (column, row). Castles: Red bottom-left, Green top-left, Yellow top-right,
 * Blue bottom-right; the 3x3 centre is the goal.
 */
public final class BoardLayout {

    /** Number of cells in each row and column of the grid. */
    public static final int GRID_SIZE = 15;
    /** Width of a castle, in cells. */
    public static final int CASTLE_SIZE = 6;

    private static final List<Point> ROUTE = createRoute();
    private static final Map<PlayerColor, List<Point>> HOME_PATHS = createHomePaths();
    private static final Map<PlayerColor, Point> CASTLE_CORNERS = createCastleCorners();

    private BoardLayout() {
    }

    /** @return number of route cells (52) */
    public static int getRouteLength() {
        return ROUTE.size();
    }

    /** @return grid cell (x = column, y = row) of a route index */
    public static Point routeCell(int index) {
        return new Point(ROUTE.get(index));
    }

    /**
     * @param step 1-6, as in {@link Model.HomeSquare#getIndex()}
     * @return grid cell of that step on the colour's home path
     */
    public static Point homeCell(PlayerColor color, int step) {
        return new Point(HOME_PATHS.get(color).get(step - 1));
    }

    /** @return top-left grid cell of the colour's 6x6 castle */
    public static Point castleCorner(PlayerColor color) {
        return new Point(CASTLE_CORNERS.get(color));
    }

    /**
     * Builds the 52 route cells clockwise, starting at Red's Start square,
     * just above the Red castle on the bottom arm.
     */
    private static List<Point> createRoute() {
        List<Point> route = new ArrayList<>();
        addLine(route, 6, 13, 6, 9);   // bottom arm, going up
        addLine(route, 5, 8, 0, 8);    // left arm, going left
        route.add(new Point(0, 7));
        addLine(route, 0, 6, 5, 6);    // left arm, going right
        addLine(route, 6, 5, 6, 0);    // top arm, going up
        route.add(new Point(7, 0));
        addLine(route, 8, 0, 8, 5);    // top arm, going down
        addLine(route, 9, 6, 14, 6);   // right arm, going right
        route.add(new Point(14, 7));
        addLine(route, 14, 8, 9, 8);   // right arm, going left
        addLine(route, 8, 9, 8, 14);   // bottom arm, going down
        route.add(new Point(7, 14));
        route.add(new Point(6, 14));
        return Collections.unmodifiableList(route);
    }

    /**
     * Each home path starts next to the colour's Arrow square. Steps 1-5 are on the arm;
     * step 6, the finish, is the cell of the centre that lies in the colour's triangle.
     */
    private static Map<PlayerColor, List<Point>> createHomePaths() {
        Map<PlayerColor, List<Point>> paths = new EnumMap<>(PlayerColor.class);
        paths.put(PlayerColor.RED, line(7, 13, 7, 8));
        paths.put(PlayerColor.GREEN, line(1, 7, 6, 7));
        paths.put(PlayerColor.YELLOW, line(7, 1, 7, 6));
        paths.put(PlayerColor.BLUE, line(13, 7, 8, 7));
        return paths;
    }

    private static Map<PlayerColor, Point> createCastleCorners() {
        Map<PlayerColor, Point> corners = new EnumMap<>(PlayerColor.class);
        corners.put(PlayerColor.RED, new Point(0, 9));
        corners.put(PlayerColor.GREEN, new Point(0, 0));
        corners.put(PlayerColor.YELLOW, new Point(9, 0));
        corners.put(PlayerColor.BLUE, new Point(9, 9));
        return corners;
    }

    private static List<Point> line(int x1, int y1, int x2, int y2) {
        List<Point> cells = new ArrayList<>();
        addLine(cells, x1, y1, x2, y2);
        return Collections.unmodifiableList(cells);
    }

    /** Adds the cells of a straight horizontal or vertical line, both ends included. */
    private static void addLine(List<Point> cells, int x1, int y1, int x2, int y2) {
        int dx = Integer.signum(x2 - x1);
        int dy = Integer.signum(y2 - y1);
        int x = x1;
        int y = y1;
        cells.add(new Point(x, y));
        while (x != x2 || y != y2) {
            x += dx;
            y += dy;
            cells.add(new Point(x, y));
        }
    }
}
