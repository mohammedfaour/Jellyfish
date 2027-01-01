package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;

/**
 * One game of Ludo: the board, the players and their pieces, the dice, and whose turn it
 * is. This is the object the controller talks to.
 * <p>
 * A turn is a loop of {@link #roll()} and, when the roll lets a piece move,
 * {@link #move(Piece)}. {@link #getPhase()} tells which of the two is expected next:
 * <pre>
 *   WAITING_FOR_ROLL --roll()--&gt; WAITING_FOR_MOVE --move()--&gt; WAITING_FOR_ROLL
 *         (no piece can move: stays WAITING_FOR_ROLL)  (one player left: GAME_OVER)
 *                                                      (landed on a Question square:
 *                                                       WAITING_FOR_ANSWER --answerQuestion()--&gt;
 *                                                       WAITING_FOR_ROLL or GAME_OVER)
 * </pre>
 * The movement rules are in {@link MoveService}, the capture rules in {@link CaptureRules}
 * and the turn rules in {@link TurnManager}.
 * <p>
 * <b>Finishing (SRS FR-M-09..13).</b> A player whose four pieces are all on the finish
 * square takes the next place in the {@link Ranking} and is skipped from then on. The game
 * ends when only one player has not finished; that player takes the last place.
 * With two players, the game therefore ends when the first player finishes.
 * <p>
 * <b>Dice (Factory Method pattern).</b> The game gets its {@link DiceSet} from the
 * {@link DiceFactory} of its level (FR-G-06) and never names a die class. Every roll uses
 * the step die; the multiplier die of Medium and Hard turns it into
 * regular &times; (N &minus; 1) steps through the movement rules (FR-G-11).
 * <p>
 * <b>Movement (Strategy pattern).</b> The game chooses its {@link MovementStrategy} from its
 * dice when it starts ({@link MovementStrategy#forDice}) and gives it to the
 * {@link MoveService}, which uses it for every ordinary move: {@link RegularMovement} on
 * Easy, {@link MultiplierMovement} on Medium and Hard.
 * <p>
 * <b>Questions (FR-Q-03..09).</b> When a move ends on a Question square, the game picks a
 * question of the square's level from its {@link QuestionBank} and waits for
 * {@link #answerQuestion(int)}, which applies the effect ({@link #applyQuestionEffect}).
 * A game created without a question bank asks no questions.
 * <p>
 * <b>Surprise events (FR-S-01..09).</b> When an ordinary move ({@link #move}) lands on a
 * {@link SurpriseSquare}, the game draws one event from its {@link SurpriseDeck} and applies
 * it before the turn moves on, so the event can change who plays next. Event 2 waits for
 * {@link #chooseSurpriseTarget(Piece)}; event 6 makes the next {@link #roll()} a special
 * roll of the regular and UltraBoost dice. Moves caused by an event, by a question, or by
 * the special roll never start another event (FR-S-09, FR-Q-09).
 * <p>
 * <b>Observer pattern.</b> The game is the subject: views and controllers register as
 * {@link GameListener}s and are told after every roll and move, and when the game is
 * over. The game does not depend on any View class.
 */
public class Game {

    /** What the game is waiting for. */
    public enum Phase {
        /** The current player must roll the die. */
        WAITING_FOR_ROLL,
        /** The current player must choose one of {@link #getLegalMoves()} to move. */
        WAITING_FOR_MOVE,
        /**
         * A piece landed on a Question square: {@link #getAskedQuestion()} must be answered
         * with {@link #answerQuestion(int)} before the next roll (FR-Q-03).
         */
        WAITING_FOR_ANSWER,
        /**
         * Surprise event 2: the current player must choose one of
         * {@link #getSurpriseTargets()} with {@link #chooseSurpriseTarget(Piece)} (FR-S-04).
         */
        WAITING_FOR_SURPRISE_TARGET,
        /** Only one player has not finished; the ranking is complete; no more rolls or moves. */
        GAME_OVER
    }

    private final GameConfig config;
    private final Board board;
    private final List<Player> players;
    private final DiceSet dice;
    private final MoveService moveService;
    private final QuestionEffect questionEffect;
    private final TurnManager turnManager;
    private final Ranking ranking;
    /** The questions to ask, or {@code null} if this game asks none (e.g. in rule tests). */
    private final QuestionBank questionBank;

