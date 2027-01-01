package Controller;

import Model.Capture;
import Model.Game;
import Model.GameAction;
import Model.Piece;
import Model.PieceCharacter;
import Model.PlayerColor;
import Model.Question;
import Model.RecordedGame;
import Model.Timeline;
import View.TimeTravelView;

import javax.swing.Timer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Controller of the Time Travel screen (bonus, FR-TT-02 and FR-TT-03 proposed). It moves
 * the {@link Timeline} of a finished game to the step the user asks for and shows it, plays
 * the game like a film, shows a capture as a short film (FR-TT-04 proposed), and starts a
 * What-if game where a person had a choice.
 * <p>
 * The controller holds no game rules: which steps are key moments, where a choice was made
 * and how the What-if game is built are decided in the Model.
 */
public class TimeTravelController {

    /** How long each step is shown when the game plays like a film, in milliseconds. */
    static final int PLAY_DELAY_MS = 220;

    private final TimeTravelView view;
    private final BiConsumer<RecordedGame, Piece> whatIfHandler;
    private final Timer playTimer = new Timer(PLAY_DELAY_MS, e -> playNext());

    private Timeline timeline;
    private Set<Integer> decisionSteps = Set.of();
    private Optional<Timeline.Decision> decision = Optional.empty();

    /**
     * @param view          the Time Travel screen
     * @param back          what to do when the user goes back (to the results)
     * @param whatIfHandler starts a What-if game on the game screen: the game, and the piece
     *                      to move at once if the choice was a piece (otherwise null)
     */
    public TimeTravelController(TimeTravelView view, Runnable back,
                                BiConsumer<RecordedGame, Piece> whatIfHandler) {
        this.view = view;
        this.whatIfHandler = whatIfHandler;
        view.setStepListener(step -> {
            stopPlaying();
            show(step);
        });
        view.addFirstListener(e -> jump(0));
        view.addLastListener(e -> jump(size()));
        view.addPreviousListener(e -> jump(position() - 1));
        view.addNextListener(e -> jump(position() + 1));
        view.addPreviousMomentListener(e -> timelineDo(t -> t.previousMoment(position())));
        view.addNextMomentListener(e -> timelineDo(t -> t.nextMoment(position())));
        view.addNextChoiceListener(e -> timelineDo(t -> nextChoice()));
        view.addPlayListener(e -> togglePlaying());
        view.setWhatIfPieceListener(this::whatIfWithPiece);
        view.addWhatIfListener(e -> whatIfAgain());
        view.addWatchCaptureListener(e -> watchCapture());
        view.addBackListener(e -> {
            stopPlaying();
            back.run();
        });
    }

    /**
     * Opens the Time Travel screen for a finished game.
     *
     * @param game       the game that has just ended
     * @param characters what the pieces look like
     * @return false if the game cannot be watched again (not over, or its replay does not
     *         match the real game); the screen is not changed then
     */
    public boolean open(RecordedGame game, Map<PlayerColor, PieceCharacter> characters) {
        Optional<Timeline> made = Timeline.of(game);
        if (made.isEmpty()) {
            return false;
        }
        stopPlaying();
        timeline = made.get();
        decisionSteps = findDecisions(timeline);
        List<Timeline.Moment> moments = new ArrayList<>();
        for (Timeline.Step step : timeline.getSteps()) {
            moments.add(step.moment());
        }
        String subtitle = (game.getWhatIf().isPresent() ? "What-if game. " : "")
                + game.getWinner().getName() + " won after " + timeline.size() + " steps. "
                + decisionSteps.size() + (decisionSteps.size() == 1 ? " choice" : " choices")
                + " can be tried again.";
        view.showTimeline(subtitle, moments, decisionSteps, characters);
        show(0);
        return true;
    }

    /** @return every step where a person had a choice; walks the game forward once */
    private static Set<Integer> findDecisions(Timeline timeline) {
        Set<Integer> steps = new HashSet<>();
        for (int step = 0; step < timeline.size(); step++) {
            if (timeline.decisionAt(step).isPresent()) {
                steps.add(step);
            }
        }
        timeline.goTo(0);
        return steps;
    }

    /** Shows one step: the board, what happened, and the choice that can be tried again. */
    void show(int step) {
        if (timeline == null) {
            return;
        }
        int target = Math.max(0, Math.min(step, size()));
        Game game = timeline.goTo(target);
        if (target == 0) {
            view.showStep(game, 0, size(), null, null,
                    "The game is about to start. Use the bar, the buttons or the arrow keys to "
                            + "travel through it.", Timeline.Moment.NONE);
        } else {
            Timeline.Step done = timeline.describe(target);
            view.showStep(game, target, size(), done.player().getName(), done.player().getColor(),
                    done.text() + ".", done.moment());
        }
        if (timeline.captureAt(target).isPresent()) {
            view.showWatchCapture();
        }
        decision = decisionSteps.contains(target) ? timeline.decisionAt(target) : Optional.empty();
        decision.ifPresent(choice -> showDecision(game, choice));
        view.setNextChoiceEnabled(nextChoice().isPresent());
    }

