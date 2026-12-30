package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Everything needed to create the same game again (bonus, Time Travel, FR-TT-01 proposed):
 * the setup, the seed of its random source and the questions it asks.
 * <p>
 * Every random thing in a game (the board, the dice, the Surprise deck and the order of the
 * questions) comes from one {@link Random} (see CLAUDE.md, determinism). Two games created
 * from the same start therefore have the same board and, as long as the players do the same
 * things, the same rolls, events and questions.
 *
 * @param seed      the seed of the game's random source
 * @param config    the setup chosen by the players
 * @param questions the questions of the game, in the order of the bank, or {@code null} for
 *                  a game that asks none
 */
public record GameStart(long seed, GameConfig config, List<Question> questions) {

    public GameStart {
        if (config == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        if (questions != null) {
            questions = List.copyOf(questions); // also rejects null questions
        }
    }

    /**
     * A start with a new random seed and the questions of a bank.
     *
     * @param config the setup chosen by the players
     * @param bank   the questions to ask, or {@code null} for none
     * @param random gives the seed; pass a seeded {@code Random} in tests
     * @return the start of a new game
     */
    public static GameStart of(GameConfig config, QuestionBank bank, Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        return new GameStart(random.nextLong(), config, questionsOf(bank));
    }

    /**
     * @param bank a question bank, or {@code null}
     * @return all its questions, level by level, each level in the bank's order; or
     *         {@code null} for no bank. A bank made of this list picks the same questions
     *         with the same random source.
     */
    static List<Question> questionsOf(QuestionBank bank) {
        if (bank == null) {
            return null;
        }
        List<Question> all = new ArrayList<>();
        for (QuestionLevel level : QuestionLevel.values()) {
            all.addAll(bank.getQuestions(level));
        }
        return all;
    }

    /** @return true if the game asks questions on Question squares */
    public boolean hasQuestions() {
        return questions != null;
    }
}
