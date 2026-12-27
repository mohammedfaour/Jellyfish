package Model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * A multiple-choice question: the question text, four different options and the index of
 * the one correct option (SRS FR-Q-02). Its level decides on which Question squares it is
 * asked (FR-Q-04). A question does not change after it is created.
 * <p>
 * The question window shows {@link #getText()} and {@link #getOptions()}; the game checks the
 * player's choice with {@link #isCorrect(int)}. After the answer, the window shows the
 * question's {@link #getExplanation() explanation}: why the correct answer is right (bonus).
 */
public final class Question {

    /** Every question has exactly this many options. */
    public static final int OPTION_COUNT = 4;

    private final String text;
    private final List<String> options;
    private final int correctIndex;
    private final QuestionLevel level;
    private final String explanation;

    /**
     * A question without an explanation.
     *
     * @see #Question(String, List, int, QuestionLevel, String)
     */
    public Question(String text, List<String> options, int correctIndex, QuestionLevel level) {
        this(text, options, correctIndex, level, "");
    }

    /**
     * @param text         the question; must not be blank
     * @param options      exactly four options, none blank and no two the same (ignoring
     *                     case and spaces at the ends)
     * @param correctIndex index of the correct option, 0 to 3
     * @param level        the question's level
     * @param explanation  why the correct answer is right, shown after the answer; may be
     *                     empty or null (no explanation)
     * @throws IllegalArgumentException if any of the rules above is broken
     */
    public Question(String text, List<String> options, int correctIndex, QuestionLevel level,
                    String explanation) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("question text must not be blank");
        }
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        if (options == null || options.size() != OPTION_COUNT) {
            throw new IllegalArgumentException("a question needs exactly " + OPTION_COUNT
                    + " options");
        }
        List<String> trimmed = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String option : options) {
            if (option == null || option.isBlank()) {
                throw new IllegalArgumentException("options must not be blank");
            }
            String clean = option.trim();
            if (!seen.add(clean.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("the four options must be different: \""
                        + clean + "\" appears twice");
            }
            trimmed.add(clean);
        }
        if (correctIndex < 0 || correctIndex >= OPTION_COUNT) {
            throw new IllegalArgumentException("correct option must be 0-" + (OPTION_COUNT - 1)
                    + ": " + correctIndex);
        }
        this.text = text.trim();
        this.options = List.copyOf(trimmed);
        this.correctIndex = correctIndex;
        this.level = level;
        this.explanation = explanation == null ? "" : explanation.trim();
    }

    /** @return the question text */
    public String getText() {
        return text;
    }

    /** @return the four options, in the order they are shown (read-only) */
    public List<String> getOptions() {
        return options;
    }

    /** @return index of the correct option, 0 to 3 */
    public int getCorrectIndex() {
        return correctIndex;
    }

    /** @return the text of the correct option */
    public String getCorrectAnswer() {
        return options.get(correctIndex);
    }

    /** @return the question's level */
    public QuestionLevel getLevel() {
        return level;
    }

    /** @return why the correct answer is right, or an empty text if there is no explanation */
    public String getExplanation() {
        return explanation;
    }

    /** @return true if the question has an explanation to show after the answer */
    public boolean hasExplanation() {
        return !explanation.isEmpty();
    }

    /**
     * @param chosenIndex index of the option the player chose, 0 to 3
     * @return true if it is the correct option
     * @throws IllegalArgumentException if the index is not an option
     */
    public boolean isCorrect(int chosenIndex) {
        if (chosenIndex < 0 || chosenIndex >= OPTION_COUNT) {
            throw new IllegalArgumentException("no option " + chosenIndex);
        }
        return chosenIndex == correctIndex;
    }

    /**
     * Two questions are equal when their text, options, correct option and level are equal.
     * The explanation is not compared: it helps the player but does not change the question.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Question q)) {
            return false;
        }
        return correctIndex == q.correctIndex && level == q.level
                && text.equals(q.text) && options.equals(q.options);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text, options, correctIndex, level);
    }

    @Override
    public String toString() {
        return level + ": " + text;
    }
}
