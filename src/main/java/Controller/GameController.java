package Controller;

import Model.AskedQuestion;
import Model.ComputerStrategy;
import Model.Game;
import Model.GameConfig;
import Model.GameStart;
import Model.GameHistory;
import Model.GameListener;
import Model.MoveAdvice;
import Model.MoveAdvisor;
import Model.HistoryRecorder;
import Model.Piece;
import Model.Player;
import Model.PlayerType;
import Model.Question;
import Model.QuestionSource;
import Model.RecordedGame;
import Model.SurpriseResult;
import View.GameView;
import View.QuestionDialog;
import View.SoundEffects;
import View.SoundManager;
import View.SurpriseDialog;
import View.ThemedDialogs;

import javax.swing.Timer;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;

/**
 * Controller of the game screen. It passes the user's actions to the game rules in the
 * Model ({@link Game}):
 * <ul>
 *   <li>"Roll Dice" calls {@link Game#roll()};</li>
 *   <li>clicking a highlighted piece calls {@link Game#move(Piece)};</li>
 *   <li>if the piece landed on a Question square, the question window is shown and the
 *       chosen option is passed to {@link Game#answerQuestion(int)} (FR-Q-03..05);</li>
 *   <li>if the piece landed on a Surprise square, event 2 asks for an opponent piece
 *       ({@link Game#chooseSurpriseTarget(Piece)}) and every event is reported in a window
 *       (FR-S-04, FR-S-09);</li>
 *   <li>a timer shows how long the game has been running;</li>
 *   <li>when the computer plays for the current player (bonus), a short timer makes its
 *       moves one by one, with the choices of that player's {@link ComputerStrategy}, so
 *       the people at the screen can follow them.</li>
 * </ul>
 * <b>Observer pattern.</b> The controller does not update the screen after a roll or a
 * move: the views are observers of the game and update themselves
 * ({@link GameView#watch(Game)}). The controller is an observer too, of the end of the
 * game, when it stops the timer and opens the results screen, and of Surprise events,
 * which it reports in a window once the action that caused them has returned.
 * <p>
 * Every game also gets a {@link HistoryRecorder}, which saves it in the game history when
 * it ends (FR-H-01). It is registered before the controller, so the game is saved before
 * the results screen opens. A game the players leave is not saved (FR-H-05).
 * <p>
 * The questions of every new game are read from the questions database
 * ({@link QuestionSource}, FR-Q-01), so changes made in the Question Manager are used from
 * the next game on.
 */
public class GameController implements GameListener {

    /** What happens when the game is over: the results screen is opened. */
    @FunctionalInterface
    public interface GameOverHandler {
        void gameOver(Game game, int seconds);
    }

    private final GameView view;
    /** Gives the hints (Smart Move Advisor, bonus, Exercise 7). */
    private final MoveAdvisor advisor = new MoveAdvisor();
    private final GameHistory history;
    private final QuestionSource questionSource;
    private final GameOverHandler gameOverHandler;
    private final Timer timer = new Timer(1000, e -> tick());
    /** Observes the game and plays its sounds (FR-UI-11, proposed). */
    private final SoundEffects soundEffects;

    private RecordedGame game;
    private HistoryRecorder recorder;
    /** Counts the current match for the Advanced Match Report (bonus, Exercise 7). */
    private Model.MatchRecorder matchRecorder;
    /** Saves the wrong answers of every game (bonus, FR-Q-10 proposed); null saves none. */
    private GameListener mistakeRecorder;
    private int seconds;
    /** The last Surprise event, shown after the action that caused it has returned. */
    private SurpriseResult surpriseToShow;

    /** How long the computer waits before each of its actions, in milliseconds. */
    static final int COMPUTER_DELAY_MS = 900;
    /** The strategy of every player that the computer plays (bonus). */
    private final Map<Player, ComputerStrategy> computers = new HashMap<>();
    /** Makes the computer's next action after a short pause. */
    private final Timer computerTimer = new Timer(COMPUTER_DELAY_MS, e -> computerStep());

