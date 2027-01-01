package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Watching a finished game again, step by step (bonus, Time Travel, FR-TT-02 proposed).
 * <p>
 * Step 0 is the board before the first roll; step <i>n</i> is the board after the first
 * <i>n</i> actions. {@link #goTo(int)} gives the game as it was then, {@link #describe(int)}
 * says in words what the <i>n</i>-th action did, and the key moments (captures, questions,
 * Surprise events, pieces reaching home) can be jumped to.
 * <p>
 * At a step where a person had a real choice (which piece to move, which answer to give,
 * which opponent piece to push back), {@link #decisionAt(int)} tells what the choices were
 * and what the player really did; {@link #branch(int)} starts a What-if game there
 * (FR-TT-03 proposed).
 * <p>
 * A timeline is only made for a game whose replay matches the real game at every step
 * ({@link GameTape#verify()}), so the screen never shows a board that did not happen.
 */
public final class Timeline {

    /** What kind of thing happened in a step; the screen marks the key moments. */
    public enum Moment {
        /** A roll, or a move without a capture. */
        NONE,
        /** A piece was sent back to its castle. */
        CAPTURE,
        /** A question was answered right. */
        RIGHT_ANSWER,
        /** A question was answered wrong. */
        WRONG_ANSWER,
        /** A Surprise event happened. */
        SURPRISE,
        /** A player got all four pieces home. */
        FINISH;

        /** @return true for everything but {@link #NONE} */
        public boolean isKey() {
            return this != NONE;
        }
    }

    /**
     * What one action did.
     *
     * @param number the step, 1 or more
     * @param player who acted
     * @param text   what happened, in words
     * @param moment the most important thing that happened in the step
     */
    public record Step(int number, Player player, String text, Moment moment) {
    }

    /** The kinds of choice a person can make again in a What-if game. */
    public enum Choice {
        /** Which piece to move after a roll. */
        PIECE,
        /** Which option to answer. */
        ANSWER,
        /** Which opponent piece to push back (Surprise event 2). */
        TARGET
    }

    /**
     * A choice a person really made at a step.
     *
     * @param step    the step at which the choice was waiting (the game is shown as it was)
     * @param choice  what had to be chosen
     * @param player  who chose
     * @param options the pieces that could be chosen; empty for an answer
     * @param real    what the player really did next
     */
    public record Decision(int step, Choice choice, Player player, List<Piece> options,
                           GameAction real) {
        public Decision {
            options = List.copyOf(options);
        }

        /** @return the piece the player really chose, if the choice was a piece */
        public Optional<Piece> realPiece(Game game) {
            return choice == Choice.ANSWER ? Optional.empty() : Optional.of(real.pieceIn(game));
        }
    }

    private final GameTape tape;
    private final String realWinnerName;
    private final PlayerColor realWinnerColor;
    private final List<Step> steps;
    /** The capture of every step, step 1 first; empty where nothing was captured. */
    private final List<Optional<Capture>> captures;
    /** The replayed game shown now, and the step it is at. */
    private RecordedGame shown;
    private int position;

    private Timeline(GameTape tape, String realWinnerName, PlayerColor realWinnerColor,
                     List<Step> steps, List<Optional<Capture>> captures) {
        this.tape = tape;
        this.realWinnerName = realWinnerName;
        this.realWinnerColor = realWinnerColor;
        this.steps = Collections.unmodifiableList(steps);
        this.captures = List.copyOf(captures);
        this.shown = tape.replay(0);
        this.position = 0;
    }

    /**
     * Makes the timeline of a finished game.
     *
     * @param game a game that is over
     * @return the timeline, or empty if the game is not over or its replay does not match
     *         the real game at every step (then Time Travel is not offered)
     */
    public static Optional<Timeline> of(RecordedGame game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        if (!game.isOver()) {
            return Optional.empty();
        }
        GameTape tape = game.tape();
        if (tape.verify() != 0) {
            return Optional.empty();
        }
        String winnerName = game.getWhatIf().map(RecordedGame.WhatIf::realWinnerName)
                .orElse(game.getWinner().getName());
        PlayerColor winnerColor = game.getWhatIf().map(RecordedGame.WhatIf::realWinnerColor)
                .orElse(game.getWinner().getColor());
        List<Optional<Capture>> captures = new ArrayList<>();
        List<Step> steps = narrate(tape, captures);
        return Optional.of(new Timeline(tape, winnerName, winnerColor, steps, captures));
    }

    /**
     * Plays the tape once with a {@link StepNarrator} listening, and keeps its words.
     *
     * @param captures gets the capture of every step, or empty
     */
    private static List<Step> narrate(GameTape tape, List<Optional<Capture>> captures) {
        RecordedGame game = tape.replay(0);
        StepNarrator narrator = new StepNarrator();
        game.addListener(narrator);
        List<Step> steps = new ArrayList<>();
        for (int step = 0; step < tape.size(); step++) {
            Player actor = actorOf(game, tape.getActions().get(step));
            narrator.begin(game);
            tape.playNext(game, step);
            steps.add(new Step(step + 1, actor, narrator.text(actor), narrator.moment()));
            captures.add(narrator.capture());
        }
        game.removeListener(narrator);
        return steps;
    }

    /** @return the player who gives the input: the asked player for an answer */
    private static Player actorOf(Game game, GameAction action) {
        if (action.kind() == GameAction.Kind.ANSWER && game.getAskedQuestion() != null) {
            return game.getAskedQuestion().player();
        }
        return game.getCurrentPlayer();
    }

    /** @return the number of actions; the steps are 0 to this number */
    public int size() {
        return tape.size();
    }

    /** @return the step shown now */
    public int getPosition() {
        return position;
    }

    /** @return the record the timeline is made of */
    public GameTape getTape() {
        return tape;
    }

    /** @return who won the real game (for a What-if game: the game it came from) */
    public String getRealWinnerName() {
        return realWinnerName;
    }

    /** @return the colour of the real winner */
    public PlayerColor getRealWinnerColor() {
        return realWinnerColor;
    }

    /**
     * Shows the game as it was after a number of actions. Going forward plays only the
     * missing actions; going back builds the game again from its seed.
     *
     * @param step 0 to {@link #size()}
     * @return the game at that step; it is only for showing, do not play on it
     */
    public Game goTo(int step) {
        if (step < 0 || step > size()) {
            throw new IllegalArgumentException("step must be 0 to " + size() + ": " + step);
        }
        if (step < position) {
            shown = tape.replay(step);
        } else {
            for (int next = position; next < step; next++) {
                tape.playNext(shown, next);
            }
        }
        position = step;
        return shown;
    }

    /** @return the game at the step shown now */
    public Game current() {
        return shown;
    }

    /**
     * @param step 1 to {@link #size()}
     * @return what the action of that step did
     */
    public Step describe(int step) {
        if (step < 1 || step > size()) {
            throw new IllegalArgumentException("step must be 1 to " + size() + ": " + step);
        }
        return steps.get(step - 1);
    }

    /**
     * @param step any step
     * @return the capture that happened in it (the first, if there were two), or empty if
     *         there was none (FR-TT-04 proposed)
     */
    public Optional<Capture> captureAt(int step) {
        return step < 1 || step > size() ? Optional.empty() : captures.get(step - 1);
    }

    /** @return every step, in order (read-only) */
    public List<Step> getSteps() {
        return steps;
    }

    /**
     * @param from a step
     * @return the first key moment after it, or empty if there is none
     */
    public OptionalInt nextMoment(int from) {
        for (int step = Math.max(from + 1, 1); step <= size(); step++) {
            if (describe(step).moment().isKey()) {
                return OptionalInt.of(step);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * @param from a step
     * @return the last key moment before it, or empty if there is none
     */
    public OptionalInt previousMoment(int from) {
        for (int step = Math.min(from - 1, size()); step >= 1; step--) {
            if (describe(step).moment().isKey()) {
                return OptionalInt.of(step);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * The choice a person had at a step, if the game is waiting for one there: a piece to
     * move when two or more could move, an answer, or an opponent piece when two or more
     * could be chosen. Choices of computer players are not offered.
     *
     * @param step 0 to {@link #size()} - 1
     * @return the decision, or empty if there was nothing to choose at that step
     */
    public Optional<Decision> decisionAt(int step) {
        if (step < 0 || step >= size()) {
            return Optional.empty();
        }
        Game game = goTo(step);
        GameAction real = tape.getActions().get(step);
        Player player;
        Choice choice;
        List<Piece> options;
        switch (game.getPhase()) {
            case WAITING_FOR_MOVE -> {
                player = game.getCurrentPlayer();
                choice = Choice.PIECE;
                options = game.getLegalMoves();
            }
            case WAITING_FOR_ANSWER -> {
                player = game.getAskedQuestion().player();
                choice = Choice.ANSWER;
                options = List.of();
            }
            case WAITING_FOR_SURPRISE_TARGET -> {
                player = game.getCurrentPlayer();
                choice = Choice.TARGET;
                options = game.getSurpriseTargets();
            }
            default -> {
                return Optional.empty();
            }
        }
        if (game.getConfig().getPlayerType(player.getColor()).isComputer()) {
            return Optional.empty();
        }
        if (choice != Choice.ANSWER && options.size() < 2) {
            return Optional.empty(); // only one piece could be chosen: no real choice
        }
        return Optional.of(new Decision(step, choice, player, options, real));
    }

    /**
     * @param from a step
     * @return the first step after it where a person had a choice, or empty
     */
    public OptionalInt nextDecision(int from) {
        int keep = position;
        try {
            for (int step = Math.max(from + 1, 0); step < size(); step++) {
                if (decisionAt(step).isPresent()) {
                    return OptionalInt.of(step);
                }
            }
            return OptionalInt.empty();
        } finally {
            goTo(keep);
        }
    }

    /**
     * Starts a What-if game at a step where a person had a choice (FR-TT-03 proposed). The
     * new game is the real game up to that step; it is not shown by this timeline.
     *
     * @param step a step for which {@link #decisionAt(int)} is present
     * @return a new game waiting for that choice
     * @throws IllegalArgumentException if there was no choice at that step
     */
    public RecordedGame branch(int step) {
        int keep = position;
        boolean choice = decisionAt(step).isPresent();
        goTo(keep);
        if (!choice) {
            throw new IllegalArgumentException("there was no choice to make at step " + step);
        }
        return tape.branch(step, realWinnerName, realWinnerColor);
    }
}