    private final List<GameListener> listeners = new ArrayList<>();

    private Phase phase = Phase.WAITING_FOR_ROLL;
    private int lastRoll;
    private DiceRoll lastDiceRoll;
    private List<Piece> legalMoves = List.of();
    private AskedQuestion askedQuestion;

    // ---- Surprise events (FR-S-01..09) ----
    private final SurpriseEffect surpriseEffect;
    private SurpriseDeck surpriseDeck;
    /** The UltraBoost die of the special roll of event 6, on every level (FR-S-08). */
    private Dice specialRollDie;
    /** Event 6 was drawn: the next roll is the special roll. */
    private boolean specialRollPending;
    /** The special roll let a piece move: the next move is the special move. */
    private boolean specialMovePending;
    /** The strategy to restore after the special roll. */
    private MovementStrategy strategyBeforeSpecialRoll;
    /** The regular die of the move that started an event; it decides the turn afterwards. */
    private int eventTurnRoll;
    /** Event 2: the piece that landed on the Surprise square, and the pieces to choose from. */
    private Piece surprisePiece;
    private List<Piece> surpriseTargets = List.of();

    /**
     * Starts a game with the dice of its level, a new random board and the questions of the
     * team's questions file (FR-Q-01, FR-Q-03): a move onto a Question square asks one.
     *
     * @param config the setup chosen by the players
     * @throws UnsupportedOperationException if the board for the difficulty is not built yet
     * @throws IllegalStateException if the questions file is missing or has a bad row
     */
    public Game(GameConfig config) {
        this(config, diceOfLevel(config), new Random(), QuestionLoader.loadDefault(new Random()));
    }

    /**
     * Starts a game whose only die is the given step die. Tests use it with a scripted
     * die to play an exact sequence of rolls.
     *
     * @param config  the setup chosen by the players
     * @param stepDie the die to roll for the number of steps
     * @param random  random source for the board's random squares; pass a seeded
     *                {@code Random} in tests to get the same board every time
     * @throws UnsupportedOperationException if the board for the difficulty is not built yet
     */
    public Game(GameConfig config, Dice stepDie, Random random) {
        this(config, stepDie == null ? null : new DiceSet(stepDie, null), random);
    }

    /**
     * Starts a game that asks no questions: a piece on a Question square is treated like on
     * any other square. Rule tests use it.
     *
     * @param config the setup chosen by the players
     * @param dice   the dice to roll, normally from {@link DiceFactory#createDice(Random)}
     * @param random random source for the board's random squares; pass a seeded
     *               {@code Random} in tests to get the same board every time
     */
    public Game(GameConfig config, DiceSet dice, Random random) {
        this(config, dice, random, null);
    }

    /**
     * Starts a game.
     *
     * @param config       the setup chosen by the players
     * @param dice         the dice to roll, normally from {@link DiceFactory#createDice(Random)}
     * @param random       random source for the board's random squares; pass a seeded
     *                     {@code Random} in tests to get the same board every time
     * @param questionBank the questions asked on Question squares (FR-Q-03, FR-Q-04), or
     *                     {@code null} for a game that asks none
     */
    public Game(GameConfig config, DiceSet dice, Random random, QuestionBank questionBank) {
        if (config == null || dice == null || random == null) {
            throw new IllegalArgumentException("config, dice and random must not be null");
        }
        this.questionBank = questionBank;
        this.config = config;
        this.dice = dice;
        this.board = BoardFactory.createBoard(config.getDifficulty(), random);
        List<Player> list = new ArrayList<>();
        for (int i = 0; i < config.getPlayerCount(); i++) {
            list.add(new Player(config.getPlayerNames().get(i), config.getPlayerColors().get(i)));
        }
        this.players = Collections.unmodifiableList(list);
        this.moveService = new MoveService(board, players, MovementStrategy.forDice(dice));
        this.questionEffect = new QuestionEffect(board, moveService.getDoubleBlockRules(),
                moveService.getCaptureRules());
        this.turnManager = new TurnManager(players.size());
        this.ranking = new Ranking(players);
        this.surpriseEffect = new SurpriseEffect(board, players,
                moveService.getDoubleBlockRules(), moveService.getCaptureRules());
        this.surpriseDeck = new SurpriseDeck(random);
        // The Hard level's factory creates the UltraBoost die (Factory Method, A. Hassan).
        this.specialRollDie = DiceFactory.forDifficulty(Difficulty.HARD).createDice(random)
                .getMultiplierDie().orElseThrow();
    }

