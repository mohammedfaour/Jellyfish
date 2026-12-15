package Model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Integration tests of the Surprise events through {@link Game} (SRS FR-S-01..09) on a real
 * Medium board. The dice and the event deck are scripted, and the deck counts its draws, so
 * every test knows exactly which event happens and how many events were drawn.
 */
class SurpriseGameTest {

    private static final long BOARD_SEED = 2026;
    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.MEDIUM,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

    private final AtomicInteger draws = new AtomicInteger();

    /**
     * A Medium game with the regular die only (so a move is exactly the die value), the given
     * die values and the given event percents, drawn in order.
     */
    private Game game(int[] rolls, QuestionBank bank, int... percents) {
        Game game = new Game(TWO_PLAYERS, new DiceSet(new ScriptedDie(rolls), null),
                new Random(BOARD_SEED), bank);
        game.setSurpriseDeck(new SurpriseDeck(() -> percents[draws.getAndIncrement()]));
        return game;
    }

    private Game game(int[] rolls, int... percents) {
        return game(rolls, null, percents);
    }

    private static Player dana(Game game) {
        return game.getPlayers().get(0);
    }

    private static Player omar(Game game) {
        return game.getPlayers().get(1);
    }

    /** @return the first Red progress of at least {@code min} whose square has the type */
    private static int redProgressOf(Game game, SquareType type, int min) {
        Board board = game.getBoard();
        for (int p = min; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            if (board.getSquareAtProgress(PlayerColor.RED, p).getType() == type) {
                return p;
            }
        }
        return fail("no " + type + " square for Red from progress " + min);
    }

    /** Puts Dana's first piece {@code steps} before the first Surprise square and returns it. */
    private static Piece beforeSurprise(Game game, int steps) {
        int surprise = redProgressOf(game, SquareType.SURPRISE, 8);
        Piece piece = dana(game).getPieces().get(0);
        piece.moveTo(surprise - steps);
        return piece;
    }

    /** Writes down the order of the observer events. */
    private static final class Recorder implements GameListener {
        final List<String> events = new ArrayList<>();
        SurpriseResult surprise;

        @Override
        public void pieceMoved(Game game, Player mover, MoveResult result) {
            events.add("move");
        }

        @Override
        public void surpriseEventApplied(Game game, SurpriseResult result) {
            events.add("surprise " + result.event());
            surprise = result;
        }

        @Override
        public void gameOver(Game game) {
            events.add("over");
        }
    }

    // ---- FR-S-01, FR-S-02, FR-S-09: trigger and report ----

