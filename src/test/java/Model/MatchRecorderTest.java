package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Tests of the Advanced Match Report (bonus, Exercise 7): {@link MatchRecorder} counts what each
 * player does in one match, exactly once, and the finished report never changes. Positions are
 * set up by hand and the dice are scripted, so every number is known in advance. Red is Dana,
 * Green is Omar.
 */
class MatchRecorderTest {

    private static final List<String> NAMES = List.of("Dana", "Omar");
    private static final List<PlayerColor> COLORS = List.of(PlayerColor.RED, PlayerColor.GREEN);

    /** An Easy game: a move is exactly the die value. */
    private static Game easy(int... rolls) {
        return new Game(new GameConfig(Difficulty.EASY, NAMES, COLORS), new DiceSet(new ScriptedDie(rolls), null),
                new Random(2026));
    }

    /**
     * A Medium board (it has Question and Surprise squares) with the regular die only, so a move
     * is exactly the die value, as in {@code SurpriseGameTest}; the events are drawn in order.
     */
    private static Game medium(int[] rolls, QuestionBank bank, int... percents) {
        Game game = new Game(new GameConfig(Difficulty.MEDIUM, NAMES, COLORS), new DiceSet(new ScriptedDie(rolls), null),
                new Random(2026), bank);
        int[] next = {0};
        game.setSurpriseDeck(new SurpriseDeck(() -> percents[next[0]++]));
        return game;
    }

    /** One question per level; the first option is right. */
    private static QuestionBank bank() {
        List<Question> questions = List.of(
                new Question("Easy?", List.of("a", "b", "c", "d"), 0, QuestionLevel.EASY),
                new Question("Medium?", List.of("a", "b", "c", "d"), 0, QuestionLevel.MEDIUM),
                new Question("Hard?", List.of("a", "b", "c", "d"), 0, QuestionLevel.HARD));
        return new QuestionBank(questions, new Random(1));
    }

    private static Player dana(Game game) {
        return game.getPlayers().get(0);
    }

    private static Player omar(Game game) {
        return game.getPlayers().get(1);
    }

    private static Piece red(Game game, int number) {
        return dana(game).getPieces().get(number);
    }

    private static Piece green(Game game, int number) {
        return omar(game).getPieces().get(number);
    }

    private static PlayerMatchStats stats(MatchReport report, String name) {
        for (PlayerMatchStats player : report.players()) {
            if (player.name().equals(name)) {
                return player;
            }
        }
        return fail("no player " + name);
    }

    /** @return the first red progress of at least {@code min} whose square has the type */
    private static int redProgressOf(Game game, SquareType type, int min) {
        Board board = game.getBoard();
        for (int p = min; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            if (board.getSquareAtProgress(PlayerColor.RED, p).getType() == type) {
                return p;
            }
        }
        return fail("no " + type + " square for red from progress " + min);
    }

