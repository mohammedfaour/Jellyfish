package Controller;

import Model.Question;
import Model.QuestionLevel;
import Model.StoredQuestion;
import View.QuestionFormDialog;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the conversions of {@link QuestionManagerController}: from the add/edit form to a
 * question (FR-A-07, FR-A-10) and from saved questions to the rows of the table (FR-A-06).
 */
class QuestionManagerControllerTest {

    private static final List<String> ANSWERS = List.of("Low", "Medium", "High", "Critical");

    private static QuestionFormDialog.Values form(String text, List<String> answers, int correct) {
        return new QuestionFormDialog.Values(text, answers, correct, QuestionLevel.MEDIUM);
    }

    @Test
    void aCompleteFormBecomesAQuestion() {
        Question question = QuestionManagerController.toQuestion(form("How severe is it?", ANSWERS, 2));

        assertEquals("How severe is it?", question.getText());
        assertEquals("High", question.getCorrectAnswer());
        assertEquals(QuestionLevel.MEDIUM, question.getLevel());
    }

    @Test
    void aFormWithoutACorrectAnswerIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> QuestionManagerController.toQuestion(form("How severe is it?", ANSWERS, -1)));

        assertEquals("Choose which answer is correct.",
                QuestionManagerController.toSentence(error.getMessage()));
    }

    @Test
    void aFormWithABlankQuestionOrTwoEqualAnswersIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionManagerController.toQuestion(form("   ", ANSWERS, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> QuestionManagerController.toQuestion(
                        form("How severe is it?", List.of("Low", "low", "High", "Critical"), 0)));
    }

    @Test
    void aSavedQuestionBecomesATableRowWithItsAnswers() {
        Question question = new Question("How severe is it?", ANSWERS, 3, QuestionLevel.HARD);

        String[] row = QuestionManagerController.toRows(List.of(new StoredQuestion(7, question))).get(0);

        assertArrayEquals(new String[] {"7", "Hard", "How severe is it?", "Critical",
            "Low", "Medium", "High", "Critical", "4", ""}, row);
    }

    @Test
    void theSummaryCountsEveryLevelAndTheTotal() {
        Map<QuestionLevel, Integer> counts = new EnumMap<>(QuestionLevel.class);
        counts.put(QuestionLevel.EASY, 10);
        counts.put(QuestionLevel.MEDIUM, 11);

        assertEquals("Easy 10  ·  Medium 11  ·  Hard 0  ·  Total 21",
                QuestionManagerController.summary(counts));
    }

    @Test
    void anEditFormStartsWithTheSavedValues() {
        Question question = new Question("How severe is it?", ANSWERS, 1, QuestionLevel.EASY);

        QuestionFormDialog.Values values = QuestionManagerController.toValues(question);

        assertEquals(question, QuestionManagerController.toQuestion(values));
    }

    @Test
    void theExplanationGoesFromTheFormToTheQuestionAndBack() {
        QuestionFormDialog.Values typed = new QuestionFormDialog.Values("Who orders the backlog?",
                ANSWERS, 1, QuestionLevel.EASY, "The Product Owner orders it by value.");

        Question question = QuestionManagerController.toQuestion(typed);

        assertEquals("The Product Owner orders it by value.", question.getExplanation());
        assertEquals("The Product Owner orders it by value.",
                QuestionManagerController.toValues(question).explanation());
        assertEquals("", new QuestionFormDialog.Values("Q?", ANSWERS, 0, QuestionLevel.EASY).explanation(),
                "a form without an explanation gives an empty one");
    }
}