    /** The factory of the chosen level creates the dice (Factory Method, FR-G-06). */
    private static DiceSet diceOfLevel(GameConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        return DiceFactory.forDifficulty(config.getDifficulty()).createDice(new Random());
    }

    /**
     * Rolls the dice for the current player: the regular die and, on Medium and Hard, the
     * multiplier die. The six rules use the regular die only (FR-G-12, FR-G-14).
     * After Surprise event 6 this is the special roll instead ({@link #isSpecialRollPending()}).
     *
     * @return the values, the pieces that may move, and what happens next
     * @throws IllegalStateException if the game is not waiting for a roll
     */
    public RollResult roll() {
        requirePhase(Phase.WAITING_FOR_ROLL);
        if (specialRollPending) {
            return specialRoll();
        }
        Player roller = getCurrentPlayer();
        lastRoll = dice.getStepDie().roll();
        int multiplier = dice.getMultiplierDie().map(Dice::roll).orElse(DiceRoll.NO_MULTIPLIER);
        lastDiceRoll = new DiceRoll(lastRoll, multiplier);
        List<Piece> movable = moveService.legalMoves(roller, lastDiceRoll);
        TurnManager.Outcome outcome = turnManager.afterRoll(lastRoll, !movable.isEmpty());
        if (outcome == TurnManager.Outcome.CHOOSE_PIECE) {
            legalMoves = List.copyOf(movable);
            phase = Phase.WAITING_FOR_MOVE;
        } else {
            legalMoves = List.of();
        }
        RollResult result = new RollResult(roller, lastRoll, legalMoves, outcome, multiplier);
        for (GameListener listener : List.copyOf(listeners)) {
            listener.diceRolled(this, result);
        }
        return result;
    }

    /**
     * Moves one of the current player's pieces by the last roll.
     * Afterwards, check {@link #getPhase()} and {@link #getCurrentPlayer()}: after a six the
     * same player rolls again, otherwise the turn has passed. If the move finished the
     * player's last piece, the player gets a place in {@link #getRanking()} and the turn
     * passes even after a six; if only one player is left, the game is over.
     *
     * @param piece one of {@link #getLegalMoves()}
     * @return what happened, including captured pieces
     * @throws IllegalStateException    if the game is not waiting for a move
     * @throws IllegalArgumentException if the piece is not one of the legal moves
     */
    public MoveResult move(Piece piece) {
        requirePhase(Phase.WAITING_FOR_MOVE);
        if (piece == null || !legalMoves.contains(piece)) {
            throw new IllegalArgumentException(piece + " cannot move now");
        }
        Player mover = getCurrentPlayer();
        MoveResult result = moveService.apply(piece, lastDiceRoll);
        legalMoves = List.of();
        // The special move of event 6 is a secondary move: it starts no event (FR-S-09) and
        // the turn goes on as after the move that started the event.
        boolean specialMove = specialMovePending;
        int turnRoll = specialMove ? eventTurnRoll : lastRoll;
        if (specialMove) {
            endSpecialRoll();
        }
        SurpriseResult surprise = null;
        if (mover.hasWon(board)) {
            playerFinished(mover);
        } else if (!specialMove && piece.getSquare(board) instanceof SurpriseSquare) {
            surprise = startSurprise(mover, piece, turnRoll);              // FR-S-01
        } else {
            turnManager.afterMove(turnRoll);
            phase = Phase.WAITING_FOR_ROLL;
            if (!specialMove) {
                askIfOnQuestionSquare(mover, piece);
            }
        }
        for (GameListener listener : List.copyOf(listeners)) {
            listener.pieceMoved(this, mover, result);
        }
        if (surprise != null) {
            notifySurprise(surprise);
        }
        if (phase == Phase.GAME_OVER) {
            for (GameListener listener : List.copyOf(listeners)) {
                listener.gameOver(this);
            }
        }
        return result;
    }

