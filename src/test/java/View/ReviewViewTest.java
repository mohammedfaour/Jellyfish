package View;

import Model.Mistake;
import Model.MistakeReview;
import Model.Question;
import Model.QuestionLevel;
import Model.QuestionLoader;
import View.AnswerButton.Mark;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Container;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for what "Review Your Mistakes" shows (bonus, FR-Q-10 proposed). */
class ReviewViewTest {

    /** The right answer is C; Dana chose A in the game. */
    private static final Mistake MISTAKE = new Mistake("Dana", new Question("Which one?",
            List.of("one", "two", "three", "four"), 2, QuestionLevel.HARD, "Three is right."), 0);

    private final ReviewView view = new ReviewView();
    private final MistakeReview review = new MistakeReview(List.of(MISTAKE));

    private void assertMarks(Mark a, Mark b, Mark c, Mark d) {
        assertEquals(List.of(a, b, c, d), List.of(view.getAnswer(0).getMark(), view.getAnswer(1).getMark(),
                view.getAnswer(2).getMark(), view.getAnswer(3).getMark()));
    }

    @Test
    void beforeATryOnlyTheOldWrongAnswerIsMarked() {
        view.showReview(review);

        assertEquals("Which one?", view.getQuestionText());
        assertMarks(Mark.WRONG, Mark.NONE, Mark.NONE, Mark.NONE);
        assertEquals("Your answer in the game", view.getAnswer(0).getNote());
        assertFalse(view.getAnswer(0).isEnabled());
        assertTrue(view.getAnswer(2).isEnabled());
        assertEquals("", view.getWhyText(), "the explanation would give the answer away");
        assertEquals("0 of 1 fixed", view.getProgress());
    }

    /** The letters press the same answers as the mouse; the old wrong answer stays closed. */
    @Test
    void theLettersPressTheAnswersOfTheReview() {
        List<Integer> pressed = new java.util.ArrayList<>();
        ReviewView screen = new ReviewView();
        screen.setAnswerListener(pressed::add);
        screen.getAnswer(1).setEnabled(false);
        for (int key = java.awt.event.KeyEvent.VK_A; key <= java.awt.event.KeyEvent.VK_E; key++) {
            Keyboard.type((javax.swing.JComponent) screen.getAnswer(0).getParent(), key);
        }
        assertEquals(List.of(0, 2, 3), pressed);
    }

    @Test
    void aRightTryShowsTheAnswerAndWhy() {
        review.choose(2);
        view.showReview(review);

        assertMarks(Mark.WRONG, Mark.NONE, Mark.RIGHT, Mark.NONE);
        assertEquals("Right! You fixed this mistake.", view.getResultText());
        assertEquals("Why: Three is right.", view.getWhyText());
        assertEquals("1 of 1 fixed", view.getProgress());
        assertFalse(view.getAnswer(1).isEnabled());
    }

    @Test
    void aWrongTryShowsBothWrongAnswersAndTheRightOne() {
        review.choose(3);
        view.showReview(review);

        assertMarks(Mark.WRONG, Mark.NONE, Mark.RIGHT, Mark.WRONG);
        assertEquals("Your answer now", view.getAnswer(3).getNote());
        assertTrue(view.getResultText().startsWith("Not yet. The right answer is C."));
    }

    @Test
    void showAnswerMarksTheRightOne() {
        review.showAnswer();
        view.showReview(review);

        assertMarks(Mark.WRONG, Mark.NONE, Mark.RIGHT, Mark.NONE);
        assertTrue(view.getResultText().startsWith("The right answer is C."));
    }

    @Test
    void afterTheLastFixTheScreenSaysSo() {
        review.choose(2);
        review.next();
        view.showReview(review);

        assertTrue(view.getMessage().contains("All fixed!"));
        assertEquals("1 of 1 fixed", view.getProgress());
    }

    @Test
    void everyQuestionOfTheGameFitsTheWindowWithItsExplanation() throws Exception {
        List<Question> questions;
        try (InputStream in = QuestionLoader.class.getResourceAsStream("/questions/questions_Jellyfish.xlsx")) {
            questions = QuestionLoader.read(in);
        }
        view.setSize(980, 655); // what the 1000x700 window leaves inside its frame
        layOut(view);
        for (Question question : questions) {
            int wrong = (question.getCorrectIndex() + 1) % Question.OPTION_COUNT;
            MistakeReview one = new MistakeReview(List.of(new Mistake("Dana", question, wrong)));
            one.showAnswer();
            view.showReview(one);
            assertTrue(view.spareHeight() >= 0, view.spareHeight() + " pixels for: " + question.getText());
        }
    }

    /** Gives every part its size without a window, so the test also runs without a screen. */
    private static void layOut(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container inner) {
                layOut(inner);
            }
        }
    }

    @Test
    void aPlayerWithNothingLeftHasNoCount() {
        view.showReview(new MistakeReview(List.of()));

        assertTrue(view.getMessage().contains("All fixed!"));
        assertEquals(" ", view.getProgress(), "not \"0 of 0 fixed\"");
    }
}