    /** @return the green progress of the square red reaches at progress {@code redProgress} */
    private static int greenAt(Game game, int redProgress) {
        Board board = game.getBoard();
        Square square = board.getSquareAtProgress(PlayerColor.RED, redProgress);
        for (int g = 0; g <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, g) == square) {
                return g;
            }
        }
        return fail("green never stands on red progress " + redProgress);
    }

    @Test
    @DisplayName("MR-01 A capture counts once for the capturer and once for the captured player")
    void aCaptureIsCountedForBothPlayers() {
        Game game = easy(3);
        MatchRecorder recorder = MatchRecorder.observe(game);
        red(game, 0).moveTo(15);
        green(game, 0).moveTo(greenAt(game, 18));
        game.roll();
        game.move(red(game, 0));
        assertTrue(green(game, 0).isInCastle(), "captured");
        MatchReport report = recorder.report(0);
        assertEquals(1, stats(report, "Dana").captures());
        assertEquals(0, stats(report, "Dana").timesCaptured());
        assertEquals(0, stats(report, "Omar").captures());
        assertEquals(1, stats(report, "Omar").timesCaptured());
        assertEquals(1, report.captureTotal());
    }

    @Test
    @DisplayName("MR-02 Right and wrong answers are counted for the player who answered; accuracy 50%")
    void answersAreCountedForThePlayerWhoAnswered() {
        // Dana moves 2 onto a Question square and answers right; Omar rolls 1 (no move);
        // Dana moves 2 onto another Question square and answers wrong.
        Game game = medium(new int[] {2, 1, 2}, bank());
        MatchRecorder recorder = MatchRecorder.observe(game);
        int first = redProgressOf(game, SquareType.QUESTION, 5);
        red(game, 0).moveTo(first - 2);
        game.roll();
        game.move(red(game, 0));
        assertEquals(Game.Phase.WAITING_FOR_ANSWER, game.getPhase());
        assertTrue(game.answerQuestion(0).correct());
        game.roll();                                          // Omar: all in the castle
        int second = redProgressOf(game, SquareType.QUESTION, red(game, 0).getProgress() + 3);
        red(game, 0).moveTo(second - 2);
        game.roll();
        game.move(red(game, 0));
        assertFalse(game.answerQuestion(1).correct());

        PlayerMatchStats dana = stats(recorder.report(0), "Dana");
        assertEquals(1, dana.rightAnswers());
        assertEquals(1, dana.wrongAnswers());
        assertEquals(2, dana.questionsAnswered());
        assertEquals(OptionalInt.of(50), dana.accuracyPercent());
        assertEquals("50%", dana.accuracyText());
        PlayerMatchStats omar = stats(recorder.report(0), "Omar");
        assertEquals(0, omar.questionsAnswered());
        assertEquals(OptionalInt.empty(), omar.accuracyPercent());
        assertEquals("N/A", omar.accuracyText(), "no question answered");
    }

    @Test
    @DisplayName("MR-03 Accuracy is rounded to a whole percent: 2 of 3 is 67%, 1 of 3 is 33%")
    void accuracyIsRounded() {
        PlayerMatchStats twoOfThree = new PlayerMatchStats("A", PlayerColor.RED, PlayerType.HUMAN, 1, 4,
                0, 0, 2, 1, 5, 1, 0, Map.of());
        assertEquals("67%", twoOfThree.accuracyText());
        PlayerMatchStats oneOfThree = new PlayerMatchStats("B", PlayerColor.GREEN, PlayerType.HUMAN, 2, 0,
                0, 0, 1, 2, 5, 1, 0, Map.of());
        assertEquals("33%", oneOfThree.accuracyText());
        PlayerMatchStats none = new PlayerMatchStats("C", PlayerColor.BLUE, PlayerType.HUMAN, 2, 0,
                0, 0, 0, 3, 5, 1, 0, Map.of());
        assertEquals("0%", none.accuracyText(), "answered, but never right: 0%, not N/A");
    }

    @Test
    @DisplayName("MR-04 Turns: extra rolls after a 6 are the same turn; three sixes end the turn; sixes are counted")
    void turnsAndSixesAreCounted() {
        // Dana: 6 (comes out), 2 -> one turn. Omar: 3, no move. Dana: 6, 6, 6 -> forfeited, one turn.
        // Omar: 1, no move.
        Game game = easy(6, 2, 3, 6, 6, 6, 1);
        MatchRecorder recorder = MatchRecorder.observe(game);
        game.roll();
        game.move(red(game, 0));
        game.roll();
        game.move(red(game, 0));
        assertEquals(TurnManager.Outcome.TURN_PASSED, game.roll().outcome());
        game.roll();
        game.move(red(game, 0));
        game.roll();
        game.move(red(game, 0));
        assertEquals(TurnManager.Outcome.TURN_FORFEITED, game.roll().outcome());
        game.roll();

        MatchReport report = recorder.report(0);
        assertEquals(2, stats(report, "Dana").turnsPlayed());
        assertEquals(4, stats(report, "Dana").sixesRolled());
        assertEquals(2, stats(report, "Omar").turnsPlayed());
        assertEquals(0, stats(report, "Omar").sixesRolled());
    }

    @Test
    @DisplayName("MR-14 A roll without a move ends the turn during the roll; it still belongs to the player who rolled")
    void aRollWithoutAMoveBelongsToItsOwnTurn() {
        // Dana: 3, no move (the turn passes inside roll()). Omar: 6 (comes out), 2 -> one turn.
        Game game = easy(3, 6, 2);
        MatchRecorder recorder = MatchRecorder.observe(game);
        game.roll();
        game.roll();
        game.move(green(game, 0));
        game.roll();
        game.move(green(game, 0));
        MatchReport report = recorder.report(0);
        assertEquals(1, stats(report, "Dana").turnsPlayed());
        assertEquals(1, stats(report, "Omar").turnsPlayed());
        assertEquals(1, stats(report, "Omar").sixesRolled());
    }

    @Test
    @DisplayName("MR-05 A turn lost to 'Lose a turn' is counted as skipped; the other player plays twice in a row")
    void aSkippedTurnIsCounted() {
        Game game = medium(new int[] {3, 1, 1}, null, 60);   // 60 -> event 5
        MatchRecorder recorder = MatchRecorder.observe(game);
        red(game, 0).moveTo(redProgressOf(game, SquareType.SURPRISE, 8) - 3);
        game.roll();
        game.move(red(game, 0));                               // Dana loses her next turn
        game.roll();                                           // Omar
        assertSame(omar(game), game.getCurrentPlayer(), "Dana's turn is skipped");
        game.roll();                                           // Omar again: a new turn

        MatchReport report = recorder.report(0);
        assertEquals(1, stats(report, "Dana").skippedTurns());
        assertEquals(1, stats(report, "Dana").turnsPlayed());
        assertEquals(2, stats(report, "Omar").turnsPlayed(), "two turns in a row are two turns");
        assertEquals(0, stats(report, "Omar").skippedTurns());
    }

    @Test
    @DisplayName("MR-06 'Lose a turn' after a 6 loses the extra roll at once, and it is counted then")
    void aLostExtraRollIsCounted() {
        Game game = medium(new int[] {6}, null, 60);
        MatchRecorder recorder = MatchRecorder.observe(game);
        red(game, 0).moveTo(redProgressOf(game, SquareType.SURPRISE, 8) - 6);
        game.roll();
        game.move(red(game, 0));
        assertSame(omar(game), game.getCurrentPlayer(), "no extra roll");
        assertEquals(1, stats(recorder.report(0), "Dana").skippedTurns());
    }

    @ParameterizedTest(name = "MR-07 {0} is counted once, for the player whose piece drew it")
    @EnumSource(SurpriseEvent.class)
    void everySurpriseEventIsCounted(SurpriseEvent event) {
        int percent = switch (event) {
            case GO_TO_FINISH -> 0;
            case MOVE_OPPONENT_BACK -> 10;
            case BACK_TO_CASTLE -> 20;
            case BACK_THREE -> 30;
            case LOSE_NEXT_TURN -> 60;
            case SPECIAL_ROLL -> 90;
        };
        Game game = medium(new int[] {3, 2, 4}, null, percent);
        game.setSpecialRollDie(new ScriptedDie(2));            // 2 x (2 - 1) = 2 steps
        MatchRecorder recorder = MatchRecorder.observe(game);
        int surprise = redProgressOf(game, SquareType.SURPRISE, 15);
        red(game, 0).moveTo(surprise - 3);
        green(game, 0).moveTo(2);                              // a piece Dana can push back
        game.roll();
        game.move(red(game, 0));
        if (event == SurpriseEvent.MOVE_OPPONENT_BACK) {
            assertEquals(Game.Phase.WAITING_FOR_SURPRISE_TARGET, game.getPhase(), "counted after the choice");
            assertEquals(0, stats(recorder.report(0), "Dana").surpriseCount());
            game.chooseSurpriseTarget(green(game, 0));
            assertEquals(1, green(game, 0).getProgress(), "pushed back half of 2");
        }
        if (event == SurpriseEvent.SPECIAL_ROLL) {
            assertTrue(game.isSpecialRollPending());
            game.roll();
            game.move(red(game, 0));
            assertEquals(surprise + 2, red(game, 0).getProgress(), "the special move belongs to the same turn");
            assertEquals(1, stats(recorder.report(0), "Dana").turnsPlayed());
        }
        MatchReport report = recorder.report(0);
        PlayerMatchStats dana = stats(report, "Dana");
        assertEquals(1, dana.surprises(event));
        assertEquals(1, dana.surpriseCount(), "no other event");
        assertEquals(0, stats(report, "Omar").surpriseCount());
        assertEquals(1, report.surpriseTotal(event));
        assertEquals(0, dana.captures() + dana.timesCaptured(), "Back to the castle is not a capture");
    }

    @Test
    @DisplayName("MR-15 A capture made by a Surprise move (three steps back onto Omar's piece) counts for Dana")
    void aCaptureByASurpriseMoveIsCounted() {
        Game game = medium(new int[] {3}, null, 30);          // 30 -> event 4, back three
        MatchRecorder recorder = MatchRecorder.observe(game);
        int surprise = -1;
        for (int min = 15; surprise < 0; min++) {             // the square 3 back must be open
            int s = redProgressOf(game, SquareType.SURPRISE, min);
            Square back = game.getBoard().getSquareAtProgress(PlayerColor.RED, s - 3);
            if (!back.isProtected() && back.getType() != SquareType.SURPRISE) {
                surprise = s;
            }
            min = s;
        }
        red(game, 0).moveTo(surprise - 3);                     // 3 before the Surprise square
        Board board = game.getBoard();
        Square victimSquare = board.getSquareAtProgress(PlayerColor.RED, surprise - 3);
        game.roll();                                           // Dana leaves surprise - 3 ...
        int g = -1;
        for (int p = 0; p <= board.getStepsToArrow(PlayerColor.GREEN); p++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, p) == victimSquare) {
                g = p;
            }
        }
        green(game, 0).moveTo(g);                              // ... and Omar's piece stands there now
        game.move(red(game, 0));                               // onto the Surprise square: back three
        assertTrue(green(game, 0).isInCastle(), "captured by the move back");
        MatchReport report = recorder.report(0);
        assertEquals(1, stats(report, "Dana").captures());
        assertEquals(1, stats(report, "Omar").timesCaptured());
        assertEquals(1, stats(report, "Dana").surprises(SurpriseEvent.BACK_THREE));
    }

    @Test
    @DisplayName("MR-08 Who played: human or which computer, from the setup")
    void humansAndComputersAreNamed() {
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar", "Lior"),
                List.of(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
                List.of(PlayerType.HUMAN, PlayerType.COMPUTER_SMART, PlayerType.COMPUTER_EASY));
        Game game = new Game(config, new DiceSet(new ScriptedDie(1), null), new Random(1));
        MatchReport report = MatchRecorder.observe(game).report(0);
        assertEquals(PlayerType.HUMAN, stats(report, "Dana").type());
        assertFalse(stats(report, "Dana").isComputer());
        assertEquals(PlayerType.COMPUTER_SMART, stats(report, "Omar").type());
        assertTrue(stats(report, "Omar").isComputer());
        assertEquals(PlayerType.COMPUTER_EASY, stats(report, "Lior").type());
    }

    @Test
    @DisplayName("MR-09 Adding the recorder again, or events of another game, count nothing twice")
    void nothingIsCountedTwice() {
        Game game = easy(3);
        MatchRecorder recorder = MatchRecorder.observe(game);
        game.addListener(recorder);                            // ignored by the game
        red(game, 0).moveTo(15);
        green(game, 0).moveTo(greenAt(game, 18));
        game.roll();
        MoveResult move = game.move(red(game, 0));

        Game other = easy(3);
        recorder.pieceMoved(other, dana(other), move);         // another game: ignored
        recorder.diceRolled(other, new RollResult(dana(other), 6, List.of(), TurnManager.Outcome.ROLL_AGAIN));

        MatchReport report = recorder.report(0);
        assertEquals(1, stats(report, "Dana").captures());
        assertEquals(1, stats(report, "Dana").turnsPlayed());
        assertEquals(0, stats(report, "Dana").sixesRolled());
    }

    @Test
    @DisplayName("MR-10 Every match starts from zero; the earlier match's report is not changed by the next")
    void everyMatchStartsFromZero() {
        Game first = easy(6, 6, 6, 1);
        MatchRecorder firstRecorder = MatchRecorder.observe(first);
        first.roll();
        first.move(red(first, 0));
        MatchReport before = firstRecorder.report(0);

        Game second = easy(2);
        MatchRecorder secondRecorder = MatchRecorder.observe(second);
        second.addListener(firstRecorder);                     // even if the old one were still attached
        second.roll();
        assertEquals(before, firstRecorder.report(0), "the first match's counts are unchanged");
        PlayerMatchStats dana = stats(secondRecorder.report(0), "Dana");
        assertEquals(1, dana.turnsPlayed());
        assertEquals(0, dana.sixesRolled(), "nothing from the first match");
    }

    @Test
    @DisplayName("MR-11 After the game is over the report is fixed: later events change nothing, and its lists cannot be changed")
    void aFinishedReportNeverChanges() {
        // Dana has three pieces home and the fourth 2 before the finish: the 2 ends the game.
        Game game = easy(2);
        MatchRecorder recorder = MatchRecorder.observe(game);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        for (int i = 0; i < 3; i++) {
            red(game, i).moveTo(finish);
        }
        red(game, 3).moveTo(finish - 2);
        game.roll();
        game.move(red(game, 3));
        assertTrue(game.isOver());
        assertTrue(recorder.isOver());

        MatchReport report = recorder.report(125);
        assertTrue(report.complete());
        assertEquals("02:05", report.durationText());
        assertEquals(Difficulty.EASY, report.difficulty());
        assertEquals("Dana", report.winner().name());
        assertEquals(1, report.winner().place());
        assertEquals(4, report.winner().piecesHome());
        assertEquals(2, stats(report, "Omar").place());

        recorder.diceRolled(game, new RollResult(dana(game), 6, List.of(), TurnManager.Outcome.ROLL_AGAIN));
        recorder.gameOver(game);
        assertEquals(report, recorder.report(125), "nothing is counted after the end");
        assertThrows(UnsupportedOperationException.class, () -> report.players().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> report.winner().surprises().put(SurpriseEvent.BACK_THREE, 9));
    }

    @Test
    @DisplayName("MR-12 A report of a match that is not over says so; unplaced players get no place")
    void aMatchThatIsNotOverIsMarkedSo() {
        Game game = easy(1);
        MatchRecorder recorder = MatchRecorder.observe(game);
        game.roll();
        MatchReport report = recorder.report(30);
        assertFalse(report.complete());
        assertFalse(recorder.isOver());
        assertEquals(List.of("Dana", "Omar"), report.players().stream().map(PlayerMatchStats::name).toList(),
                "turn order");
        assertEquals(0, report.players().get(0).place());
    }

    @Test
    @DisplayName("MR-13 Invalid values are refused")
    void invalidValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> MatchRecorder.observe(null));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats(null, PlayerColor.RED,
                PlayerType.HUMAN, 1, 0, 0, 0, 0, 0, 0, 0, 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                PlayerType.HUMAN, 1, 0, -1, 0, 0, 0, 0, 0, 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                PlayerType.HUMAN, 1, 5, 0, 0, 0, 0, 0, 0, 0, Map.of()));
        for (int i = 0; i < 9; i++) {                         // each count on its own may not be negative
            int[] c = new int[9];
            c[i] = -1;
            assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                    PlayerType.HUMAN, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], Map.of()), "count " + i);
        }
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", null,
                PlayerType.HUMAN, 1, 0, 0, 0, 0, 0, 0, 0, 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                null, 1, 0, 0, 0, 0, 0, 0, 0, 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                PlayerType.HUMAN, 1, 0, 0, 0, 0, 0, 0, 0, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new MatchReport(Difficulty.EASY, 0, true, null));
        assertThrows(IllegalArgumentException.class, () -> new PlayerMatchStats("A", PlayerColor.RED,
                PlayerType.HUMAN, 1, 0, 0, 0, 0, 0, 0, 0, 0, Map.of(SurpriseEvent.BACK_THREE, -1)));
        assertThrows(IllegalArgumentException.class, () -> new MatchReport(Difficulty.EASY, -1, true,
                List.of(new PlayerMatchStats("A", PlayerColor.RED, PlayerType.HUMAN, 1, 0, 0, 0, 0, 0, 0, 0, 0, Map.of()))));
        assertThrows(IllegalArgumentException.class, () -> new MatchReport(Difficulty.EASY, 0, true, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new MatchReport(null, 0, true, List.of()));
    }
}
