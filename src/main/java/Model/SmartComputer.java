package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;

/**
 * The smart computer level (bonus). It gives every legal move points by a few simple
 * rules and plays the move with the most points:
 * <ol>
 *   <li>bring a piece home (finish): {@value #FINISH} points;</li>
 *   <li>capture an opponent's piece: {@value #CAPTURE} points;</li>
 *   <li>bring a piece out of the castle: {@value #LEAVE_CASTLE} points;</li>
 *   <li>end on a safe square (a protected square or the home path): {@value #SAFE} points;</li>
 *   <li>leave a square where an opponent could capture the piece: {@value #ESCAPE} points;</li>
 *   <li>end where an opponent could capture the piece on its next roll:
 *       {@value #DANGER} points (a penalty);</li>
 *   <li>(for ESCAPE and DANGER the danger is an <i>estimate by distance</i>: an opponent
 *       piece on the ring stands at most {@link #reach} squares behind. Blocks, the exact
 *       values of the dice and Arrow squares are not checked; the Smart Move Advisor checks
 *       the real rules before it warns, see {@code CaptureThreats});</li>
 *   <li>a little for every step of progress, so among equal moves the piece that is
 *       further ahead moves.</li>
 * </ol>
 * For Surprise event 2 it pushes back the opponent's piece that is furthest ahead, and it
 * answers most questions right ({@value #RIGHT_ANSWER_CHANCE}).
 */
public class SmartComputer implements ComputerStrategy {

    /** The chance that the smart computer answers a question right. */
    public static final double RIGHT_ANSWER_CHANCE = 0.8;

    static final int FINISH = 1000;
    static final int CAPTURE = 500;
    static final int LEAVE_CASTLE = 300;
    static final int SAFE = 150;
    static final int ESCAPE = 120;
    static final int DANGER = -250;

    private final Random random;