    /**
     * Registers an observer that is told about every roll and move and about the end of
     * the game. Adding the same listener twice has no effect.
     *
     * @param listener the observer to add
     */
    public void addListener(GameListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener must not be null");
        }
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Stops telling this observer about the game, e.g. when the player leaves the game.
     *
     * @param listener the observer to remove
     */
    public void removeListener(GameListener listener) {
        listeners.remove(listener);
    }

    // ---- Surprise events (FR-S-01..09) ----------------------------------------------------

    /**
     * Surprise event 2 (FR-S-04, Ludo V2): the current player chooses the opponent piece to
     * push back. A regular die is rolled and the piece moves back half the roll, rounded up.
     * Afterwards the turn goes on as after the move that started the event.
     *
     * @param target one of {@link #getSurpriseTargets()}
     * @return what the event did
     * @throws IllegalStateException    if the game is not waiting for a surprise target
     * @throws IllegalArgumentException if the piece cannot be chosen; nothing changes then
     */
    public SurpriseResult chooseSurpriseTarget(Piece target) {
        requirePhase(Phase.WAITING_FOR_SURPRISE_TARGET);
        if (target == null || !surpriseTargets.contains(target)) {
            throw new IllegalArgumentException(target + " cannot be chosen for this event");
        }
        Player chooser = getCurrentPlayer();
        int roll = dice.getStepDie().roll();
        SurpriseResult result = surpriseEffect.moveOpponentBack(chooser, surprisePiece, target,
                roll);
        surprisePiece = null;
        surpriseTargets = List.of();
        finishTurnAfterEvent(chooser, eventTurnRoll);
        notifySurprise(result);
        return result;
    }

    /**
     * @return the opponent pieces the current player may choose for event 2 (read-only);
     *         empty unless the game is waiting for a surprise target
     */
    public List<Piece> getSurpriseTargets() {
        return surpriseTargets;
    }

    /**
     * Where a piece of the current player would end with the last roll (used by the
     * computer player to compare moves).
     *
     * @param piece a piece of the current player
     * @return its progress after the move, or empty if it cannot move or no move is awaited
     */
    public OptionalInt targetProgress(Piece piece) {
        if (phase != Phase.WAITING_FOR_MOVE || piece == null || lastDiceRoll == null) {
            return OptionalInt.empty();
        }
        return moveService.targetProgress(piece, lastDiceRoll);
    }

    /** @return true if Surprise event 6 was drawn and the next roll is the special roll */
    public boolean isSpecialRollPending() {
        return specialRollPending;
    }

    /** @return true if the special roll let a piece move and that move is awaited */
    public boolean isSpecialMovePending() {
        return specialMovePending;
    }

    /** Package-private, for tests: the deck to draw the next events from. */
    void setSurpriseDeck(SurpriseDeck deck) {
        if (deck == null) {
            throw new IllegalArgumentException("deck must not be null");
        }
        this.surpriseDeck = deck;
    }

    /** Package-private, for tests: the UltraBoost die of the special roll. */
    void setSpecialRollDie(Dice die) {
        if (die == null) {
            throw new IllegalArgumentException("die must not be null");
        }
        this.specialRollDie = die;
    }

