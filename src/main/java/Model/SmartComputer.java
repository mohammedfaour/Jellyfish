package Model;

import java.util.List;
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
        Board board = game.getBoard();
        OptionalInt target = game.targetProgress(piece);
        if (target.isEmpty()) {
            return Integer.MIN_VALUE / 2; // cannot move: never chosen while another piece can
        }
        int to = target.getAsInt();
        int score = to; // one point per step of progress
        if (to == board.getFinishProgress(piece.getColor())) {
            return score + FINISH;
        }
        if (piece.isInCastle()) {
            score += LEAVE_CASTLE;
        }
        Square landing = board.getSquareAtProgress(piece.getColor(), to);
        boolean safe = landing.isProtected() || !isRouteSquare(board, landing);
        if (!safe && loneOpponentOn(game, piece, landing)) {
            score += CAPTURE;
        }
        if (safe) {
            score += SAFE;
        } else if (threatened(game, piece.getColor(), landing)) {
            score += DANGER;
        }
        Square now = piece.getSquare(board);
        if (now != null && !now.isProtected() && isRouteSquare(board, now)
                && threatened(game, piece.getColor(), now)) {
            score += ESCAPE;
        }
        return score;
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

    /** @return true if exactly one opponent piece stands on the square (it would be captured) */
    private static boolean loneOpponentOn(Game game, Piece mover, Square square) {
        int count = 0;
        for (Player player : game.getPlayers()) {
            if (player.getColor() == mover.getColor()) {
                continue;
            }
            for (Piece other : player.getPieces()) {
                if (other.getSquare(game.getBoard()) == square) {
                    count++;
                }
            }
        }
        return count == 1;
    }

    /**
     * @return true if an opponent piece on the route stands close enough behind the square
     *         to reach it with one roll
     */
    private static boolean threatened(Game game, PlayerColor own, Square square) {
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
                        return true;
                    }
                }
            }
        }
        return false;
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