    /** @param random random source for the answers (a fixed seed gives the same answers) */
    public SmartComputer(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    @Override
    public Piece choosePiece(Game game) {
        List<Piece> legal = game.getLegalMoves();
        if (legal.isEmpty()) {
            throw new IllegalStateException("no piece can move");
        }
        Piece best = legal.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (Piece piece : legal) {
            int score = score(game, piece);
            if (score > bestScore) {
                best = piece;
                bestScore = score;
            }
        }
        return best;
    }

    /**
     * The points of moving this piece with the last roll (see the class description).
     *
     * @param game  a game that waits for the current player to move
     * @param piece one of the legal moves
     * @return the points; more is better
     */
    public int score(Game game, Piece piece) {
        Optional<MoveEvaluation> evaluation = evaluate(game, piece);
        // cannot move: never chosen while another piece can
        return evaluation.isPresent() ? evaluation.get().total() : Integer.MIN_VALUE / 2;
    }

    /**
     * The points of moving this piece with the last roll, with the reason for every part
     * (bonus, Exercise 7: the Smart Move Advisor explains its hints with them). The rules are
     * those of the class description; {@link #score} is the {@link MoveEvaluation#total()}.
     * Nothing in the game changes.
     *
     * @param game  a game that waits for the current player to move
     * @param piece a piece of the current player
     * @return the points and their reasons, or empty if the piece cannot move
     */
    public Optional<MoveEvaluation> evaluate(Game game, Piece piece) {
        Board board = game.getBoard();
        OptionalInt target = game.targetProgress(piece);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        int to = target.getAsInt();
        List<MoveEvaluation.Reason> reasons = new ArrayList<>();
        reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.PROGRESS, to, null)); // one point per step
        if (to == board.getFinishProgress(piece.getColor())) {
            reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.FINISH, FINISH, null));
            return Optional.of(new MoveEvaluation(piece, to, reasons));
        }
        if (piece.isInCastle()) {
            reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.LEAVE_CASTLE, LEAVE_CASTLE, null));
        }
        Square landing = board.getSquareAtProgress(piece.getColor(), to);
        boolean safe = landing.isProtected() || !isRouteSquare(board, landing);
        Piece victim = safe ? null : loneOpponentOn(game, piece, landing);
        if (victim != null) {
            reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.CAPTURE, CAPTURE, victim));
        }
        if (safe) {
            reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.SAFE, SAFE, null));
        } else {
            Piece threat = threatOf(game, piece.getColor(), landing);
            if (threat != null) {
                reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.DANGER, DANGER, threat));
            }
        }
        Optional<Piece> chaser = threatTo(game, piece);
        if (chaser.isPresent()) {
            reasons.add(new MoveEvaluation.Reason(MoveEvaluation.Kind.ESCAPE, ESCAPE, chaser.get()));
        }
        return Optional.of(new MoveEvaluation(piece, to, reasons));
    }

    /**
     * Where the piece stands now: an opponent piece close enough behind it to capture it with
     * its next roll, by the estimate by distance of {@link #threatOf} (the ESCAPE points).
     * A piece in its castle, on its home path or on a protected square is never in danger.
     *
     * @param game  the game
     * @param piece any piece of the game
     * @return the first such opponent piece, or empty
     */
    private Optional<Piece> threatTo(Game game, Piece piece) {
        Board board = game.getBoard();
        Square now = piece.getSquare(board);
        if (now != null && !now.isProtected() && isRouteSquare(board, now)) {
            return Optional.ofNullable(threatOf(game, piece.getColor(), now));
        }
        return Optional.empty();
    }

    /** Pushes back the opponent's piece that is furthest ahead (the most dangerous one). */
    @Override
    public Piece chooseSurpriseTarget(Game game) {
        List<Piece> targets = game.getSurpriseTargets();
        if (targets.isEmpty()) {
            throw new IllegalStateException("no opponent piece can be chosen");
        }
        Piece best = targets.get(0);
        for (Piece piece : targets) {
            if (piece.getProgress() > best.getProgress()) {
                best = piece;
            }
        }
        return best;
    }

    @Override
    public int chooseAnswer(Question question) {
        return ComputerStrategy.answerWithChance(question, RIGHT_ANSWER_CHANCE, random);
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isRouteSquare(Board board, Square square) {
        int index = square.getIndex();
        return index >= 0 && index < board.getRouteLength() && board.getRouteSquare(index) == square;
    }

    /**
     * @return the opponent piece on the square if it is the only one there (it would be
     *         captured), or null
     */
    private static Piece loneOpponentOn(Game game, Piece mover, Square square) {
        int count = 0;
        Piece lone = null;
        for (Player player : game.getPlayers()) {
            if (player.getColor() == mover.getColor()) {
                continue;
            }
            for (Piece other : player.getPieces()) {
                if (other.getSquare(game.getBoard()) == square) {
                    count++;
                    lone = other;
                }
            }
        }
        return count == 1 ? lone : null;
    }

    /**
     * An estimate by distance (the DANGER and ESCAPE points): Double Blocks, the exact values
     * of the dice and Arrow squares are not checked.
     *
     * @return the first opponent piece on the route that stands at most {@link #reach}
     *         squares behind the square along the ring, or null
     */
    private static Piece threatOf(Game game, PlayerColor own, Square square) {
        Board board = game.getBoard();
        int range = reach(board.getDifficulty());
        for (Player player : game.getPlayers()) {
            if (player.getColor() == own || game.getRanking().isRanked(player)) {
                continue;
            }
            for (Piece other : player.getPieces()) {
                Square at = other.getSquare(board);
                if (at == null || !isRouteSquare(board, at)) {
                    continue;
                }
                int index = at.getIndex();
                for (int step = 1; step <= range; step++) {
                    index = board.nextRouteIndex(index);
                    if (index == square.getIndex()) {
                        return other;
                    }
                }
            }
        }
        return null;
    }

    /** @return the most squares an opponent can move with one roll on this level */
    static int reach(Difficulty difficulty) {
        switch (difficulty) {
            case MEDIUM:
                return 12; // regular 6 x (Boost 3 - 1)
            case HARD:
                return 30; // regular 6 x (UltraBoost 6 - 1)
            case EASY:
            default:
                return 6;
        }
    }
}
