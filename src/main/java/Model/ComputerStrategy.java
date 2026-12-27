package Model;

import java.util.Random;

/**
 * How the computer plays for a player (bonus).
 * <p>
 * <b>Strategy pattern.</b> The game controller does not know how the computer decides: it
 * asks the strategy of the player whose turn it is to choose a piece, an opponent's piece
 * for Surprise event 2, or the answer to a question. {@link EasyComputer} and
 * {@link SmartComputer} are the two strategies; adding a level means adding a class.
 * <p>
 * A strategy only chooses. The choice is then passed to the game in the usual way
 * ({@link Game#move(Piece)}, {@link Game#chooseSurpriseTarget(Piece)},
 * {@link Game#answerQuestion(int)}), so the computer follows exactly the same rules as a
 * person.
 */
public interface ComputerStrategy {

    /**
     * @param game a game that waits for the current player to move
     *             ({@link Game.Phase#WAITING_FOR_MOVE})
     * @return one of {@link Game#getLegalMoves()}
     */
    Piece choosePiece(Game game);

    /**
     * @param game a game that waits for the current player to choose an opponent's piece
     *             ({@link Game.Phase#WAITING_FOR_SURPRISE_TARGET})
     * @return one of {@link Game#getSurpriseTargets()}
     */
    Piece chooseSurpriseTarget(Game game);

    /**
     * @param question the question the computer must answer
     * @return the index (0-3) of the option the computer chooses
     */
    int chooseAnswer(Question question);

    /**
     * @param type   who plays: one of the computer levels
     * @param random random source of the strategy (a fixed seed gives the same choices)
     * @return the strategy of this computer level
     * @throws IllegalArgumentException if type is {@link PlayerType#HUMAN} or null
     */
    static ComputerStrategy forType(PlayerType type, Random random) {
        if (type == null || !type.isComputer()) {
            throw new IllegalArgumentException("not a computer player: " + type);
        }
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        return type == PlayerType.COMPUTER_SMART ? new SmartComputer(random) : new EasyComputer(random);
    }

    /**
     * Answers right with the given chance and otherwise picks one of the three wrong options.
     *
     * @param question the question
     * @param chance   the chance of a right answer, 0 to 1
     * @param random   random source
     * @return the index (0-3) of the chosen option
     */
    static int answerWithChance(Question question, double chance, Random random) {
        if (question == null) {
            throw new IllegalArgumentException("question must not be null");
        }
        if (random.nextDouble() < chance) {
            return question.getCorrectIndex();
        }
        int wrong = random.nextInt(Question.OPTION_COUNT - 1);
        return wrong >= question.getCorrectIndex() ? wrong + 1 : wrong;
    }
}
