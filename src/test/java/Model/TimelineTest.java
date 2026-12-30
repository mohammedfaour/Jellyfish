package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Watching a game again and trying a choice again (bonus, FR-TT-02, FR-TT-03 proposed). */
class TimelineTest {

    private static Timeline timelineOf(Difficulty level, int players, long seed) {
        return Timeline.of(GameTapeTest.playWholeGame(level, players, seed)).orElseThrow();
    }

    @Test
    void aGameThatIsNotOverHasNoTimelineYet() {
        RecordedGame game = GameTapeTest.newGame(Difficulty.EASY, 2, 1);
        game.roll();
        assertTrue(Timeline.of(game).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Timeline.of(null));
    }

    @Test
    void theTimelineHasOneStepPerActionAndStartsAtTheBeginning() {
        RecordedGame game = GameTapeTest.playWholeGame(Difficulty.MEDIUM, 3, 2);
        Timeline timeline = Timeline.of(game).orElseThrow();
        assertEquals(game.getActionCount(), timeline.size());
        assertEquals(timeline.size(), timeline.getSteps().size());
        assertEquals(0, timeline.getPosition());
        assertEquals(game.getWinner().getName(), timeline.getRealWinnerName());
        assertEquals(game.getWinner().getColor(), timeline.getRealWinnerColor());
    }

    @Test
    void goingForwardAndBackShowsTheRightBoardEveryTime() {
        Timeline timeline = timelineOf(Difficulty.HARD, 4, 3);
        GameTape tape = timeline.getTape();
        Random jumps = new Random(8);
        for (int i = 0; i < 60; i++) {
            int step = jumps.nextInt(timeline.size() + 1);
            Game shown = timeline.goTo(step);
            assertEquals(step, timeline.getPosition());
            assertEquals(step == 0 ? GameFingerprint.of(tape.replay(0)) : tape.fingerprintAfter(step),
                    GameFingerprint.of(shown), "step " + step);
        }
        assertThrows(IllegalArgumentException.class, () -> timeline.goTo(-1));
        assertThrows(IllegalArgumentException.class, () -> timeline.goTo(timeline.size() + 1));
    }

