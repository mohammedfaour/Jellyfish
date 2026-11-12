package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * One game of Ludo: the board, the players and their pieces, the die, and whose turn it
 * is. This is the object the controller talks to.
 * <p>
 * A turn is a loop of {@link #roll()} and, when the roll lets a piece move,
 * {@link #move(Piece)}. {@link #getPhase()} tells which of the two is expected next:
 * <pre>
 *   WAITING_FOR_ROLL --roll()--&gt; WAITING_FOR_MOVE --move()--&gt; WAITING_FOR_ROLL
 *         (no piece can move: stays WAITING_FOR_ROLL)       (a player won: GAME_OVER)
 * </pre>
 * The movement rules are in {@link MoveService} and the turn rules in {@link TurnManager}.
 * The game ends as soon as one player has all four pieces on the finish square.
 */
public class Game {

    /** What the game is waiting for. */
    public enum Phase {
        /** The current player must roll the die. */
        WAITING_FOR_ROLL,
        /** The current player must choose one of {@link #getLegalMoves()} to move. */
        WAITING_FOR_MOVE,
        /** A player has won; no more rolls or moves. */
        GAME_OVER
    }

    private final GameConfig config;
    private final Board board;
    private final List<Player> players;
    private final Dice dice;
    private final MoveService moveService;
    private final TurnManager turnManager;

    private Phase phase = Phase.WAITING_FOR_ROLL;
    private int lastRoll;
    private List<Piece> legalMoves = List.of();
    private Player winner;

    /**
     * Starts a game with a regular die and a new random board.
     *
     * @param config the setup chosen by the players
     * @throws UnsupportedOperationException if the board for the difficulty is not built yet
     */
    public Game(GameConfig config) {
        this(config, new RegularDie(), new Random());
    }

    /**
     * Starts a game.
     *
     * @param config the setup chosen by the players
     * @param dice   the die to roll
     * @param random random source for the board's random squares; pass a seeded
     *               {@code Random} in tests to get the same board every time
     * @throws UnsupportedOperationException if the board for the difficulty is not built yet
     */
    public Game(GameConfig config, Dice dice, Random random) {
        if (config == null || dice == null || random == null) {
            throw new IllegalArgumentException("config, dice and random must not be null");
        }
        this.config = config;
        this.dice = dice;
        this.board = BoardFactory.createBoard(config.getDifficulty(), random);
        List<Player> list = new ArrayList<>();
        for (int i = 0; i < config.getPlayerCount(); i++) {
            list.add(new Player(config.getPlayerNames().get(i), config.getPlayerColors().get(i)));
        }
        this.players = Collections.unmodifiableList(list);
        this.moveService = new MoveService(board, players);
        this.turnManager = new TurnManager(players.size());
    }

    /**
     * Rolls the die for the current player.
     *
     * @return the value, the pieces that may move, and what happens next
     * @throws IllegalStateException if the game is not waiting for a roll
     */
    public RollResult roll() {
        requirePhase(Phase.WAITING_FOR_ROLL);
        Player roller = getCurrentPlayer();
        lastRoll = dice.roll();
        List<Piece> movable = moveService.legalMoves(roller, lastRoll);
        TurnManager.Outcome outcome = turnManager.afterRoll(lastRoll, !movable.isEmpty());
        if (outcome == TurnManager.Outcome.CHOOSE_PIECE) {
            legalMoves = List.copyOf(movable);
            phase = Phase.WAITING_FOR_MOVE;
        } else {
            legalMoves = List.of();
        }
        return new RollResult(roller, lastRoll, legalMoves, outcome);
    }

    /**
     * Moves one of the current player's pieces by the last roll.
     * Afterwards, check {@link #getPhase()} and {@link #getCurrentPlayer()}: after a six the
     * same player rolls again, otherwise the turn has passed.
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
        MoveResult result = moveService.apply(piece, lastRoll);
        legalMoves = List.of();
        if (mover.hasWon(board)) {
            winner = mover;
            phase = Phase.GAME_OVER;
        } else {
            turnManager.afterMove(lastRoll);
            phase = Phase.WAITING_FOR_ROLL;
        }
        return result;
    }

    /** @return the setup this game was started with */
    public GameConfig getConfig() {
        return config;
    }

    /** @return the board of this game */
    public Board getBoard() {
        return board;
    }

    /** @return the players in turn order (read-only) */
    public List<Player> getPlayers() {
        return players;
    }

    /** @return the player whose turn it is (the winner once the game is over) */
    public Player getCurrentPlayer() {
        return players.get(turnManager.getCurrentPlayerIndex());
    }

    /** @return what the game is waiting for */
    public Phase getPhase() {
        return phase;
    }

    /** @return the most recent roll, or 0 before the first roll */
    public int getLastRoll() {
        return lastRoll;
    }

    /** @return the pieces the current player may move now; empty unless waiting for a move */
    public List<Piece> getLegalMoves() {
        return legalMoves;
    }

    /** @return true once a player has won */
    public boolean isOver() {
        return phase == Phase.GAME_OVER;
    }

    /** @return the player who won, or {@code null} while the game is running */
    public Player getWinner() {
        return winner;
    }

    private void requirePhase(Phase expected) {
        if (phase != expected) {
            throw new IllegalStateException("expected " + expected + " but the game is " + phase);
        }
    }
}