    /**
     * Draws a Surprise event for the piece that has just landed on a Surprise square and
     * applies it (FR-S-02..08). Called before the turn moves on.
     *
     * @return the report, or {@code null} while event 2 waits for the player's choice
     */
    private SurpriseResult startSurprise(Player mover, Piece piece, int turnRoll) {
        eventTurnRoll = turnRoll;
        SurpriseEvent event = surpriseDeck.draw();
        SurpriseResult result;
        switch (event) {
            case GO_TO_FINISH:
                result = surpriseEffect.goToFinish(mover, piece);
                break;
            case MOVE_OPPONENT_BACK:
                List<Piece> targets = surpriseEffect.eligibleTargets(mover);
                if (!targets.isEmpty()) {
                    surprisePiece = piece;
                    surpriseTargets = List.copyOf(targets);
                    phase = Phase.WAITING_FOR_SURPRISE_TARGET;
                    return null;
                }
                result = surpriseEffect.noMove(event, mover, piece);   // no eligible piece
                break;
            case BACK_TO_CASTLE:
                result = surpriseEffect.backToCastle(mover, piece);
                break;
            case BACK_THREE:
                result = surpriseEffect.backThree(mover, piece);
                break;
            case LOSE_NEXT_TURN:
                turnManager.loseNextTurn(players.indexOf(mover),
                        turnRoll == TurnManager.BONUS_ROLL);
                phase = Phase.WAITING_FOR_ROLL;
                return surpriseEffect.noMove(event, mover, piece);
            case SPECIAL_ROLL:
                specialRollPending = true;                           // same player rolls now
                phase = Phase.WAITING_FOR_ROLL;
                return surpriseEffect.noMove(event, mover, piece);
            default:
                throw new IllegalStateException("unknown event " + event);
        }
        finishTurnAfterEvent(mover, turnRoll);
        return result;
    }

    /**
     * After an event that moved a piece: the player is ranked if all pieces are home
     * (event 1, FR-M-12), otherwise the turn goes on as after the triggering move.
     */
    private void finishTurnAfterEvent(Player mover, int turnRoll) {
        if (mover.hasWon(board) && !ranking.isRanked(mover)) {
            playerFinished(mover);
        } else {
            turnManager.afterMove(turnRoll);
            phase = Phase.WAITING_FOR_ROLL;
        }
    }

    /**
     * Surprise event 6 (FR-S-08): a roll of the regular die and the UltraBoost die on any
     * level, moving regular &times; (N &minus; 1) with {@link MultiplierMovement}. It is not
     * counted for the three-sixes rule (FR-G-14), a 6 on it gives no further roll, and the
     * strategy of the level is restored as soon as the roll is resolved.
     */
    private RollResult specialRoll() {
        specialRollPending = false;
        Player roller = getCurrentPlayer();
        lastRoll = dice.getStepDie().roll();
        int multiplier = specialRollDie.roll();
        lastDiceRoll = new DiceRoll(lastRoll, multiplier);
        strategyBeforeSpecialRoll = moveService.getMovementStrategy();
        moveService.setMovementStrategy(new MultiplierMovement());   // Strategy swapped at run time
        List<Piece> movable = moveService.legalMoves(roller, lastDiceRoll);
        TurnManager.Outcome outcome;
        if (movable.isEmpty()) {
            endSpecialRoll();
            legalMoves = List.of();
            outcome = turnManager.afterMove(eventTurnRoll);
            phase = Phase.WAITING_FOR_ROLL;
        } else {
            specialMovePending = true;
            legalMoves = List.copyOf(movable);
            outcome = TurnManager.Outcome.CHOOSE_PIECE;
            phase = Phase.WAITING_FOR_MOVE;
        }
        RollResult result = new RollResult(roller, lastRoll, legalMoves, outcome, multiplier);
        for (GameListener listener : List.copyOf(listeners)) {
            listener.diceRolled(this, result);
        }
        return result;
    }

    /** Ends the special roll and gives the level's movement strategy back. */
    private void endSpecialRoll() {
        specialMovePending = false;
        if (strategyBeforeSpecialRoll != null) {
            moveService.setMovementStrategy(strategyBeforeSpecialRoll);
            strategyBeforeSpecialRoll = null;
        }
    }

    private void notifySurprise(SurpriseResult result) {
        for (GameListener listener : List.copyOf(listeners)) {
            listener.surpriseEventApplied(this, result);
        }
    }

