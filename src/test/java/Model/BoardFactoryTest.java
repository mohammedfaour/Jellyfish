package Model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link BoardFactory} and {@link Board} (SRS FR-B-01, FR-B-04..08, FR-M-02). */
class BoardFactoryTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));

    @Test
    void easyRouteHas52SquaresNumberedInOrder() {
        assertEquals(Difficulty.EASY, board.getDifficulty());
        assertEquals(52, board.getRouteLength());
        for (int i = 0; i < 52; i++) {
            assertEquals(i, board.getRouteSquare(i).getIndex());
        }
    }

    @Test
    void easyBoardHasTheRequiredSquareCounts() {
        assertEquals(4, board.getRouteIndexesOfType(SquareType.START).size());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.ARROW).size());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.PROTECTION).size());
        assertEquals(0, board.getRouteIndexesOfType(SquareType.QUESTION).size());
        assertEquals(0, board.getRouteIndexesOfType(SquareType.SURPRISE).size());
        assertEquals(40, board.getRouteIndexesOfType(SquareType.REGULAR).size());
    }

    @Test
    void startSquaresAreFixedAndBelongToTheRightColour() {
        assertEquals(0, board.getStartIndex(PlayerColor.RED));
        assertEquals(13, board.getStartIndex(PlayerColor.GREEN));
        assertEquals(26, board.getStartIndex(PlayerColor.YELLOW));
        assertEquals(39, board.getStartIndex(PlayerColor.BLUE));
        for (PlayerColor color : PlayerColor.values()) {
            Square square = board.getRouteSquare(board.getStartIndex(color));
            StartSquare start = assertInstanceOf(StartSquare.class, square);
            assertEquals(color, start.getColor());
        }
    }

    @Test
    void arrowSquaresAreFixedTwoSquaresBeforeTheirStart() {
        assertEquals(50, board.getArrowIndex(PlayerColor.RED));
        assertEquals(11, board.getArrowIndex(PlayerColor.GREEN));
        assertEquals(24, board.getArrowIndex(PlayerColor.YELLOW));
        assertEquals(37, board.getArrowIndex(PlayerColor.BLUE));
        for (PlayerColor color : PlayerColor.values()) {
            Square square = board.getRouteSquare(board.getArrowIndex(color));
            ArrowSquare arrow = assertInstanceOf(ArrowSquare.class, square);
            assertTrue(arrow.redirects(color));
        }
    }

    @Test
    void protectionSquaresNeverReplaceStartOrArrowSquares() {
        for (long seed = 0; seed < 200; seed++) {
            Board b = BoardFactory.createEasy(new Random(seed));
            List<Integer> protection = b.getRouteIndexesOfType(SquareType.PROTECTION);
            assertEquals(4, protection.size(), "seed " + seed);
            for (PlayerColor color : PlayerColor.values()) {
                assertFalse(protection.contains(b.getStartIndex(color)), "seed " + seed);
                assertFalse(protection.contains(b.getArrowIndex(color)), "seed " + seed);
            }
        }
    }

    @Test
    void protectionSquaresChangeBetweenGames() {
        Set<List<Integer>> layouts = new HashSet<>();
        for (long seed = 0; seed < 20; seed++) {
            layouts.add(BoardFactory.createEasy(new Random(seed))
                    .getRouteIndexesOfType(SquareType.PROTECTION));
        }
        assertTrue(layouts.size() > 1, "protection squares should be random");
    }

    @Test
    void sameSeedGivesTheSameBoard() {
        Board again = BoardFactory.createEasy(new Random(2026));
        assertEquals(board.getRouteIndexesOfType(SquareType.PROTECTION),
                again.getRouteIndexesOfType(SquareType.PROTECTION));
    }

    @Test
    void eachColourHasSixHomeSquaresEndingWithTheFinish() {
        for (PlayerColor color : PlayerColor.values()) {
            List<HomeSquare> path = board.getHomePath(color);
            assertEquals(6, path.size());
            for (int i = 0; i < 6; i++) {
                assertEquals(i + 1, path.get(i).getIndex());
                assertEquals(color, path.get(i).getColor());
            }
            assertTrue(path.get(5).isFinish());
        }
    }

    @Test
    void routeWrapsClockwiseFromTheLastSquareToTheFirst() {
        assertEquals(1, board.nextRouteIndex(0));
        assertEquals(0, board.nextRouteIndex(51));
        assertThrows(IndexOutOfBoundsException.class, () -> board.nextRouteIndex(52));
    }

    @Test
    void progressFollowsTheColourRouteThenItsHomePath() {
        // Green starts at 13, reaches its arrow (11) after 50 steps, then 6 home squares.
        assertEquals(50, board.getStepsToArrow(PlayerColor.GREEN));
        assertEquals(56, board.getFinishProgress(PlayerColor.GREEN));
        assertEquals(13, board.getSquareAtProgress(PlayerColor.GREEN, 0).getIndex());
        assertEquals(0, board.getSquareAtProgress(PlayerColor.GREEN, 39).getIndex()); // wraps past 51
        assertInstanceOf(ArrowSquare.class, board.getSquareAtProgress(PlayerColor.GREEN, 50));

        HomeSquare firstHome = assertInstanceOf(HomeSquare.class,
                board.getSquareAtProgress(PlayerColor.GREEN, 51));
        assertEquals(1, firstHome.getIndex());
        assertEquals(PlayerColor.GREEN, firstHome.getColor());

        HomeSquare finish = assertInstanceOf(HomeSquare.class,
                board.getSquareAtProgress(PlayerColor.GREEN, 56));
        assertTrue(finish.isFinish());
    }

    @Test
    void progressOutsideTheRouteIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> board.getSquareAtProgress(PlayerColor.RED, -1));
        assertThrows(IllegalArgumentException.class,
                () -> board.getSquareAtProgress(PlayerColor.RED, 57));
    }

    @Test
    void otherColoursPassAnArrowThatIsNotTheirs() {
        // Red passes Green's arrow (11) as an ordinary step on its route.
        Square square = board.getSquareAtProgress(PlayerColor.RED, 11);
        ArrowSquare arrow = assertInstanceOf(ArrowSquare.class, square);
        assertFalse(arrow.redirects(PlayerColor.RED));
        assertNotEquals(board.getArrowIndex(PlayerColor.RED), square.getIndex());
    }

    @Test
    void boardCannotBeChangedFromOutside() {
        assertThrows(UnsupportedOperationException.class,
                () -> board.getRoute().set(0, new RegularSquare(0)));
        assertThrows(UnsupportedOperationException.class,
                () -> board.getHomePath(PlayerColor.RED).clear());
    }

    @Test
    void factoryBuildsTheBoardOfEveryDifficulty() {
        for (Difficulty difficulty : Difficulty.values()) {
            assertEquals(difficulty,
                    BoardFactory.createBoard(difficulty, new Random(1)).getDifficulty());
        }
        assertEquals(52, BoardFactory.createBoard(Difficulty.EASY, new Random(1)).getRouteLength());
        assertEquals(116, BoardFactory.createBoard(Difficulty.MEDIUM, new Random(1)).getRouteLength());
        assertEquals(188, BoardFactory.createBoard(Difficulty.HARD, new Random(1)).getRouteLength());
        assertThrows(IllegalArgumentException.class,
                () -> BoardFactory.createBoard(null, new Random(1)));
        assertThrows(IllegalArgumentException.class, () -> BoardFactory.createEasy(null));
    }
}
