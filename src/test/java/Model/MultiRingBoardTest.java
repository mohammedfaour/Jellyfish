package Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Tests for the Medium and Hard boards (SRS FR-B-02..06, FR-B-08): {@link MediumBoardBuilder},
 * {@link HardBoardBuilder} and the multi-ring {@link Board}.
 */
class MultiRingBoardTest {

    private static Board medium(long seed) {
        return new MediumBoardBuilder(new Random(seed)).build();
    }

    private static Board hard(long seed) {
        return new HardBoardBuilder(new Random(seed)).build();
    }

    private static long count(Board board, QuestionLevel level) {
        return board.getRoute().stream()
                .filter(s -> s instanceof QuestionSquare q && q.getLevel() == level)
                .count();
    }

    /** @return the route indexes a colour visits from its Start square to its home Arrow square */
    private static List<Integer> path(Board board, PlayerColor color) {
        List<Integer> path = new ArrayList<>();
        for (int p = 0; p <= board.getStepsToArrow(color); p++) {
            path.add(board.getSquareAtProgress(color, p).getIndex());
        }
        return path;
    }

    // ---- Size and special squares (FR-B-02, FR-B-03, FR-B-04) ----

    @Test
    void mediumBoardIsTheEasyRingPlus64OuterSquaresWithItsSpecialSquares() {
        Board board = medium(2026);

        assertEquals(Difficulty.MEDIUM, board.getDifficulty());
        assertEquals(52 + 64, board.getRouteLength());
        assertEquals(2, board.getRingCount());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.START).size());
        assertEquals(8, board.getRouteIndexesOfType(SquareType.ARROW).size());
        assertEquals(8, board.getRouteIndexesOfType(SquareType.PROTECTION).size());
        assertEquals(6, board.getRouteIndexesOfType(SquareType.QUESTION).size());
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(2, count(board, level), level.name());
        }
        assertEquals(2, board.getRouteIndexesOfType(SquareType.SURPRISE).size());
    }

    @Test
    void hardBoardAddsAnother72OuterSquaresWithItsSpecialSquares() {
        Board board = hard(2026);

        assertEquals(Difficulty.HARD, board.getDifficulty());
        assertEquals(52 + 64 + 72, board.getRouteLength());
        assertEquals(3, board.getRingCount());
        assertEquals(4, board.getRouteIndexesOfType(SquareType.START).size());
        assertEquals(12, board.getRouteIndexesOfType(SquareType.ARROW).size());
        assertEquals(12, board.getRouteIndexesOfType(SquareType.PROTECTION).size());
        assertEquals(9, board.getRouteIndexesOfType(SquareType.QUESTION).size());
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(3, count(board, level), level.name());
        }
        assertEquals(3, board.getRouteIndexesOfType(SquareType.SURPRISE).size());
    }

    // ---- Fixed squares (FR-B-05) ----

    @Test
    void startSquaresAreInTheCornersOfTheOutermostRing() {
        Board m = medium(1);
        Board h = hard(1);
        int[] mediumCorners = {52, 68, 84, 100};
        int[] hardCorners = {116, 134, 152, 170};
        for (PlayerColor color : PlayerColor.values()) {
            assertEquals(mediumCorners[color.ordinal()], m.getStartIndex(color), color.name());
            assertEquals(hardCorners[color.ordinal()], h.getStartIndex(color), color.name());
            StartSquare start = assertInstanceOf(StartSquare.class,
                    h.getRouteSquare(h.getStartIndex(color)));
            assertEquals(color, start.getColor());
        }
    }

    @Test
    void arrowsLeadInwardsToTheAgreedSquares() {
        Board m = medium(1);
        Board h = hard(1);
        assertEquals(51, m.getArrowTarget(109));
        assertEquals(12, m.getArrowTarget(61));
        assertEquals(25, m.getArrowTarget(77));
        assertEquals(38, m.getArrowTarget(93));
        assertEquals(115, h.getArrowTarget(186));
        assertEquals(67, h.getArrowTarget(132));
        assertEquals(83, h.getArrowTarget(150));
        assertEquals(99, h.getArrowTarget(168));
        assertEquals(51, h.getArrowTarget(109), "Hard keeps the Medium ring's arrows");
        for (PlayerColor color : PlayerColor.values()) {
            assertEquals(-1, h.getArrowTarget(h.getArrowIndex(color)), "home arrows lead home");
        }
    }

    @Test
    void randomSquaresNeverReplaceStartOrArrowSquares() {
        for (long seed = 0; seed < 50; seed++) {
            for (Board board : List.of(medium(seed), hard(seed))) {
                for (PlayerColor color : PlayerColor.values()) {
                    assertInstanceOf(StartSquare.class, board.getRouteSquare(board.getStartIndex(color)));
                    assertInstanceOf(ArrowSquare.class, board.getRouteSquare(board.getArrowIndex(color)));
                }
                assertEquals(board.getRingCount() * 4,
                        board.getRouteIndexesOfType(SquareType.ARROW).size());
            }
        }
    }

    @Test
    void randomSquaresChangeBetweenGames() {
        Set<List<Integer>> layouts = new HashSet<>();
        for (long seed = 0; seed < 10; seed++) {
            layouts.add(medium(seed).getRouteIndexesOfType(SquareType.QUESTION));
        }
        assertTrue(layouts.size() > 1, "FR-B-06: placed at random for every game");
    }

    // ---- Movement over the rings (FR-B-08, FR-M-02) ----

    @Test
    void piecesGoClockwiseAndTurnInwardsOnlyAtTheirOwnArrows() {
        for (Board board : List.of(medium(3), hard(3))) {
            for (PlayerColor color : PlayerColor.values()) {
                List<Integer> path = path(board, color);
                int inwardTurns = 0;
                for (int i = 0; i + 1 < path.size(); i++) {
                    int from = path.get(i);
                    int to = path.get(i + 1);
                    if (to == board.nextRouteIndex(from)) {
                        continue;
                    }
                    ArrowSquare arrow = assertInstanceOf(ArrowSquare.class, board.getRouteSquare(from),
                            color + " left its ring at " + from);
                    assertEquals(color, arrow.getColor(), "only its own arrow turns a piece");
                    assertEquals(board.getArrowTarget(from), to);
                    inwardTurns++;
                }
                assertEquals(board.getRingCount() - 1, inwardTurns, color + " steps in once per outer ring");
                assertEquals(board.getArrowIndex(color), path.get(path.size() - 1));
            }
        }
    }

    @Test
    void everyColourHasTheSameDistanceToTheFinish() {
        assertEquals(109, medium(1).getStepsToArrow(PlayerColor.RED));
        assertEquals(181, hard(1).getStepsToArrow(PlayerColor.RED));
        for (Board board : List.of(medium(1), hard(1))) {
            for (PlayerColor color : PlayerColor.values()) {
                assertEquals(board.getStepsToArrow(PlayerColor.RED), board.getStepsToArrow(color));
                assertEquals(board.getStepsToArrow(color) + Board.HOME_PATH_LENGTH,
                        board.getFinishProgress(color));
                HomeSquare finish = assertInstanceOf(HomeSquare.class,
                        board.getSquareAtProgress(color, board.getFinishProgress(color)));
                assertTrue(finish.isFinish());
            }
        }
    }

    @Test
    void redOnMediumGoesAroundTheOuterRingThenTheEasyRing() {
        Board board = medium(1);
        assertEquals(52, board.getSquareAtProgress(PlayerColor.RED, 0).getIndex());
        assertEquals(109, board.getSquareAtProgress(PlayerColor.RED, 57).getIndex());
        assertEquals(51, board.getSquareAtProgress(PlayerColor.RED, 58).getIndex());
        assertEquals(0, board.getSquareAtProgress(PlayerColor.RED, 59).getIndex());
        assertEquals(50, board.getSquareAtProgress(PlayerColor.RED, 109).getIndex());
        assertInstanceOf(HomeSquare.class, board.getSquareAtProgress(PlayerColor.RED, 110));
    }

    @Test
    void eachRingWrapsAroundOnItself() {
        Board board = hard(1);
        assertEquals(0, board.nextRouteIndex(51));
        assertEquals(52, board.nextRouteIndex(115));
        assertEquals(116, board.nextRouteIndex(187));
        assertEquals(53, board.nextRouteIndex(52));
    }

    // ---- The model matches the screen layout files of the board view (FR-UI-04) ----

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void everyStepOfEveryColourIsBetweenNeighbouringCellsOnTheScreen(Difficulty difficulty)
            throws IOException {
        Board board = BoardFactory.createBoard(difficulty, new Random(1));
        List<Point> cells = readLayout(difficulty);
        assertEquals(board.getRouteLength(), cells.size(), "layout file and board have the same squares");

        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> path = path(board, color);
            for (int i = 0; i + 1 < path.size(); i++) {
                Point a = cells.get(path.get(i));
                Point b = cells.get(path.get(i + 1));
                // Neighbours share a side or, at the inner corners of the cross, a corner.
                assertEquals(1, Math.max(Math.abs(a.x - b.x), Math.abs(a.y - b.y)),
                        difficulty + " " + color + ": square " + path.get(i) + " at " + a
                                + " and the next square " + path.get(i + 1) + " at " + b
                                + " are not neighbours");
            }
        }
    }

    /** Reads {@code /boards/<difficulty>.txt}: "grid N", then "index column row" lines. */
    private static List<Point> readLayout(Difficulty difficulty) throws IOException {
        String file = "/boards/" + difficulty.name().toLowerCase(Locale.ROOT) + ".txt";
        List<Point> cells = new ArrayList<>();
        try (InputStream in = MultiRingBoardTest.class.getResourceAsStream(file)) {
            assertNotNull(in, file);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length == 3 && !parts[0].startsWith("#")) {
                    assertEquals(cells.size(), Integer.parseInt(parts[0]));
                    cells.add(new Point(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
                }
            }
        }
        return cells;
    }

    // ---- Whole games on the real Medium and Hard boards ----

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void wholeGamesOnTheBoardEndWithACompleteRanking(Difficulty difficulty) {
        List<String> names = List.of("Dana", "Omar", "Lior", "Noa");
        List<PlayerColor> colors = List.of(PlayerColor.values());
        for (int players = 2; players <= 4; players++) {
            for (long seed = 0; seed < 10; seed++) {
                GameConfig config = new GameConfig(difficulty,
                        names.subList(0, players), colors.subList(0, players));
                DiceSet dice = DiceFactory.forDifficulty(difficulty).createDice(new Random(seed));
                Game game = new Game(config, dice, new Random(seed));
                Random choices = new Random(seed * 31 + 7);
                String context = difficulty + ", " + players + " players, seed " + seed;
                assertEquals(difficulty, game.getBoard().getDifficulty());

                int rolls = 0;
                while (!game.isOver()) {
                    if (++rolls > 50_000) {
                        fail("game did not end: " + context);
                    }
                    RollResult roll = game.roll();
                    if (game.getPhase() == Game.Phase.WAITING_FOR_MOVE) {
                        List<Piece> legal = roll.legalMoves();
                        game.move(legal.get(choices.nextInt(legal.size())));
                    }
                    if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {  // FR-S-04
                        List<Piece> targets = game.getSurpriseTargets();
                        game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                    }
                }
                assertTrue(game.getRanking().isComplete(), context);
                assertEquals(players, game.getRanking().getStandings().size(), context);
            }
        }
    }
}