    /**
     * Applies the effect of an answered question to the piece that landed on the Question
     * square (FR-Q-06..09): forward 1/2/3 steps for a correct Easy/Medium/Hard answer, back
     * as many for a wrong one, stopping at the owner's Start square and before a Double
     * Block, with no move past the finish and a possible capture where it lands.
     * <p>
     * <b>Integration (question flow, FR-Q-03..05).</b> Call it after {@link #move(Piece)}
     * reported that the piece landed on a {@link QuestionSquare} and the player answered,
     * and before the next {@link #roll()}. Pass the square's level
     * ({@link QuestionSquare#getLevel()}). The effect is a secondary move: it never starts a
     * new Question or Surprise event (FR-Q-09) and does not change whose turn it is. Turn
     * order and who may answer (FR-G-15) stay with the question flow.
     * <p>
     * Listeners are told through {@link GameListener#questionEffectApplied}; if the move
     * finishes the owner's last piece the ranking is updated as after a normal move.
     *
     * @param piece   the piece standing on the Question square
     * @param level   the level of the question that was answered
     * @param correct true if the answer was correct
     * @return what the effect did
     * @throws IllegalStateException    if the game is not waiting for a roll (a move is
     *                                  pending or the game is over)
     * @throws IllegalArgumentException if piece or level is null, the piece is not in this
     *                                  game, or it is in its castle or finished
     */
    public QuestionEffectResult applyQuestionEffect(Piece piece, QuestionLevel level,
                                                    boolean correct) {
        requirePhase(Phase.WAITING_FOR_ROLL);
        return applyEffect(piece, level, correct);
    }

    /**
     * A primary move that ends on a Question square asks a question of the square's level
     * (FR-Q-03, FR-Q-04). Only {@link #move(Piece)} calls this, so a question effect never
     * asks another question (FR-Q-09).
     */
    private void askIfOnQuestionSquare(Player mover, Piece piece) {
        if (questionBank != null && piece.getSquare(board) instanceof QuestionSquare square) {
            askedQuestion = new AskedQuestion(mover, piece, questionBank.pick(square.getLevel()));
            phase = Phase.WAITING_FOR_ANSWER;
        }
    }

    /**
     * Answers the question asked after the last move (FR-Q-05) and applies its effect to the
     * piece on the Question square (FR-Q-06..09, see {@link #applyQuestionEffect}). Then the
     * game waits for the next roll, or is over if the effect finished the last player.
     *
     * @param chosenIndex the option the player chose, 0 to 3
     * @return whether the answer was correct and what the effect did
     * @throws IllegalStateException    if no question is waiting for an answer
     * @throws IllegalArgumentException if the index is not an option; nothing changes then
     */
    public QuestionAnswer answerQuestion(int chosenIndex) {
        requirePhase(Phase.WAITING_FOR_ANSWER);
        AskedQuestion asked = askedQuestion;
        boolean correct = asked.question().isCorrect(chosenIndex);
        askedQuestion = null;
        phase = Phase.WAITING_FOR_ROLL;
        for (GameListener listener : List.copyOf(listeners)) {
            listener.questionAnswered(this, asked, chosenIndex);
        }
        QuestionEffectResult effect = applyEffect(asked.piece(), asked.level(), correct);
        return new QuestionAnswer(asked, chosenIndex, correct, effect);
    }

    /** @return the question waiting for an answer, or {@code null} if there is none */
    public AskedQuestion getAskedQuestion() {
        return askedQuestion;
    }

    private QuestionEffectResult applyEffect(Piece piece, QuestionLevel level, boolean correct) {
        Player owner = ownerOf(piece);
        QuestionEffectResult result = questionEffect.apply(piece, level, correct);
        if (owner.hasWon(board) && !ranking.isRanked(owner)) {
            playerFinished(owner);
        }
        for (GameListener listener : List.copyOf(listeners)) {
            listener.questionEffectApplied(this, result);
        }
        if (phase == Phase.GAME_OVER) {
            for (GameListener listener : List.copyOf(listeners)) {
                listener.gameOver(this);
            }
        }
        return result;
    }

    private Player ownerOf(Piece piece) {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        for (Player player : players) {
            if (player.getPieces().contains(piece)) {
                return player;
            }
        }
        throw new IllegalArgumentException(piece + " is not in this game");
    }