    private void showDecision(Game game, Timeline.Decision choice) {
        String name = choice.player().getName();
        switch (choice.choice()) {
            case PIECE -> {
                Piece real = choice.realPiece(game).orElseThrow();
                List<Piece> others = new ArrayList<>(choice.options());
                others.remove(real);
                view.showDecision(name + " could move " + choice.options().size() + " pieces here and moved piece "
                        + (real.getNumber() + 1) + ". What if? Click another glowing piece to move it instead "
                        + "and play on from here.", others, null);
            }
            case ANSWER -> {
                Question question = game.getAskedQuestion().question();
                int answer = choice.real().number();
                view.showDecision(name + " answered " + (char) ('A' + answer) + " here, which was "
                        + (question.isCorrect(answer) ? "right" : "wrong") + ". What if? Answer the "
                        + "question again and play on from here.", List.of(), "Answer again");
            }
            case TARGET -> {
                Piece real = choice.realPiece(game).orElseThrow();
                view.showDecision(name + " pushed back " + ownerName(game, real) + "'s piece "
                        + (real.getNumber() + 1) + " here. What if? Choose again and play on from here.",
                        List.of(), "Choose again");
            }
            default -> throw new IllegalStateException("unknown choice " + choice.choice());
        }
    }

    private static String ownerName(Game game, Piece piece) {
        return game.getPlayers().stream().filter(p -> p.getColor() == piece.getColor())
                .findFirst().map(p -> p.getName()).orElse(piece.getColor().getDisplayName());
    }

    /** A highlighted piece was clicked: start the What-if game and move that piece. */
    void whatIfWithPiece(Piece clicked) {
        if (decision.isEmpty() || decision.get().choice() != Timeline.Choice.PIECE
                || !decision.get().options().contains(clicked)
                || decision.get().realPiece(timeline.current()).orElse(null) == clicked) {
            return; // only another piece than the real one is a What-if
        }
        stopPlaying();
        RecordedGame whatIf = timeline.branch(decision.get().step());
        // the piece clicked belongs to the game shown; the same piece in the new game
        whatIfHandler.accept(whatIf, GameAction.move(clicked).pieceIn(whatIf));
    }

    /** "Answer again" or "Choose again": start the What-if game; the window opens again. */
    void whatIfAgain() {
        if (decision.isEmpty() || decision.get().choice() == Timeline.Choice.PIECE) {
            return;
        }
        stopPlaying();
        whatIfHandler.accept(timeline.branch(decision.get().step()), null);
    }

    /** "Watch this capture": shows the capture of this step as a short film. */
    void watchCapture() {
        if (timeline == null) {
            return;
        }
        Optional<Capture> capture = timeline.captureAt(position());
        if (capture.isPresent()) {
            stopPlaying();
            capture.get().victimIn(timeline.current())
                    .ifPresent(victim -> view.playCapture(capture.get(), victim));
        }
    }

    private OptionalInt nextChoice() {
        for (int step : sortedDecisions()) {
            if (step > position()) {
                return OptionalInt.of(step);
            }
        }
        return OptionalInt.empty();
    }

    private List<Integer> sortedDecisions() {
        List<Integer> sorted = new ArrayList<>(decisionSteps);
        sorted.sort(null);
        return sorted;
    }

    private void timelineDo(java.util.function.Function<Timeline, OptionalInt> where) {
        if (timeline != null) {
            where.apply(timeline).ifPresent(this::jump);
        }
    }

    private void jump(int step) {
        stopPlaying();
        show(step);
    }

    void togglePlaying() {
        if (playTimer.isRunning()) {
            stopPlaying();
        } else if (timeline != null) {
            if (position() >= size()) {
                show(0); // played to the end before: start again
            }
            playTimer.start();
            view.setPlaying(true);
        }
    }

    void playNext() {
        if (timeline == null || position() >= size()) {
            stopPlaying();
            return;
        }
        show(position() + 1);
        if (position() >= size()) {
            stopPlaying();
        }
    }

    private void stopPlaying() {
        playTimer.stop();
        view.setPlaying(false);
    }

    /** @return the step shown */
    int position() {
        return timeline == null ? 0 : timeline.getPosition();
    }

    /** @return the number of steps */
    int size() {
        return timeline == null ? 0 : timeline.size();
    }

    /** @return true while the game plays like a film (tests) */
    boolean isPlaying() {
        return playTimer.isRunning();
    }

    /** @return the choice that can be tried again at the step shown (tests) */
    Optional<Timeline.Decision> currentDecision() {
        return decision;
    }

    /** @return the steps with a choice (tests) */
    Set<Integer> decisionSteps() {
        return decisionSteps;
    }
}
