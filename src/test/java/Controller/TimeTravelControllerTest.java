package Controller;

import Model.ComputerStrategy;
import Model.Difficulty;
import Model.EasyComputer;
import Model.Game;
import Model.GameConfig;
import Model.GameStart;
import Model.Piece;
import Model.PlayerColor;
import Model.QuestionLoader;
import Model.RecordedGame;
import Model.SmartComputer;
import Model.Timeline;
import View.TimeTravelView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Time Travel screen with a real game (bonus, FR-TT-02 and FR-TT-03 proposed). */
class TimeTravelControllerTest {

    private final TimeTravelView view = new TimeTravelView();
    private final List<RecordedGame> whatIfGames = new ArrayList<>();
    private final List<Piece> whatIfPieces = new ArrayList<>();
    private int backs;
    private final TimeTravelController controller = new TimeTravelController(view, () -> backs++,
            (game, piece) -> {
                whatIfGames.add(game);
                whatIfPieces.add(piece);
            });

    /** A whole game of two people, played for them by computer strategies. */
    static RecordedGame wholeGame(Difficulty level, long seed) {
        GameConfig config = new GameConfig(level, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.YELLOW));
        RecordedGame game = new RecordedGame(GameStart.of(config, QuestionLoader.loadDefault(new Random(1)),
                new Random(seed)));
        playUntilOver(game, new Random(seed + 100));
        return game;
    }

    static void playUntilOver(Game game, Random random) {
        ComputerStrategy easy = new EasyComputer(random);
        ComputerStrategy smart = new SmartComputer(random);
        for (int i = 0; i < 20_000 && !game.isOver(); i++) {
            ComputerStrategy computer = game.getPlayers().indexOf(game.getCurrentPlayer()) == 0 ? easy : smart;
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> game.move(computer.choosePiece(game));
                case WAITING_FOR_ANSWER -> game.answerQuestion(computer.chooseAnswer(game.getAskedQuestion().question()));
                case WAITING_FOR_SURPRISE_TARGET -> game.chooseSurpriseTarget(computer.chooseSurpriseTarget(game));
                default -> { }
            }
        }
        assertTrue(game.isOver());
    }

    private RecordedGame openGame(Difficulty level, long seed) {
        RecordedGame game = wholeGame(level, seed);
        assertTrue(controller.open(game, Map.of()));
        return game;
    }

    /** @return the first step with a choice of this kind */
    private int firstChoice(Timeline.Choice kind) {
        for (int step : controller.decisionSteps().stream().sorted().toList()) {
            controller.show(step);
            if (controller.currentDecision().orElseThrow().choice() == kind) {
                return step;
            }
        }
        throw new AssertionError("no " + kind + " choice in this game");
    }

    @Test
    void aGameThatIsNotOverCannotBeOpened() {
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.YELLOW));
        RecordedGame game = new RecordedGame(GameStart.of(config, null, new Random(1)));
        game.roll();
        assertFalse(controller.open(game, Map.of()));
        assertEquals(0, controller.size());
    }

    @Test
    void openingShowsTheStartAndHowManyChoicesCanBeTriedAgain() {
        RecordedGame game = openGame(Difficulty.MEDIUM, 3);
        assertEquals(0, view.getShownStep());
        assertEquals(game.getActionCount(), controller.size());
        assertTrue(view.getStoryText().startsWith("The game is about to start"));
        assertTrue(view.getSubtitle().startsWith(game.getWinner().getName() + " won after "
                + game.getActionCount() + " steps. " + controller.decisionSteps().size()), view.getSubtitle());
        assertFalse(controller.decisionSteps().isEmpty());
    }

    @Test
    void everyStepShowsWhatHappenedInIt() {
        RecordedGame game = openGame(Difficulty.MEDIUM, 4);
        Timeline timeline = Timeline.of(game).orElseThrow();
        for (int step = 1; step <= controller.size(); step += 13) {
            controller.show(step);
            assertEquals(step, view.getShownStep());
            assertEquals(timeline.describe(step).text() + ".", view.getStoryText());
        }
    }

    @Test
    void stepsOutsideTheGameShowTheFirstOrTheLastStep() {
        openGame(Difficulty.EASY, 5);
        controller.show(-4);
        assertEquals(0, controller.position());
        controller.show(controller.size() + 9);
        assertEquals(controller.size(), controller.position());
        assertTrue(view.getStoryText().contains("The game is over"));
    }

    @Test
    void atAChoiceOfPieceTheOtherPiecesGlowAndTheRealOneDoesNot() {
        openGame(Difficulty.EASY, 6);
        firstChoice(Timeline.Choice.PIECE);
        Timeline.Decision decision = controller.currentDecision().orElseThrow();
        List<Piece> glowing = view.getHighlightedPieces();
        assertEquals(decision.options().size() - 1, glowing.size());
        List<Piece> notGlowing = new ArrayList<>(decision.options());
        notGlowing.removeAll(glowing);
        assertEquals(decision.real().color(), notGlowing.get(0).getColor());
        assertEquals(decision.real().number(), notGlowing.get(0).getNumber());
        assertTrue(view.getDecisionText().contains("What if? Click another glowing piece"));
        assertNull(view.getWhatIfButtonText());
    }

    @Test
    void clickingAnotherPieceStartsAWhatIfGameWithThatPieceOfTheNewGame() {
        openGame(Difficulty.EASY, 7);
        int step = firstChoice(Timeline.Choice.PIECE);
        Piece clicked = view.getHighlightedPieces().get(0);
        controller.whatIfWithPiece(clicked);
        assertEquals(1, whatIfGames.size());
        RecordedGame whatIf = whatIfGames.get(0);
        Piece piece = whatIfPieces.get(0);
        assertEquals(step, whatIf.getWhatIf().orElseThrow().branchStep());
        assertEquals(Game.Phase.WAITING_FOR_MOVE, whatIf.getPhase());
        assertTrue(whatIf.getLegalMoves().contains(piece), "the piece belongs to the What-if game");
        assertEquals(clicked.getColor(), piece.getColor());
        assertEquals(clicked.getNumber(), piece.getNumber());
    }

    @Test
    void theRealPieceAndPiecesThatCannotMoveDoNotStartAWhatIf() {
        RecordedGame game = openGame(Difficulty.EASY, 8);
        firstChoice(Timeline.Choice.PIECE);
        Timeline.Decision decision = controller.currentDecision().orElseThrow();
        List<Piece> options = new ArrayList<>(decision.options());
        options.removeAll(view.getHighlightedPieces());
        assertEquals(1, options.size());          // the real piece is the only option not glowing
        controller.whatIfWithPiece(options.get(0));
        controller.whatIfWithPiece(game.getPlayers().get(1).getPieces().get(0)); // of the real game
        assertTrue(whatIfGames.isEmpty());
    }

    @Test
    void atAnAnswerTheQuestionCanBeAnsweredAgain() {
        openGame(Difficulty.MEDIUM, 9);
        int step = firstChoice(Timeline.Choice.ANSWER);
        assertEquals("Answer again", view.getWhatIfButtonText());
        assertTrue(view.getDecisionText().matches(".* answered [A-D] here, which was (right|wrong)\\..*"),
                view.getDecisionText());
        controller.whatIfAgain();
        RecordedGame whatIf = whatIfGames.get(0);
        assertEquals(Game.Phase.WAITING_FOR_ANSWER, whatIf.getPhase());
        assertEquals(step, whatIf.getActionCount());
        assertNull(whatIfPieces.get(0));
    }

    @Test
    void whereNothingWasChosenThereIsNoWhatIf() {
        openGame(Difficulty.EASY, 10);
        controller.show(0);
        assertTrue(controller.currentDecision().isEmpty());
        assertEquals("", view.getDecisionText());
        controller.whatIfAgain();
        controller.whatIfWithPiece(null);
        assertTrue(whatIfGames.isEmpty());
    }

    @Test
    void aPieceChoiceCannotBeTriedWithTheAnswerButton() {
        openGame(Difficulty.EASY, 11);
        firstChoice(Timeline.Choice.PIECE);
        controller.whatIfAgain();
        assertTrue(whatIfGames.isEmpty());
    }

    @Test
    void playingGoesForwardOneStepAtATimeAndStopsAtTheEnd() {
        openGame(Difficulty.EASY, 12);
        controller.togglePlaying();
        assertTrue(controller.isPlaying());
        assertEquals("Pause", view.getPlayText());
        controller.playNext();
        controller.playNext();
        assertEquals(2, controller.position());
        controller.togglePlaying();
        assertFalse(controller.isPlaying());
        assertEquals("Play", view.getPlayText());

        controller.show(controller.size() - 1);
        controller.togglePlaying();
        controller.playNext();
        assertEquals(controller.size(), controller.position());
        assertFalse(controller.isPlaying(), "stops at the end");
        controller.togglePlaying();             // at the end: plays again from the start
        assertEquals(0, controller.position());
        controller.togglePlaying();
    }

    @Test
    void aWhatIfGameCanBeWatchedAgainToo() {
        openGame(Difficulty.EASY, 13);
        firstChoice(Timeline.Choice.PIECE);
        controller.whatIfWithPiece(view.getHighlightedPieces().get(0));
        RecordedGame whatIf = whatIfGames.get(0);
        whatIf.move(whatIfPieces.get(0));
        playUntilOver(whatIf, new Random(3));
        assertTrue(controller.open(whatIf, Map.of()));
        assertTrue(view.getSubtitle().startsWith("What-if game. "), view.getSubtitle());
        assertSame(0, controller.position());
    }

    @Test
    void theFilmIsOfferedExactlyAtTheStepsWithACapture() {
        RecordedGame game = openGame(Difficulty.HARD, 6);
        Timeline timeline = Timeline.of(game).orElseThrow();
        int captures = 0;
        for (int step = 0; step <= controller.size(); step++) {
            controller.show(step);
            boolean capture = timeline.captureAt(step).isPresent();
            assertEquals(capture, view.isWatchCaptureOffered(), "step " + step);
            captures += capture ? 1 : 0;
        }
        assertTrue(captures > 0);
    }

    @Test
    void watchingACapturePausesTheGameAndTheNextStepEndsTheFilm() {
        RecordedGame game = openGame(Difficulty.EASY, 6);
        Timeline timeline = Timeline.of(game).orElseThrow();
        int step = 1;
        while (timeline.captureAt(step).isEmpty()) {
            step++;
        }
        view.setSize(1000, 700);
        view.doLayout();
        controller.watchCapture();
        assertFalse(view.isCapturePlaying(), "there is no capture at the start");
        controller.show(step);
        controller.togglePlaying();
        controller.watchCapture();
        assertFalse(controller.isPlaying());
        assertTrue(view.isCapturePlaying());
        assertEquals(step, controller.position());
        controller.show(step + 1);
        assertFalse(view.isCapturePlaying());
    }
}
