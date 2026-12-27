package Model;

import java.util.List;
import java.util.Random;

/**
 * The easy computer level (bonus): it moves a random piece among the legal moves, pushes
 * back a random opponent's piece, and answers half of the questions right.
 */
public class EasyComputer implements ComputerStrategy {

    /** The chance that the easy computer answers a question right. */
    public static final double RIGHT_ANSWER_CHANCE = 0.5;

    private final Random random;

    /** @param random random source (a fixed seed gives the same choices) */
    public EasyComputer(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    @Override
    public Piece choosePiece(Game game) {
        return pick(game.getLegalMoves(), "no piece can move");
    }

    @Override
    public Piece chooseSurpriseTarget(Game game) {
        return pick(game.getSurpriseTargets(), "no opponent piece can be chosen");
    }

    @Override
    public int chooseAnswer(Question question) {
        return ComputerStrategy.answerWithChance(question, RIGHT_ANSWER_CHANCE, random);
    }

    private Piece pick(List<Piece> pieces, String problem) {
        if (pieces.isEmpty()) {
            throw new IllegalStateException(problem);
        }
        return pieces.get(random.nextInt(pieces.size()));
    }
}