    /**
     * @param view            the game screen
     * @param history         where finished games are saved
     * @param questionSource  where every new game gets its questions (the database)
     * @param backToMenu      what to do when the player leaves the game
     * @param gameOverHandler what to do when the game is over
     */
    public GameController(GameView view, GameHistory history, QuestionSource questionSource,
                          Runnable backToMenu, GameOverHandler gameOverHandler) {
        this.view = view;
        this.history = history;
        this.questionSource = questionSource;
        this.gameOverHandler = gameOverHandler;
        computerTimer.setRepeats(false);
        // the end-of-move sounds wait for the piece to land on the board
        this.soundEffects = new SoundEffects(SoundManager.get(), view::landingMillis);
        view.addRollListener(e -> rollDice());
        view.setPieceClickListener(this::movePiece);
        view.addHintListener(e -> showHint());
        view.addMenuListener(e -> {
            computerTimer.stop(); // the computer waits while the question is open
            if (ThemedDialogs.confirm(view, "Back to Menu",
                    "Leave this game? The game will not be saved.", "Leave", "Keep playing")) {
                leaveGame();
                backToMenu.run();
            } else {
                scheduleComputerTurn();
            }
        });
    }

    /**
     * Starts a new game. Every game is a {@link RecordedGame} made from a new seed, so it
     * can be watched again on the Time Travel screen (bonus, FR-TT-01 proposed).
     *
     * @return false if the board for this difficulty is not ready yet (Medium, Hard)
     */
    public boolean startGame(GameConfig config) {
        Random random = new Random();
        QuestionSource.Loaded questions = questionSource.load(random); // FR-Q-01
        if (!questions.fromDatabase()) {
            // DATA-06: the game goes on with the questions packaged in the JAR.
            ThemedDialogs.inform(view, "Questions",
                    "The questions database could not be read, so this game uses the "
                            + "built-in questions.\n" + questions.problem());
        }
        RecordedGame newGame;
        try {
            newGame = new RecordedGame(GameStart.of(config, questions.bank(), random));
        } catch (UnsupportedOperationException e) {
            ThemedDialogs.inform(view, "Not available yet", config.getDifficulty()
                    + " board is not available yet.\nPlease choose EASY.");
            return false;
        }
        begin(newGame, true);
        return true;
    }

    /**
     * Goes on with a What-if game from the Time Travel screen (bonus, FR-TT-03 proposed).
     * The game is played like any other, but it is not saved in the game history and its
     * wrong answers are not kept, because it did not really happen. The choice the player
     * makes again is played at once: the piece chosen on the Time Travel screen, or the
     * question or Surprise window, which opens again.
     *
     * @param whatIf a game made by {@link Model.Timeline#branch(int)}
     * @param piece  for a choice of piece: the piece to move now; otherwise null
     */
    public void continueWhatIf(RecordedGame whatIf, Piece piece) {
        if (whatIf == null || whatIf.getWhatIf().isEmpty() || whatIf.isOver()) {
            throw new IllegalArgumentException("not a What-if game that can go on: " + whatIf);
        }
        // checked before the screen changes: without a piece, nobody could move
        boolean choosesPiece = whatIf.getPhase() == Game.Phase.WAITING_FOR_MOVE;
        if (choosesPiece != (piece != null)
                || (choosesPiece && !whatIf.getLegalMoves().contains(piece))) {
            throw new IllegalArgumentException(piece + " cannot be played now in this What-if game");
        }
        begin(whatIf, false);
        view.showWhatIf(game, "What if? This game goes on from the Time Travel screen and is "
                + "not saved in the history.");
        if (game.getPhase() == Game.Phase.WAITING_FOR_MOVE && piece != null) {
            moveAndFollowUp(piece);
        } else {
            askQuestionIfWaiting();
            Game current = game;
            chooseSurpriseTargetIfWaiting();
            showSurpriseIfAny(current);
        }
        scheduleComputerTurn();
    }

