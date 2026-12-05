package Model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link Question} (SRS FR-Q-02). */
class QuestionTest {

    private static final List<String> OPTIONS = List.of("Scrum", "Waterfall", "Spiral", "V-model");

    private static Question question(List<String> options, int correct) {
        return new Question("Which method works in sprints?", options, correct, QuestionLevel.EASY);
    }

    @Test
    void questionKeepsItsTextOptionsAnswerAndLevel() {
        Question q = new Question("Which method works in sprints?", OPTIONS, 0, QuestionLevel.MEDIUM);

        assertEquals("Which method works in sprints?", q.getText());
        assertEquals(OPTIONS, q.getOptions());
        assertEquals(0, q.getCorrectIndex());
        assertEquals("Scrum", q.getCorrectAnswer());
        assertEquals(QuestionLevel.MEDIUM, q.getLevel());
    }

    @Test
    void onlyTheCorrectOptionIsCorrect() {
        Question q = question(OPTIONS, 2);

        assertTrue(q.isCorrect(2));
        assertFalse(q.isCorrect(0));
        assertFalse(q.isCorrect(1));
        assertFalse(q.isCorrect(3));
        assertThrows(IllegalArgumentException.class, () -> q.isCorrect(4));
        assertThrows(IllegalArgumentException.class, () -> q.isCorrect(-1));
    }

    @Test
    void aQuestionNeedsExactlyFourOptions() {
        assertThrows(IllegalArgumentException.class, () -> question(OPTIONS.subList(0, 3), 0));
        List<String> five = new ArrayList<>(OPTIONS);
        five.add("Kanban");
        assertThrows(IllegalArgumentException.class, () -> question(five, 0));
        assertThrows(IllegalArgumentException.class, () -> question(null, 0));
    }

    @Test
    void theFourOptionsMustBeDifferent() {
        assertThrows(IllegalArgumentException.class,
                () -> question(List.of("Scrum", "Waterfall", "Scrum", "V-model"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> question(List.of("Scrum", "Waterfall", " scrum ", "V-model"), 0),
                "case and spaces at the ends do not make options different");
    }

    @Test
    void optionsAndTextMustNotBeBlank() {
        assertThrows(IllegalArgumentException.class,
                () -> question(List.of("Scrum", "", "Spiral", "V-model"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> question(Arrays.asList("Scrum", null, "Spiral", "V-model"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Question("  ", OPTIONS, 0, QuestionLevel.EASY));
        assertThrows(IllegalArgumentException.class,
                () -> new Question("Which?", OPTIONS, 0, null));
    }

    @Test
    void theCorrectIndexMustBeAnOption() {
        assertThrows(IllegalArgumentException.class, () -> question(OPTIONS, 4));
        assertThrows(IllegalArgumentException.class, () -> question(OPTIONS, -1));
    }

    @Test
    void questionsWithTheSameContentAreEqual() {
        Question a = question(OPTIONS, 1);
        Question b = question(new ArrayList<>(OPTIONS), 1);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertFalse(a.equals(question(OPTIONS, 2)), "a different correct option");
    }

    @Test
    void textAndOptionsAreTrimmedAndCannotBeChanged() {
        Question q = new Question("  Which?  ", List.of(" A ", "B", "C", "D"), 0, QuestionLevel.HARD);

        assertEquals("Which?", q.getText());
        assertEquals("A", q.getOptions().get(0));
        assertThrows(UnsupportedOperationException.class, () -> q.getOptions().set(0, "X"));
    }
}
