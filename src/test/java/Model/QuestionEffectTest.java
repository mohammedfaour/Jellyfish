package Model;

import Model.QuestionEffectResult.Limit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Unit tests for {@link QuestionEffect} (SRS FR-Q-06..09) on a board with Question and
 * Surprise squares, and integration tests for {@link Game#applyQuestionEffect}.
 */
class QuestionEffectTest {

    private final Board board = SpecialSquaresTestBoardBuilder.create(2026);
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final MoveService moves = new MoveService(board, List.of(red, green));
    private final QuestionEffect effect = new QuestionEffect(board,
            moves.getDoubleBlockRules(), moves.getCaptureRules());

    private final Piece red0 = red.getPieces().get(0);
    private final Piece green0 = green.getPieces().get(0);
    private final Piece green1 = green.getPieces().get(1);

    /** @return progress at which a piece of this colour stands on a route square, or -1 */
    private int progressAt(PlayerColor color, int routeIndex) {
        int progress = Math.floorMod(routeIndex - board.getStartIndex(color), board.getRouteLength());
        return progress <= board.getStepsToArrow(color) ? progress : -1;
    }

    /** @return a route square of the type where Red has progress >= 5 and Green can stand */
    private int squareOfType(SquareType type) {
        for (int index : board.getRouteIndexesOfType(type)) {
            if (progressAt(PlayerColor.RED, index) >= 5 && progressAt(PlayerColor.GREEN, index) >= 0) {
                return index;
            }
        }
        return fail("no suitable " + type + " square");
    }

    /** Puts a Green Double Block on the square Red reaches at this progress. */
    private void greenBlockAtRedProgress(int redProgress) {
        int greenProgress = progressAt(PlayerColor.GREEN, redProgress);  // Red starts at index 0
        green0.moveTo(greenProgress);
        green1.moveTo(greenProgress);
    }

    // ---- FR-Q-06: forward / back by level ----

    @Test
    void levelsMoveOneTwoOrThreeSteps() {
        assertEquals(1, QuestionEffect.stepsFor(QuestionLevel.EASY));
        assertEquals(2, QuestionEffect.stepsFor(QuestionLevel.MEDIUM));
        assertEquals(3, QuestionEffect.stepsFor(QuestionLevel.HARD));
        assertThrows(IllegalArgumentException.class, () -> QuestionEffect.stepsFor(null));
    }

    @ParameterizedTest
    @EnumSource(QuestionLevel.class)
    void correctAnswerMovesForward(QuestionLevel level) {
        red0.moveTo(10);

        QuestionEffectResult result = effect.apply(red0, level, true);

        int steps = QuestionEffect.stepsFor(level);
        assertEquals(10 + steps, red0.getProgress());
        assertEquals(steps, result.stepsMoved());
        assertEquals(Limit.NONE, result.limit());
        assertTrue(result.moved());
        assertTrue(result.correct());
        assertSame(level, result.level());
    }

    @ParameterizedTest
    @EnumSource(QuestionLevel.class)
    void wrongAnswerMovesBack(QuestionLevel level) {
        red0.moveTo(10);

        QuestionEffectResult result = effect.apply(red0, level, false);

        assertEquals(10 - QuestionEffect.stepsFor(level), red0.getProgress());
        assertEquals(-QuestionEffect.stepsFor(level), result.stepsMoved());
        assertEquals(Limit.NONE, result.limit());
    }

    @Test
    void wrongAnswerOnTheHomePathMovesBackOntoTheRoute() {
        int arrow = board.getStepsToArrow(PlayerColor.RED);
        red0.moveTo(arrow + 1);

        effect.apply(red0, QuestionLevel.MEDIUM, false);

        assertEquals(arrow - 1, red0.getProgress());
        assertFalse(red0.getSquare(board) instanceof HomeSquare);
    }

    // ---- FR-Q-07: going back stops at the owner's Start ----

    @Test
    void goingBackStopsAtTheOwnersStartSquare() {
        red0.moveTo(1);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, false);

        assertEquals(0, red0.getProgress());
        assertFalse(red0.isInCastle(), "never back to the castle");
        assertInstanceOf(StartSquare.class, red0.getSquare(board));
        assertEquals(Limit.STOPPED_AT_START, result.limit());
    }

    @Test
    void pieceOnItsStartSquareStaysThere() {
        red0.moveTo(0);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.EASY, false);

        assertFalse(result.moved());
        assertEquals(Limit.STOPPED_AT_START, result.limit());
    }

    @Test
    void reachingTheStartSquareExactlyIsNotALimit() {
        red0.moveTo(3);

        assertEquals(Limit.NONE, effect.apply(red0, QuestionLevel.HARD, false).limit());
        assertEquals(0, red0.getProgress());
    }

    // ---- FR-Q-08: blocks, finish and protection ----

    @Test
    void forwardEffectStopsBeforeADoubleBlock() {
        red0.moveTo(20);
        greenBlockAtRedProgress(22);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, true);

        assertEquals(21, red0.getProgress());
        assertEquals(Limit.STOPPED_BEFORE_BLOCK, result.limit());
    }

    @Test
    void backwardEffectStopsBeforeADoubleBlock() {
        red0.moveTo(20);
        greenBlockAtRedProgress(18);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, false);

        assertEquals(19, red0.getProgress());
        assertEquals(Limit.STOPPED_BEFORE_BLOCK, result.limit());
    }

    @Test
    void blockRightNextToThePieceMeansNoMove() {
        red0.moveTo(20);
        greenBlockAtRedProgress(21);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.MEDIUM, true);

        assertFalse(result.moved());
        assertEquals(Limit.STOPPED_BEFORE_BLOCK, result.limit());
    }

    @Test
    void forwardEffectThatWouldPassTheFinishDoesNotMove() {
        int finish = board.getFinishProgress(PlayerColor.RED);
        red0.moveTo(finish - 2);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, true);

        assertEquals(finish - 2, red0.getProgress());
        assertEquals(Limit.OVERSHOOT_NO_MOVE, result.limit());
        assertFalse(result.finished());
    }

    @Test
    void forwardEffectMayReachTheFinishExactly() {
        int finish = board.getFinishProgress(PlayerColor.RED);
        red0.moveTo(finish - 3);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, true);

        assertTrue(result.finished());
        assertTrue(red0.isFinished(board));
    }

    @Test
    void noCaptureOnAProtectionSquare() {
        int star = squareOfType(SquareType.PROTECTION);
        green0.moveTo(progressAt(PlayerColor.GREEN, star));
        red0.moveTo(progressAt(PlayerColor.RED, star) - 2);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.MEDIUM, true);

        assertSame(green0.getSquare(board), red0.getSquare(board));
        assertFalse(result.capturedAny());
        assertFalse(green0.isInCastle());
    }

    // ---- FR-Q-09: captures, and no further events ----

    @Test
    void effectMayCaptureALoneOpponentWhereItLands() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) - 3);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.HARD, true);

        assertEquals(List.of(green0), result.captured());
        assertTrue(green0.isInCastle());
    }

    @Test
    void backwardEffectMayCaptureToo() {
        int square = squareOfType(SquareType.REGULAR);
        green0.moveTo(progressAt(PlayerColor.GREEN, square));
        red0.moveTo(progressAt(PlayerColor.RED, square) + 1);

        QuestionEffectResult result = effect.apply(red0, QuestionLevel.EASY, false);

        assertEquals(List.of(green0), result.captured());
    }

    @Test
    void anOpponentOnAQuestionSquareCanBeCaptured() {
        // Question squares are not protected (FR-B-07).
        int question = squareOfType(SquareType.QUESTION);
        green0.moveTo(progressAt(PlayerColor.GREEN, question));
        red0.moveTo(progressAt(PlayerColor.RED, question) - 1);

        assertEquals(List.of(green0), effect.apply(red0, QuestionLevel.EASY, true).captured());
    }

    @Test
    void landingOnAQuestionOrSurpriseSquareTriggersNothingMore() {
        for (SquareType type : List.of(SquareType.QUESTION, SquareType.SURPRISE)) {
            int special = squareOfType(type);
            int target = progressAt(PlayerColor.RED, special);
            red0.moveTo(target - 2);

            QuestionEffectResult result = effect.apply(red0, QuestionLevel.MEDIUM, true);

            assertEquals(target, red0.getProgress(), type + ": the piece stays where it lands");
            assertEquals(type, red0.getSquare(board).getType());
            assertEquals(Limit.NONE, result.limit());
        }
    }

    @Test
    void invalidPiecesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> effect.apply(red0, QuestionLevel.EASY, true), "in the castle");
        red0.moveTo(board.getFinishProgress(PlayerColor.RED));
        assertThrows(IllegalArgumentException.class,
                () -> effect.apply(red0, QuestionLevel.EASY, false), "finished");
        assertThrows(IllegalArgumentException.class, () -> effect.apply(null, QuestionLevel.EASY, true));
        red0.moveTo(10);
        assertThrows(IllegalArgumentException.class, () -> effect.apply(red0, null, true));
        assertThrows(IllegalArgumentException.class,
                () -> new QuestionEffect(board, null, moves.getCaptureRules()));
    }

    // ---- The Game hook used by the question flow ----

    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

    /** Writes down every event it is told about. */
    private static final class RecordingListener implements GameListener {
        final List<String> events = new ArrayList<>();
        QuestionEffectResult lastEffect;

        @Override
        public void diceRolled(Game game, RollResult roll) {
            events.add("roll");
        }

        @Override
        public void pieceMoved(Game game, Player mover, MoveResult result) {
            events.add("move");
        }

        @Override
        public void questionEffectApplied(Game game, QuestionEffectResult result) {
            events.add("question");
            lastEffect = result;
        }

        @Override
        public void gameOver(Game game) {
            events.add("over");
        }
    }

    @Test
    void gameAppliesTheEffectAndTellsItsListenersOnce() {
        Game game = new Game(TWO_PLAYERS, new ScriptedDie(), new Random(2026));
        Piece piece = game.getPlayers().get(0).getPieces().get(0);
        piece.moveTo(10);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        Player current = game.getCurrentPlayer();

        QuestionEffectResult result = game.applyQuestionEffect(piece, QuestionLevel.MEDIUM, true);

        assertEquals(12, piece.getProgress());
        assertEquals(List.of("question"), listener.events, "no roll, move or second event");
        assertSame(result, listener.lastEffect);
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertSame(current, game.getCurrentPlayer(), "the turn order is unchanged");
    }

    @Test
    void finishingThroughAQuestionUpdatesTheRanking() {
        Game game = new Game(TWO_PLAYERS, new ScriptedDie(), new Random(2026));
        Player dana = game.getPlayers().get(0);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        for (int i = 0; i < 3; i++) {
            dana.getPieces().get(i).moveTo(finish);
        }
        Piece last = dana.getPieces().get(3);
        last.moveTo(finish - 1);
        RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        game.applyQuestionEffect(last, QuestionLevel.EASY, true);

        assertSame(dana, game.getWinner());
        assertTrue(game.isOver(), "with two players the game ends (FR-M-13)");
        assertEquals(List.of("question", "over"), listener.events);
        assertThrows(IllegalStateException.class,
                () -> game.applyQuestionEffect(last, QuestionLevel.EASY, true));
    }

    @Test
    void gameRejectsTheEffectWhileAMoveIsPending() {
        Game game = new Game(TWO_PLAYERS, new ScriptedDie(6), new Random(2026));
        Piece piece = game.getPlayers().get(0).getPieces().get(0);
        game.roll();                                              // WAITING_FOR_MOVE

        assertThrows(IllegalStateException.class,
                () -> game.applyQuestionEffect(piece, QuestionLevel.EASY, true));
    }

    @Test
    void gameRejectsPiecesOfAnotherGameAndMissingArguments() {
        Game game = new Game(TWO_PLAYERS, new ScriptedDie(), new Random(2026));

        assertThrows(IllegalArgumentException.class,
                () -> game.applyQuestionEffect(red0, QuestionLevel.EASY, true));
        assertThrows(IllegalArgumentException.class,
                () -> game.applyQuestionEffect(null, QuestionLevel.EASY, true));
    }
}