    /**
     * Shows a game on the game screen and starts observing it.
     *
     * @param newGame the game
     * @param saved   true for a real game: it is saved in the history and its wrong answers
     *                are kept; false for a What-if game
     */
    private void begin(RecordedGame newGame, boolean saved) {
        leaveGame();
        game = newGame;
        seconds = 0;
        Random computerRandom = new Random();
        for (Player player : game.getPlayers()) {
            PlayerType type = game.getConfig().getPlayerType(player.getColor());
            if (type.isComputer()) {
                computers.put(player, ComputerStrategy.forType(type, computerRandom));
            }
        }
        view.setComputerPlayers(computers::containsKey);
        view.watch(game);          // the views observe the game
        if (saved) {
            recorder = new HistoryRecorder(history, Clock.systemDefaultZone(), this::historyNotSaved);
            game.addListener(recorder); // saves the game when it ends, before the results screen
            // a new count for every real match (bonus, Exercise 7); a What-if game starts
            // in the middle of a match, so it gets no Match Report, as it gets no history
            matchRecorder = Model.MatchRecorder.observe(game);
            if (mistakeRecorder != null) {
                game.addListener(mistakeRecorder);
            }
        }
        game.addListener(this);    // the controller observes the end of the game
        game.addListener(soundEffects); // sounds for rolls, moves and the end (FR-UI-11)
        timer.restart();
        if (saved) {
            scheduleComputerTurn(); // the first player may be a computer
        }
    }

    /** @param listener observes every game from the next one on, to save the wrong answers */
    public void setMistakeRecorder(GameListener listener) {
        mistakeRecorder = listener;
    }

    private void rollDice() {
        if (game != null && game.getPhase() == Game.Phase.WAITING_FOR_ROLL && !isComputerTurn()) {
            game.roll();
            scheduleComputerTurn();
        }
    }

    /**
     * Smart Move Advisor (bonus, Exercise 7): a person who must choose a piece gets the move the
     * smart computer would play and why. The Model only reads the game; nothing moves.
     */
    private void showHint() {
        if (game == null || game.getPhase() != Game.Phase.WAITING_FOR_MOVE || isComputerTurn()) {
            return;
        }
        Game current = game;
        advisor.advise(current).ifPresent((MoveAdvice advice) -> view.showHint(advice.piece(),
                MoveAdvisor.describe(current, advice), MoveAdvisor.details(current, advice)));
    }

    private void movePiece(Piece piece) {
        if (game != null && game.getPhase() == Game.Phase.WAITING_FOR_MOVE && !isComputerTurn()) {
            moveAndFollowUp(piece);
            scheduleComputerTurn();
        }
    }

    /** Moves the piece, then asks the question or the Surprise choice the move started. */
    private void moveAndFollowUp(Piece piece) {
        Game current = game;
        current.move(piece);
        askQuestionIfWaiting();
        chooseSurpriseTargetIfWaiting();
        showSurpriseIfAny(current);
    }

    // ------------------------------------------------------------------ computer players

    /** @return true if the computer plays for the player whose turn it is */
    private boolean isComputerTurn() {
        return game != null && computers.containsKey(game.getCurrentPlayer());
    }

    /** Starts the pause before the computer's next action, if it is the computer's turn. */
    private void scheduleComputerTurn() {
        if (game != null && !game.isOver() && isComputerTurn()) {
            computerTimer.restart();
        }
    }

    /**
     * One action of the computer: roll, or choose a piece (and answer the question or make
     * the Surprise choice that the move starts). The choices come from the player's
     * strategy; the game checks them with the same rules as for a person.
     */
    private void computerStep() {
        if (game == null || game.isOver() || !isComputerTurn()) {
            return;
        }
        ComputerStrategy strategy = computers.get(game.getCurrentPlayer());
        switch (game.getPhase()) {
            case WAITING_FOR_ROLL:
                game.roll();
                break;
            case WAITING_FOR_MOVE:
                moveAndFollowUp(strategy.choosePiece(game));
                break;
            case WAITING_FOR_ANSWER:
                askQuestionIfWaiting();
                break;
            case WAITING_FOR_SURPRISE_TARGET:
                Game current = game;
                chooseSurpriseTargetIfWaiting();
                showSurpriseIfAny(current);
                break;
            default:
                return;
        }
        scheduleComputerTurn();
    }

