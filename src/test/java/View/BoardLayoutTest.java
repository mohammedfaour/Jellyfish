package View;

import Model.Difficulty;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link BoardLayout} and the board layout data files (FR-UI-04, risk R3). */
class BoardLayoutTest {

    @Test
    void layoutFilesHaveTheRouteLengthAndGridSizeOfEachDifficulty() {
        assertLayout(Difficulty.EASY, 15, 52);
        assertLayout(Difficulty.MEDIUM, 17, 52 + 64);
        assertLayout(Difficulty.HARD, 19, 52 + 64 + 72);
    }

    private static void assertLayout(Difficulty difficulty, int grid, int squares) {
        BoardLayout layout = BoardLayout.forDifficulty(difficulty);
        assertEquals(grid, layout.getGridSize(), difficulty + " grid");
        assertEquals(squares, layout.getRouteLength(), difficulty + " squares");
    }

    @Test
    void easyRouteStartsAtRedStartAboveTheRedCastle() {
        BoardLayout easy = BoardLayout.forDifficulty(Difficulty.EASY);

        assertEquals(new Point(6, 13), easy.routeCell(0));
        assertEquals(new Point(1, 6), easy.routeCell(13));   // Green start
        assertEquals(new Point(8, 1), easy.routeCell(26));   // Yellow start
        assertEquals(new Point(13, 8), easy.routeCell(39));  // Blue start
    }

    @Test
    void consecutiveSquaresOfEveryRingAreNeighbours() {
        for (Difficulty difficulty : Difficulty.values()) {
            BoardLayout layout = BoardLayout.forDifficulty(difficulty);
            int[] ringStarts = {0, 52, 116, layout.getRouteLength()};
            for (int r = 0; r + 1 < ringStarts.length && ringStarts[r + 1] <= layout.getRouteLength(); r++) {
                int from = ringStarts[r];
                int to = Math.min(ringStarts[r + 1], layout.getRouteLength());
                for (int i = from; i < to; i++) {
                    Point a = layout.routeCell(i);
                    Point b = layout.routeCell(i + 1 < to ? i + 1 : from); // a ring is closed
                    int distance = Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
                    assertTrue(distance == 1 || (r == 0 && distance <= 2),
                            difficulty + " squares " + i + " and next are not neighbours");
                }
            }
        }
    }

    @Test
    void outerRingsRunAlongTheEdgeOfTheGrid() {
        BoardLayout hard = BoardLayout.forDifficulty(Difficulty.HARD);
        int last = hard.getGridSize() - 1;
        for (int i = 116; i < hard.getRouteLength(); i++) {
            Point p = hard.routeCell(i);
            assertTrue(p.x == 0 || p.y == 0 || p.x == last || p.y == last, "square " + i);
        }
        assertEquals(new Point(0, last), hard.routeCell(116)); // next to the Red castle
    }

    @Test
    void castlesHomePathsAndRoutesNeverShareACell() {
        for (Difficulty difficulty : Difficulty.values()) {
            BoardLayout layout = BoardLayout.forDifficulty(difficulty);
            Set<Point> used = new HashSet<>();
            for (int i = 0; i < layout.getRouteLength(); i++) {
                assertTrue(used.add(layout.routeCell(i)), difficulty + " route square " + i);
            }
            for (PlayerColor color : PlayerColor.values()) {
                for (int step = 1; step <= 5; step++) {
                    assertTrue(used.add(layout.homeCell(color, step)), difficulty + " home " + color);
                }
                Point corner = layout.castleCorner(color);
                for (int x = 0; x < BoardLayout.CASTLE_SIZE; x++) {
                    for (int y = 0; y < BoardLayout.CASTLE_SIZE; y++) {
                        assertTrue(used.add(new Point(corner.x + x, corner.y + y)),
                                difficulty + " castle " + color);
                    }
                }
            }
        }
    }

    @Test
    void biggerBoardsMoveTheEasyBoardInwards() {
        BoardLayout easy = BoardLayout.forDifficulty(Difficulty.EASY);
        BoardLayout hard = BoardLayout.forDifficulty(Difficulty.HARD);

        Point easyStart = easy.routeCell(0);
        assertEquals(new Point(easyStart.x + 2, easyStart.y + 2), hard.routeCell(0));
        assertEquals(new Point(8, 8), hard.centreCorner());
        assertEquals(new Point(2, 11), hard.castleCorner(PlayerColor.RED));
    }

    @Test
    void arrowsPointTowardsTheCentreOfTheBoard() {
        BoardLayout easy = BoardLayout.forDifficulty(Difficulty.EASY);

        assertEquals("↑", easy.arrowTowardsCentre(new Point(7, 14)));  // Red, bottom
        assertEquals("→", easy.arrowTowardsCentre(new Point(0, 7)));   // Green, left
        assertEquals("↓", easy.arrowTowardsCentre(new Point(7, 0)));   // Yellow, top
        assertEquals("←", easy.arrowTowardsCentre(new Point(14, 7)));  // Blue, right
    }

    @Test
    void layoutWithIndexesOutOfOrderIsRejected() {
        String text = "grid 15\n0 0 0\n2 0 1\n";

        assertThrows(IllegalArgumentException.class,
                () -> BoardLayout.parse(new StringReader(text)));
    }

    @Test
    void layoutWithACellOutsideTheGridIsRejected() {
        String text = "grid 15\n0 15 0\n";

        assertThrows(IllegalArgumentException.class,
                () -> BoardLayout.parse(new StringReader(text)));
    }

    @Test
    void layoutThatUsesACellTwiceIsRejected() {
        String text = "grid 15\n0 1 1\n1 1 1\n";

        assertThrows(IllegalArgumentException.class,
                () -> BoardLayout.parse(new StringReader(text)));
    }

    @Test
    void commentsAndEmptyLinesAreIgnored() throws Exception {
        String text = "# a comment\n\ngrid 15\n# squares\n0 3 4\n1 3 5\n";

        BoardLayout layout = BoardLayout.parse(new StringReader(text));

        assertEquals(2, layout.getRouteLength());
        assertEquals(new Point(3, 5), layout.routeCell(1));
    }
}