    /**
     * Gives the player who has just finished all pieces the next place (FR-M-12),
     * and ends the game if only one player is left, who takes the last place (FR-M-13).
     */
    private void playerFinished(Player player) {
        ranking.recordFinish(player);
        List<Player> stillPlaying = ranking.getPlayersStillPlaying();
        if (stillPlaying.size() == 1) {
            ranking.recordFinish(stillPlaying.get(0));
            phase = Phase.GAME_OVER;
        } else {
            turnManager.markFinished(players.indexOf(player));
            phase = Phase.WAITING_FOR_ROLL;
        }
    }

    /** @return the setup this game was started with */
    public GameConfig getConfig() {
        return config;
    }

    /** @return the board of this game */
    public Board getBoard() {
        return board;
    }

    /**
     * @return the dice of this game: the step die and, on Medium and Hard, the multiplier
     *         die (FR-G-06)
     */
    public DiceSet getDice() {
        return dice;
    }

    /** @return the players in turn order (read-only) */
    public List<Player> getPlayers() {
        return players;
    }

    /**
     * @return the player whose turn it is; once the game is over, the player who made the
     *         last move
     */
    public Player getCurrentPlayer() {
        return players.get(turnManager.getCurrentPlayerIndex());
    }

    /** @return what the game is waiting for */
    public Phase getPhase() {
        return phase;
    }

    /** @return the most recent roll of the regular die, or 0 before the first roll */
    public int getLastRoll() {
        return lastRoll;
    }

    /**
     * @return the most recent roll of the regular and multiplier dice, or {@code null}
     *         before the first roll
     */
    public DiceRoll getLastDiceRoll() {
        return lastDiceRoll;
    }

    /** @return the strategy this game uses to turn a roll into steps (FR-G-10, FR-G-11) */
    public MovementStrategy getMovementStrategy() {
        return moveService.getMovementStrategy();
    }

    /** @return the Double Blocks on the board now, for the board view (FR-M-06, FR-UI-07) */
    public List<DoubleBlock> getDoubleBlocks() {
        return moveService.getDoubleBlockRules().getBlocks();
    }

    /**
     * @param piece a piece on the board
     * @return how many steps the last roll gives this piece, before the movement rules are
     *         checked (the side panel can show regular &times; (N &minus; 1), FR-G-11)
     * @throws IllegalStateException    if nothing has been rolled yet
     * @throws IllegalArgumentException if the piece is null or still in its castle
     */
    public int stepsFor(Piece piece) {
        if (lastDiceRoll == null) {
            throw new IllegalStateException("no roll yet");
        }
        return moveService.stepsFor(piece, lastDiceRoll);
    }

    /** @return the pieces the current player may move now; empty unless waiting for a move */
    public List<Piece> getLegalMoves() {
        return legalMoves;
    }

    /** @return true once only one player has not finished (SRS FR-M-13) */
    public boolean isOver() {
        return phase == Phase.GAME_OVER;
    }

    /**
     * @return the player in first place, or {@code null} until a player has finished.
     *         With three or four players the winner is known before the game is over.
     */
    public Player getWinner() {
        return ranking.getFirstPlace();
    }

    /**
     * @return the finishing order (SRS FR-M-12); complete once {@link #isOver()} is true.
     *         The results screen reads {@link Ranking#getStandings()}.
     */
    public Ranking getRanking() {
        return ranking;
    }

    /**
     * Bonus, Exercise 7 (Match Report): read-only, for counting turns.
     *
     * @return how many times the turn has passed since the game began (see
     *         {@link TurnManager#getTurnNumber()})
     */
    public int getTurnNumber() {
        return turnManager.getTurnNumber();
    }

    /**
     * Bonus, Exercise 7 (Match Report): read-only.
     *
     * @param player a player of this game
     * @return the turn opportunities the player lost to Surprise event 5 (see
     *         {@link TurnManager#getSkippedTurns(int)})
     * @throws IllegalArgumentException if the player is not in this game
     */
    public int getSkippedTurns(Player player) {
        int index = players.indexOf(player);
        if (index < 0) {
            throw new IllegalArgumentException(player + " is not in this game");
        }
        return turnManager.getSkippedTurns(index);
    }

    private void requirePhase(Phase expected) {
        if (phase != expected) {
            throw new IllegalStateException("expected " + expected + " but the game is " + phase);
        }
    }
}
