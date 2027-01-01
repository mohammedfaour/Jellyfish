package Model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts what every player does in one match, for the Advanced Match Report (bonus,
 * Exercise 7). <b>Observer pattern:</b> it is a {@link GameListener} of exactly one game and
 * only counts the events the game reports; it never changes the game. How each number is
 * counted is described in {@link PlayerMatchStats}.
 * <ul>
 *   <li>Every match gets a new recorder ({@link #observe}), so nothing is carried over from
 *       an earlier match.</li>
 *   <li>Events of another game are ignored, and so is everything after the game is over: the
 *       report of a finished match cannot change.</li>
 *   <li>The game reports every event once, and a listener cannot be added twice, so no event
 *       is counted twice.</li>
 * </ul>
 */
public final class MatchRecorder implements GameListener {

    /** The counts of one player while the match goes on. */
    private static final class Counts {
        int captures;
        int timesCaptured;
        int rightAnswers;
        int wrongAnswers;
        int turnsPlayed;
        int sixesRolled;
        final Map<SurpriseEvent, Integer> surprises = new EnumMap<>(SurpriseEvent.class);
    }

    private final Game game;
    private final Map<Player, Counts> counts = new LinkedHashMap<>();
    /**
     * The turn number after the last event. A roll belongs to this turn: the game may pass the
     * turn during the roll itself (no legal move), before it tells its listeners.
     */
    private int turnSeen;
    /** The turn of the last roll that was counted; another turn means a new turn began. */
    private int lastCountedTurn = -1;
    private boolean over;
    /** Taken when the game ends, so the report stays the same afterwards. */
    private Map<Player, Integer> skippedAtEnd;

    private MatchRecorder(Game game) {
        this.game = game;
        this.turnSeen = game.getTurnNumber();
        for (Player player : game.getPlayers()) {
            counts.put(player, new Counts());
        }
    }

    /**
     * Starts counting a new match.
     *
     * @param game a game that has not started yet (or the counts begin from now)
     * @return the recorder, already observing the game
     * @throws IllegalArgumentException if game is null
     */
    public static MatchRecorder observe(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        MatchRecorder recorder = new MatchRecorder(game);
        game.addListener(recorder);
        return recorder;
    }

    private boolean ignores(Game source) {
        return source != game || over;
    }

    @Override
    public void diceRolled(Game source, RollResult roll) {
        if (ignores(source)) {
            return;
        }
        Counts player = counts.get(roll.player());
        if (turnSeen != lastCountedTurn) {            // the first roll of a turn
            lastCountedTurn = turnSeen;
            player.turnsPlayed++;
        }
        if (roll.value() == TurnManager.BONUS_ROLL) {
            player.sixesRolled++;
        }
        turnSeen = source.getTurnNumber();
    }

    @Override
    public void pieceMoved(Game source, Player mover, MoveResult result) {
        if (!ignores(source)) {
            captured(mover, result.captured());
            turnSeen = source.getTurnNumber();
        }
    }

    @Override
    public void questionAnswered(Game source, AskedQuestion asked, int chosenIndex) {
        if (ignores(source)) {
            return;
        }
        Counts player = counts.get(asked.player());
        if (asked.question().isCorrect(chosenIndex)) {
            player.rightAnswers++;
        } else {
            player.wrongAnswers++;
        }
    }

    @Override
    public void questionEffectApplied(Game source, QuestionEffectResult result) {
        if (!ignores(source)) {
            captured(ownerOf(result.piece()), result.captured());
        }
    }

    @Override
    public void surpriseEventApplied(Game source, SurpriseResult result) {
        if (ignores(source)) {
            return;
        }
        counts.get(result.player()).surprises.merge(result.event(), 1, Integer::sum);
        if (result.movedPiece() != null) {   // event 2 moves an opponent's piece: its owner captures
            captured(ownerOf(result.movedPiece()), result.captured());
        }
        turnSeen = source.getTurnNumber();   // event 2 passes the turn after the choice
    }

    @Override
    public void gameOver(Game source) {
        if (ignores(source)) {
            return;
        }
        skippedAtEnd = skippedTurns();
        over = true;
    }

    private void captured(Player capturer, List<Piece> victims) {
        for (Piece victim : victims) {
            counts.get(capturer).captures++;
            counts.get(ownerOf(victim)).timesCaptured++;
        }
    }

    private Player ownerOf(Piece piece) {
        for (Player player : game.getPlayers()) {
            if (player.getColor() == piece.getColor()) {
                return player;
            }
        }
        throw new IllegalArgumentException(piece + " is not in this game");
    }

    private Map<Player, Integer> skippedTurns() {
        Map<Player, Integer> skipped = new LinkedHashMap<>();
        for (Player player : game.getPlayers()) {
            skipped.put(player, game.getSkippedTurns(player));
        }
        return skipped;
    }

    /** @return true once the game is over; from then on nothing more is counted */
    public boolean isOver() {
        return over;
    }

    /**
     * Makes the report. After the game is over every call gives an equal report.
     *
     * @param seconds the game time, as shown on the results screen
     * @return the report: the players in the order of their places, unplaced players last
     */
    public MatchReport report(int seconds) {
        Map<Player, Integer> skipped = over ? skippedAtEnd : skippedTurns();
        List<Player> order = new ArrayList<>();
        Map<Player, Integer> places = new LinkedHashMap<>();
        for (Standing standing : game.getRanking().getStandings()) {
            order.add(standing.player());
            places.put(standing.player(), standing.rank());
        }
        for (Player player : game.getPlayers()) {
            if (!order.contains(player)) {
                order.add(player);
            }
        }
        List<PlayerMatchStats> players = new ArrayList<>();
        for (Player player : order) {
            Counts c = counts.get(player);
            players.add(new PlayerMatchStats(player.getName(), player.getColor(),
                    game.getConfig().getPlayerType(player.getColor()), places.getOrDefault(player, 0),
                    player.getFinishedPieceCount(game.getBoard()), c.captures, c.timesCaptured,
                    c.rightAnswers, c.wrongAnswers, c.turnsPlayed, c.sixesRolled, skipped.get(player),
                    c.surprises));
        }
        return new MatchReport(game.getConfig().getDifficulty(), seconds, over, players);
    }
}
