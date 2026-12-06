package Model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link BoardBuilder} (Template Method) and {@link EasyBoardBuilder} (SRS FR-B-04, FR-B-06). */
class BoardBuilderTest {

    /**
     * Test-only builder: the Easy route and fixed squares, plus Question and Surprise squares,
     * so the random placement can be tested before the Medium and Hard builders exist.
     */
    private static class BuilderWithAllSquareTypes extends BoardBuilder {
        private final int protection;
        private final int questionsPerLevel;
        private final int surprises;

        BuilderWithAllSquareTypes(Random random, int protection, int questionsPerLevel, int surprises) {
            super(random);
            this.protection = protection;
            this.questionsPerLevel = questionsPerLevel;
            this.surprises = surprises;
        }

        @Override
        protected Difficulty difficulty() {
            return Difficulty.MEDIUM;
        }

        @Override
        protected int routeLength() {
            return 52;
        }

        @Override
        protected void placeStartAndArrowSquares() {
            PlayerColor[] colors = PlayerColor.values();
            for (int i = 0; i < colors.length; i++) {
                placeStart(colors[i], i * 13);
                placeArrow(colors[i], Math.floorMod(i * 13 - 2, 52));
            }
        }

        @Override
        protected int protectionCount() {
            return protection;
        }

        @Override
        protected int questionCountPerLevel() {
            return questionsPerLevel;
        }

        @Override
        protected int surpriseCount() {
            return surprises;
        }
    }

    private static List<String> layout(Board board) {
        return board.getRoute().stream().map(Square::toString).toList();
    }

    private static long countQuestions(Board board, QuestionLevel level) {
        return board.getRoute().stream()
                .filter(s -> s instanceof QuestionSquare q && q.getLevel() == level)
                .count();
    }

    @Test
    void buildIsAFinalTemplateMethodOfAnAbstractClass() throws NoSuchMethodException {
        assertTrue(Modifier.isAbstract(BoardBuilder.class.getModifiers()));
        assertTrue(Modifier.isFinal(BoardBuilder.class.getMethod("build").getModifiers()),
                "subclasses must not change the order of the steps");
    }

    @Test
    void easyBuilderMakesTheEasyBoard() {
        Board board = new EasyBoardBuilder(new Random(2026)).build();

        assertEquals(Difficulty.EASY, board.getDifficulty());
        assertEquals(EasyBoardBuilder.ROUTE_LENGTH, board.getRouteLength());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.START).size());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.ARROW).size());
        assertEquals(EasyBoardBuilder.PROTECTION_COUNT,
                board.getRouteIndexesOfType(SquareType.PROTECTION).size());
        assertEquals(0, board.getRouteIndexesOfType(SquareType.QUESTION).size());
        assertEquals(0, board.getRouteIndexesOfType(SquareType.SURPRISE).size());
    }

    @Test
    void factoryBuildsEasyBoardsWithTheEasyBuilder() {
        assertEquals(layout(new EasyBoardBuilder(new Random(7)).build()),
                layout(BoardFactory.createBoard(Difficulty.EASY, new Random(7))));
    }

    @Test
    void randomSquaresGetTheCountsTheBuilderAsksFor() {
        Board board = new BuilderWithAllSquareTypes(new Random(1), 8, 2, 2).build();

        assertEquals(8, board.getRouteIndexesOfType(SquareType.PROTECTION).size());
        assertEquals(6, board.getRouteIndexesOfType(SquareType.QUESTION).size());
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(2, countQuestions(board, level), level + " questions");
        }
        assertEquals(2, board.getRouteIndexesOfType(SquareType.SURPRISE).size());
        assertEquals(52 - 4 - 4 - 8 - 6 - 2, board.getRouteIndexesOfType(SquareType.REGULAR).size());
    }

    @Test
    void randomSquaresNeverReplaceStartOrArrowSquares() {
        for (long seed = 0; seed < 100; seed++) {
            Board board = new BuilderWithAllSquareTypes(new Random(seed), 8, 2, 2).build();
            for (PlayerColor color : PlayerColor.values()) {
                assertInstanceOf(StartSquare.class, board.getRouteSquare(board.getStartIndex(color)));
                assertInstanceOf(ArrowSquare.class, board.getRouteSquare(board.getArrowIndex(color)));
            }
        }
    }

    @Test
    void randomSquaresMoveBetweenGames() {
        Set<List<Integer>> questionLayouts = new HashSet<>();
        Set<List<Integer>> surpriseLayouts = new HashSet<>();
        for (long seed = 0; seed < 10; seed++) {
            Board board = new BuilderWithAllSquareTypes(new Random(seed), 8, 2, 2).build();
            questionLayouts.add(board.getRouteIndexesOfType(SquareType.QUESTION));
            surpriseLayouts.add(board.getRouteIndexesOfType(SquareType.SURPRISE));
        }
        assertTrue(questionLayouts.size() > 1, "Question squares should not always be in the same place");
        assertTrue(surpriseLayouts.size() > 1, "Surprise squares should not always be in the same place");
    }

    @Test
    void sameSeedGivesTheSameBoardAndEachBuildIsNew() {
        BoardBuilder builder = new BuilderWithAllSquareTypes(new Random(5), 8, 2, 2);
        Board first = builder.build();

        assertEquals(layout(first), layout(new BuilderWithAllSquareTypes(new Random(5), 8, 2, 2).build()));
        assertNotEquals(first, builder.build(), "a second build makes a new board");
    }

    @Test
    void tooManyRandomSquaresAreRejected() {
        // 52 squares - 8 fixed = 44 free; 40 + 3 * 2 + 0 = 46 do not fit.
        assertThrows(IllegalStateException.class,
                () -> new BuilderWithAllSquareTypes(new Random(1), 40, 2, 0).build());
    }

    @Test
    void twoFixedSquaresOnTheSameIndexAreRejected() {
        BoardBuilder clash = new BuilderWithAllSquareTypes(new Random(1), 4, 0, 0) {
            @Override
            protected void placeStartAndArrowSquares() {
                placeStart(PlayerColor.RED, 0);
                placeArrow(PlayerColor.RED, 0);
            }
        };
        assertThrows(IllegalStateException.class, clash::build);
    }

    @Test
    void ringsThatDoNotAddUpToTheRouteAreRejected() {
        BoardBuilder wrongRings = new BuilderWithAllSquareTypes(new Random(1), 4, 0, 0) {
            @Override
            protected List<Integer> ringLengths() {
                return List.of(40, 10);
            }
        };
        assertThrows(IllegalStateException.class, wrongRings::build);
    }

    @Test
    void aColourThatCannotReachItsHomeArrowIsRejected() {
        BoardBuilder noWayHome = new BuilderWithAllSquareTypes(new Random(1), 4, 0, 0) {
            @Override
            protected List<Integer> ringLengths() {
                return List.of(26, 26);
            }

            @Override
            protected void placeStartAndArrowSquares() {
                // Every Start square is on the outer ring (26-51), but there is no arrow
                // leading inwards, while the home arrows are on the inner ring (0-25).
                PlayerColor[] colors = PlayerColor.values();
                for (int i = 0; i < colors.length; i++) {
                    placeStart(colors[i], 26 + i * 6);
                    placeArrow(colors[i], i * 6);
                }
            }
        };
        assertThrows(IllegalStateException.class, noWayHome::build);
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EasyBoardBuilder(null));
    }
}
