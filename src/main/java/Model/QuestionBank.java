package Model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * All the questions of the game, grouped by level (SRS FR-Q-01), and the random choice of a
 * question for a Question square (FR-Q-04).
 * <p>
 * The course asks for at least {@value #MIN_PER_LEVEL} questions of each level
 * ({@value #MIN_TOTAL} in total); {@link #meetsMinimum()} tells whether this bank does.
 * A bank needs at least one question of every level, so a question can always be asked.
 * <p>
 * A question is not asked again until all other questions of its level have been asked:
 * each level is shuffled and dealt in turn, then shuffled again.
 */
public final class QuestionBank {

    /** Minimum number of questions of each level (FR-Q-01). */
    public static final int MIN_PER_LEVEL = 10;
    /** Minimum number of questions in total (FR-Q-01). */
    public static final int MIN_TOTAL = MIN_PER_LEVEL * 3;

    private final Map<QuestionLevel, List<Question>> byLevel = new EnumMap<>(QuestionLevel.class);
    private final Map<QuestionLevel, List<Question>> notYetAsked = new EnumMap<>(QuestionLevel.class);
    private final Random random;

    /**
     * @param questions all questions; at least one of each level, and no question text twice
     * @param random    random source for choosing questions; pass a seeded {@code Random} in
     *                  tests to get the same questions every time
     * @throws IllegalArgumentException if a level has no questions or a question appears twice
     */
    public QuestionBank(Collection<Question> questions, Random random) {
        if (questions == null || random == null) {
            throw new IllegalArgumentException("questions and random must not be null");
        }
        this.random = random;
        for (QuestionLevel level : QuestionLevel.values()) {
            byLevel.put(level, new ArrayList<>());
            notYetAsked.put(level, new ArrayList<>());
        }
        Set<String> texts = new HashSet<>();
        for (Question question : questions) {
            if (question == null) {
                throw new IllegalArgumentException("questions must not contain null");
            }
            if (!texts.add(question.getText().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("question appears twice: " + question.getText());
            }
            byLevel.get(question.getLevel()).add(question);
        }
        for (QuestionLevel level : QuestionLevel.values()) {
            if (byLevel.get(level).isEmpty()) {
                throw new IllegalArgumentException("the bank has no " + level + " questions");
            }
            byLevel.put(level, Collections.unmodifiableList(byLevel.get(level)));
        }
    }

    /**
     * Chooses a question of the given level at random (FR-Q-04). A question is not chosen
     * again until every other question of that level has been chosen.
     *
     * @param level the level of the Question square the piece landed on
     * @return a question of that level
     */
    public Question pick(QuestionLevel level) {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        List<Question> pile = notYetAsked.get(level);
        if (pile.isEmpty()) {
            pile.addAll(byLevel.get(level));
            Collections.shuffle(pile, random);
        }
        return pile.remove(pile.size() - 1);
    }

    /** @return the questions of one level, in the order they were given (read-only) */
    public List<Question> getQuestions(QuestionLevel level) {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        return byLevel.get(level);
    }

    /** @return the number of questions of all levels */
    public int size() {
        int total = 0;
        for (List<Question> questions : byLevel.values()) {
            total += questions.size();
        }
        return total;
    }

    /** @return true if every level has at least {@value #MIN_PER_LEVEL} questions (FR-Q-01) */
    public boolean meetsMinimum() {
        for (List<Question> questions : byLevel.values()) {
            if (questions.size() < MIN_PER_LEVEL) {
                return false;
            }
        }
        return true;
    }
}