    @Test
    void landingOnASurpriseSquareDrawsOneEventAndReportsItAfterTheMove() {
        Game game = game(new int[] {3}, 45);                   // 45 -> event 4, back three
        Piece piece = beforeSurprise(game, 3);
        int surprise = piece.getProgress() + 3;
        Recorder recorder = new Recorder();
        game.addListener(recorder);

        game.roll();
        game.move(piece);

        assertAll("one event drawn, applied and reported after the move",
                () -> assertEquals(1, draws.get()),
                () -> assertEquals(List.of("move", "surprise BACK_THREE"), recorder.events),
                () -> assertEquals(surprise - 3, piece.getProgress(),
                        "the board shows the event's result"),
                () -> assertEquals(SurpriseEvent.BACK_THREE, recorder.surprise.event()),
                () -> assertSame(omar(game), game.getCurrentPlayer()),
                () -> assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase()));
    }

    @Test
    void passingOverASurpriseSquareDrawsNoEvent() {
        Game game = game(new int[] {4}, 45);
        Piece piece = beforeSurprise(game, 2);

        game.roll();
        game.move(piece);

        assertEquals(0, draws.get());
    }

    // ---- FR-S-03: event 1 and the ranking ----

    @Test
    void goToFinishWithTheLastPieceRanksThePlayerAndEndsTheGame() {
        Game game = game(new int[] {3}, 5);                    // 5 -> event 1
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        for (int i = 1; i < 4; i++) {
            dana(game).getPieces().get(i).moveTo(finish);
        }
        Piece last = beforeSurprise(game, 3);
        Recorder recorder = new Recorder();
        game.addListener(recorder);

        game.roll();
        game.move(last);

        assertAll("the last piece finishes and the game ends",
                () -> assertTrue(last.isFinished(game.getBoard())),
                () -> assertTrue(game.isOver()),
                () -> assertSame(dana(game), game.getWinner()),
                () -> assertEquals(List.of("move", "surprise GO_TO_FINISH", "over"),
                        recorder.events));
    }

    // ---- FR-S-05: event 3 ----

    @Test
    void backToCastleSendsThePieceHomeAndThenTheTurnPasses() {
        Game game = game(new int[] {3}, 25);                   // 25 -> event 3
        Piece piece = beforeSurprise(game, 3);

        game.roll();
        game.move(piece);

        assertTrue(piece.isInCastle());
        assertSame(omar(game), game.getCurrentPlayer());
    }

    // ---- FR-S-04 (Ludo V2): event 2 ----

    @Test
    void moveOpponentBackWaitsForTheChoiceAndRejectsEverythingElse() {
        Game game = game(new int[] {3, 4}, 15);                // 15 -> event 2, then die 4
        Piece piece = beforeSurprise(game, 3);
        Piece target = omar(game).getPieces().get(0);
        target.moveTo(20);
        Recorder recorder = new Recorder();
        game.addListener(recorder);

        game.roll();
        game.move(piece);

        assertEquals(Game.Phase.WAITING_FOR_SURPRISE_TARGET, game.getPhase());
        assertEquals(List.of(target), game.getSurpriseTargets());
        assertSame(dana(game), game.getCurrentPlayer(), "the player who landed chooses");
        assertEquals(List.of("move"), recorder.events, "reported after the choice");
        assertThrows(IllegalStateException.class, game::roll);
        assertThrows(IllegalArgumentException.class, () -> game.chooseSurpriseTarget(piece));
        assertEquals(Game.Phase.WAITING_FOR_SURPRISE_TARGET, game.getPhase(), "nothing changed");

        SurpriseResult result = game.chooseSurpriseTarget(target);

        assertAll("after the choice",
                () -> assertEquals(18, target.getProgress(), "die 4: back 2 steps"),
                () -> assertEquals(4, result.dieRoll()),
                () -> assertSame(target, result.movedPiece()),
                () -> assertEquals(List.of("move", "surprise MOVE_OPPONENT_BACK"),
                        recorder.events),
                () -> assertSame(omar(game), game.getCurrentPlayer()),
                () -> assertTrue(game.getSurpriseTargets().isEmpty()));
    }

    @Test
    void moveOpponentBackWithoutEligiblePiecesHasNoEffect() {
        Game game = game(new int[] {3}, 15);
        Piece piece = beforeSurprise(game, 3);
        Recorder recorder = new Recorder();
        game.addListener(recorder);

        game.roll();
        game.move(piece);

        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertNull(recorder.surprise.movedPiece());
        assertSame(omar(game), game.getCurrentPlayer());
    }

    // ---- FR-S-07: event 5 ----

    @Test
    void loseNextTurnLetsTheOtherPlayerPlayTwice() {
        Game game = game(new int[] {3, 1, 1, 1}, 65);          // 65 -> event 5
        Piece piece = beforeSurprise(game, 3);

        game.roll();
        game.move(piece);
        assertSame(omar(game), game.getCurrentPlayer());
        game.roll();                                           // Omar: 1, nothing can move

        assertSame(omar(game), game.getCurrentPlayer(), "Dana loses this turn");
        game.roll();
        assertSame(dana(game), game.getCurrentPlayer(), "only once");
    }

    @Test
    void loseNextTurnAfterASixLosesOnlyTheExtraRoll() {
        Game game = game(new int[] {6, 1}, 65);
        Piece piece = beforeSurprise(game, 6);

        game.roll();
        game.move(piece);
        assertSame(omar(game), game.getCurrentPlayer(), "the extra roll is lost");
        game.roll();

        assertSame(dana(game), game.getCurrentPlayer(), "no second penalty");
    }

    // ---- FR-S-08: event 6 ----

    @Test
    void specialRollUsesUltraBoostAndGivesTheStrategyBack() {
        Game game = game(new int[] {3, 2}, 95);                // 95 -> event 6
        game.setSpecialRollDie(new ScriptedDie(4));
        Piece piece = beforeSurprise(game, 3);
        int surprise = piece.getProgress() + 3;

        game.roll();
        game.move(piece);
        assertTrue(game.isSpecialRollPending());
        assertSame(dana(game), game.getCurrentPlayer(), "the same player rolls now");

        RollResult special = game.roll();
        assertEquals(4, special.multiplierValue());
        assertInstanceOf(MultiplierMovement.class, game.getMovementStrategy());
        assertTrue(game.isSpecialMovePending());
        assertEquals(6, game.stepsFor(piece), "2 x (4 - 1)");

        game.move(piece);
        assertEquals(surprise + 6, piece.getProgress());
        assertInstanceOf(RegularMovement.class, game.getMovementStrategy(), "restored");
        assertFalse(game.isSpecialMovePending());
        assertSame(omar(game), game.getCurrentPlayer(), "the turn goes on as after the 3");
        assertEquals(1, draws.get());
    }

    @Test
    void specialRollWithoutALegalMoveGivesTheStrategyBackAndPassesTheTurn() {
        Game game = game(new int[] {3, 3}, 95);
        game.setSpecialRollDie(new ScriptedDie(1));            // 3 x 0 = 0 steps, no 6
        Piece piece = beforeSurprise(game, 3);

        game.roll();
        game.move(piece);
        RollResult special = game.roll();

        assertTrue(special.legalMoves().isEmpty());
        assertEquals(TurnManager.Outcome.TURN_PASSED, special.outcome());
        assertInstanceOf(RegularMovement.class, game.getMovementStrategy());
        assertFalse(game.isSpecialRollPending());
        assertSame(omar(game), game.getCurrentPlayer());
    }

    @Test
    void aSixOnTheSpecialRollGivesNoFurtherRoll() {
        Game game = game(new int[] {3, 6}, 95);
        game.setSpecialRollDie(new ScriptedDie(2));            // 6 x 1 = 6 steps
        Piece piece = beforeSurprise(game, 3);

        game.roll();
        game.move(piece);
        game.roll();
        game.move(piece);

        assertSame(omar(game), game.getCurrentPlayer());
    }

    @Test
    void theSpecialRollIsNotCountedForThreeSixesAndKeepsTheEarlierExtraRoll() {
        // A 6 starts the event, the special roll is a 6, then two more sixes: only the
        // fourth roll (the third counted six) is cancelled.
        Game game = game(new int[] {6, 6, 6, 6}, 95);
        game.setSpecialRollDie(new ScriptedDie(2));
        Piece piece = beforeSurprise(game, 6);

        game.roll();
        game.move(piece);
        game.roll();
        game.move(piece);
        assertSame(dana(game), game.getCurrentPlayer(), "the extra roll of the first 6");

        RollResult secondCounted = game.roll();
        assertNotEquals(TurnManager.Outcome.TURN_FORFEITED, secondCounted.outcome());
    }

    // ---- FR-S-09, FR-Q-09: no chain of events ----

    @Test
    void theSpecialMoveStartsNoQuestionAndNoSurprise() {
        Game probe = game(new int[] {}, 0);
        int surprise = redProgressOf(probe, SquareType.SURPRISE, 8);
        int[] move = specialMoveOntoASpecialSquare(probe, surprise);
        draws.set(0);
        QuestionBank bank = new QuestionBank(QuestionBankTest.questions(10), new Random(1));
        Game game = game(new int[] {3, move[0]}, bank, 95);
        game.setSpecialRollDie(new ScriptedDie(move[1]));
        Piece piece = dana(game).getPieces().get(0);
        piece.moveTo(surprise - 3);

        game.roll();
        game.move(piece);
        game.roll();
        game.move(piece);

        assertEquals(1, draws.get(), "no second Surprise event");
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase(), "no question either");
        assertNotEquals(SquareType.REGULAR, piece.getSquare(game.getBoard()).getType());
    }

    @Test
    void aQuestionEffectEndingOnASurpriseSquareStartsNoEvent() {
        Game game = game(new int[] {}, 45);
        Piece piece = beforeSurprise(game, 1);

        game.applyQuestionEffect(piece, QuestionLevel.EASY, true);

        assertInstanceOf(SurpriseSquare.class, piece.getSquare(game.getBoard()));
        assertEquals(0, draws.get());
    }

    /**
     * @return {regular, N} such that regular x (N - 1) moves Red from the Surprise square at
     *         {@code surprise} onto the next Question or Surprise square
     */
    private static int[] specialMoveOntoASpecialSquare(Game game, int surprise) {
        Board board = game.getBoard();
        for (int p = surprise + 1; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            SquareType type = board.getSquareAtProgress(PlayerColor.RED, p).getType();
            if (type != SquareType.QUESTION && type != SquareType.SURPRISE) {
                continue;
            }
            int distance = p - surprise;
            for (int regular = 1; regular <= 6; regular++) {
                if (distance % regular == 0 && distance / regular + 1 <= 6) {
                    return new int[] {regular, distance / regular + 1};
                }
            }
        }
        return fail("no special square reachable by a special roll from " + surprise);
    }
}