    @Test
    void theLastStepShowsTheFinishedGame() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 4);
        assertTrue(timeline.goTo(timeline.size()).isOver());
        assertTrue(timeline.describe(timeline.size()).text().contains("The game is over"));
        assertFalse(timeline.goTo(0).isOver());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void everyStepIsDescribedInWordsAndTheKeyMomentsMatchTheWords(Difficulty level) {
        Timeline timeline = timelineOf(level, 4, 5);
        int finishes = 0;
        for (Timeline.Step step : timeline.getSteps()) {
            assertFalse(step.text().isBlank());
            assertTrue(step.text().startsWith(step.player().getName()) || step.text().startsWith("Surprise"),
                    step.text());
            switch (step.moment()) {
                case CAPTURE -> assertTrue(step.text().contains("back to the castle"), step.text());
                case RIGHT_ANSWER -> assertTrue(step.text().contains("question right"), step.text());
                case WRONG_ANSWER -> assertTrue(step.text().contains("question wrong"), step.text());
                case SURPRISE -> assertTrue(step.text().contains("Surprise for"), step.text());
                case FINISH -> finishes++;
                default -> assertFalse(step.text().contains("back to the castle"), step.text());
            }
        }
        // the last two players are ranked in the same step, when the game ends
        assertEquals(3, finishes);
        assertTrue(timeline.describe(1).text().contains("rolled"));
    }

    @Test
    void theKeyMomentsCanBeJumpedTo() {
        Timeline timeline = timelineOf(Difficulty.HARD, 3, 6);
        OptionalInt first = timeline.nextMoment(0);
        assertTrue(first.isPresent());
        for (int step = 1; step < first.getAsInt(); step++) {
            assertFalse(timeline.describe(step).moment().isKey());
        }
        int last = timeline.previousMoment(timeline.size() + 1).orElseThrow();
        assertTrue(timeline.describe(last).moment().isKey());
        assertTrue(timeline.nextMoment(last).isEmpty());
        assertTrue(timeline.previousMoment(first.getAsInt()).isEmpty());
        assertEquals(first, timeline.nextMoment(-5));
    }

    @Test
    void aPersonsChoiceOfPieceIsADecisionWithTheRealChoiceAmongTheOptions() {
        Timeline timeline = timelineOf(Difficulty.MEDIUM, 2, 7);
        int found = 0;
        for (int step = 0; step < timeline.size(); step++) {
            Optional<Timeline.Decision> decision = timeline.decisionAt(step);
            Game game = timeline.goTo(step);
            if (decision.isEmpty()) {
                assertTrue(game.getPhase() == Game.Phase.WAITING_FOR_ROLL
                        || game.getLegalMoves().size() == 1 || game.getSurpriseTargets().size() == 1,
                        "step " + step + " " + game.getPhase());
                continue;
            }
            found++;
            Timeline.Decision choice = decision.get();
            switch (choice.choice()) {
                case PIECE -> {
                    assertTrue(choice.options().size() >= 2);
                    assertTrue(choice.options().contains(choice.realPiece(game).orElseThrow()));
                    assertEquals(GameAction.Kind.MOVE, choice.real().kind());
                }
                case ANSWER -> {
                    assertEquals(game.getAskedQuestion().player(), choice.player());
                    assertEquals(GameAction.Kind.ANSWER, choice.real().kind());
                    assertTrue(choice.realPiece(game).isEmpty());
                }
                case TARGET -> {
                    assertTrue(choice.options().contains(choice.realPiece(game).orElseThrow()));
                    assertEquals(GameAction.Kind.TARGET, choice.real().kind());
                }
                default -> throw new AssertionError(choice);
            }
        }
        assertTrue(found > 0);
        assertTrue(timeline.decisionAt(timeline.size()).isEmpty());
        assertTrue(timeline.decisionAt(-1).isEmpty());
    }

    @Test
    void theChoicesOfComputerPlayersAreNotOffered() {
        GameConfig config = new GameConfig(Difficulty.MEDIUM, List.of("Dana", "Bot"),
                List.of(PlayerColor.RED, PlayerColor.BLUE), List.of(PlayerType.HUMAN, PlayerType.COMPUTER_SMART));
        RecordedGame game = new RecordedGame(GameStart.of(config, QuestionLoader.loadDefault(new Random(1)),
                new Random(3)));
        GameTapeTest.playUntilOver(game, new Random(4));
        Timeline timeline = Timeline.of(game).orElseThrow();
        boolean danaChose = false;
        for (int step = 0; step < timeline.size(); step++) {
            Optional<Timeline.Decision> decision = timeline.decisionAt(step);
            if (decision.isPresent()) {
                assertEquals("Dana", decision.get().player().getName());
                danaChose = true;
            }
        }
        assertTrue(danaChose);
    }

    @Test
    void nextDecisionFindsTheNextChoiceAndKeepsTheStepShown() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 9);
        timeline.goTo(5);
        int next = timeline.nextDecision(0).orElseThrow();
        assertEquals(5, timeline.getPosition());
        assertTrue(timeline.decisionAt(next).isPresent());
        for (int step = 1; step < next; step++) {
            assertTrue(timeline.decisionAt(step).isEmpty());
        }
    }

    @Test
    void aWhatIfGameStartsWhereTheChoiceWasAndKeepsTheRealWinner() {
        Timeline timeline = timelineOf(Difficulty.MEDIUM, 3, 10);
        int step = timeline.nextDecision(20).orElseThrow();
        RecordedGame whatIf = timeline.branch(step);
        assertEquals(step, whatIf.getActionCount());
        assertEquals(timeline.getTape().fingerprintAfter(step), GameFingerprint.of(whatIf));
        RecordedGame.WhatIf origin = whatIf.getWhatIf().orElseThrow();
        assertEquals(step, origin.branchStep());
        assertEquals(timeline.getRealWinnerName(), origin.realWinnerName());
    }

    @Test
    void aDifferentChoiceInAWhatIfGameLeadsToADifferentGame() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 12);
        int step = -1;
        Timeline.Decision decision = null;
        for (int s = 0; s < timeline.size() && decision == null; s++) {
            Optional<Timeline.Decision> d = timeline.decisionAt(s);
            if (d.isPresent() && d.get().choice() == Timeline.Choice.PIECE) {
                decision = d.get();
                step = s;
            }
        }
        RecordedGame whatIf = timeline.branch(step);
        Piece real = decision.real().pieceIn(whatIf);
        Piece other = whatIf.getLegalMoves().stream().filter(p -> p != real).findFirst().orElseThrow();
        whatIf.move(other);
        assertNotEquals(timeline.getTape().fingerprintAfter(step + 1), GameFingerprint.of(whatIf));
        GameTapeTest.playUntilOver(whatIf, new Random(1));
        // the What-if game is recorded too, so it can be watched again
        Timeline again = Timeline.of(whatIf).orElseThrow();
        assertEquals(timeline.getRealWinnerName(), again.getRealWinnerName());
        assertEquals(timeline.getTape().getActions().subList(0, step),
                again.getTape().getActions().subList(0, step));
    }

    @Test
    void theSameChoiceInAWhatIfGameGivesTheSameNextStep() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 12);
        int step = timeline.nextDecision(0).orElseThrow();
        RecordedGame whatIf = timeline.branch(step);
        timeline.getTape().getActions().get(step).applyTo(whatIf);
        assertEquals(timeline.getTape().fingerprintAfter(step + 1), GameFingerprint.of(whatIf));
    }

    @Test
    void thereIsNoWhatIfWhereNothingWasChosen() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 13);
        timeline.goTo(3);
        assertThrows(IllegalArgumentException.class, () -> timeline.branch(0)); // the first roll
        assertEquals(3, timeline.getPosition());
        assertThrows(IllegalArgumentException.class,
                () -> timeline.getTape().branch(0, " ", PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new RecordedGame.WhatIf(-1, "Dana", PlayerColor.RED));
    }

    @Test
    void aStepOutsideTheGameCannotBeDescribed() {
        Timeline timeline = timelineOf(Difficulty.EASY, 2, 14);
        assertThrows(IllegalArgumentException.class, () -> timeline.describe(0));
        assertThrows(IllegalArgumentException.class, () -> timeline.describe(timeline.size() + 1));
    }
}