    /**
     * Surprise event 2 (FR-S-04): the player who landed on the Surprise square chooses the
     * opponent piece; the Model rolls the die and moves it. Like the question window, this
     * window is opened after {@link Game#move(Piece)} has returned.
     */
    private void chooseSurpriseTargetIfWaiting() {
        if (game != null && game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
            ComputerStrategy computer = computers.get(game.getCurrentPlayer());
            game.chooseSurpriseTarget(computer != null ? computer.chooseSurpriseTarget(game)
                    : SurpriseDialog.chooseTarget(view, game));
        }
    }

    /** Reports the Surprise event of the last action, if there was one (FR-S-09). */
    private void showSurpriseIfAny(Game current) {
        SurpriseResult result = surpriseToShow;
        surpriseToShow = null;
        // A computer's event is told in the message line only, so its turn does not stop.
        if (result != null && !computers.containsKey(result.player())) {
            SurpriseDialog.showEvent(view, current, result);
        }
    }

    /**
     * Observer: remembers the event; the window is shown after the action has returned, so
     * the other observers (board, side panel) are not blocked by a modal window.
     */
    @Override
    public void surpriseEventApplied(Game changed, SurpriseResult result) {
        surpriseToShow = result;
    }

    /**
     * After a move that ended on a Question square, the game waits for an answer
     * (FR-Q-03, FR-Q-04). Shows the question window to the player who moved and passes the
     * chosen option to the Model, which applies the effect (FR-Q-05..09). The views show the
     * effect as observers ({@code questionEffectApplied}).
     * <p>
     * The window is opened here, after {@link Game#move(Piece)} has returned, and not inside
     * an observer method: a modal window inside a notification would block the other
     * observers until the player answers.
     */
    private void askQuestionIfWaiting() {
        if (game == null || game.getPhase() != Game.Phase.WAITING_FOR_ANSWER) {
            return;
        }
        AskedQuestion asked = game.getAskedQuestion();
        Question question = asked.question();
        ComputerStrategy computer = computers.get(asked.player());
        int choice = computer != null ? computer.chooseAnswer(question)
                : QuestionDialog.ask(view, asked.player().getName(), asked.level(),
                        question.getText(), question.getOptions(), question.getCorrectIndex(),
                        question.getExplanation());
        game.answerQuestion(choice);
    }

    /** Observer: the game is over - stop the clock and show the results. */
    @Override
    public void gameOver(Game finished) {
        timer.stop();
        int time = seconds;
        // on the 3D table the winner is celebrated first (bonus); the results open after it
        view.celebrateThen(() -> gameOverHandler.gameOver(finished, time));
    }

    /**
     * @return the Game History number of the game that just ended (FR-H-02), or empty if it
     *         was not saved. The recorder saves the game before the results screen opens.
     */
    public OptionalInt getSavedGameId() {
        return recorder == null ? OptionalInt.empty()
                : recorder.getSavedRecord().map(record -> OptionalInt.of(record.gameId()))
                        .orElse(OptionalInt.empty());
    }

    /** Tells the players that the finished game could not be saved (DATA-02, DATA-06). */
    private void historyNotSaved(Exception error) {
        ThemedDialogs.inform(view, "Game History",
                "This game could not be saved in the game history.\n" + error.getMessage());
    }

    /**
     * Stops the clock and stops observing the current game, if there is one. A game that
     * is not over yet is therefore never saved.
     */
    private void leaveGame() {
        timer.stop();
        computerTimer.stop();
        computers.clear();
        if (game != null) {
            view.stopWatching(game);
            game.removeListener(recorder);
            if (mistakeRecorder != null) {
                game.removeListener(mistakeRecorder);
            }
            game.removeListener(this);
            game.removeListener(soundEffects);
            game.removeListener(matchRecorder);
            game = null;
            recorder = null;
            matchRecorder = null;
        }
    }

    /**
     * The Advanced Match Report of the game that has just ended (bonus, Exercise 7).
     *
     * @param time the game time shown on the results screen, in seconds
     * @return the report, or empty if no game was played to its end
     */
    public java.util.Optional<Model.MatchReport> getMatchReport(int time) {
        if (matchRecorder == null || !matchRecorder.isOver()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(matchRecorder.report(time));
    }

    private void tick() {
        seconds++;
        view.showTime(seconds);
    }
}
