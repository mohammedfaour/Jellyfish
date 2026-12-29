package Model;

import Model.MistakeReview.State;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for trying the wrong questions again (bonus, FR-Q-10 proposed). C is always right. */
class MistakeReviewTest {

    private static final Mistake FIRST = new Mistake("Dana", MistakeTest.question("Q1"), 0);
    private static final Mistake SECOND = new Mistake("Dana", MistakeTest.question("Q2"), 1);

    private final MistakeReview review = new MistakeReview(List.of(FIRST, SECOND));

    @Test
    void theOldWrongAnswerCannotBeChosenAgain() {
        assertFalse(review.canChoose(0));
        assertTrue(review.canChoose(1));
        assertTrue(review.canChoose(2));
        assertTrue(review.canChoose(3));
        assertFalse(review.canChoose(-1));
        assertFalse(review.canChoose(4));
        assertThrows(IllegalStateException.class, () -> review.choose(0));
    }

    @Test
    void aRightAnswerFixesTheMistake() {
        assertEquals(State.FIXED, review.choose(2));

        assertEquals(2, review.getChosen());
        assertEquals(1, review.getFixed());
        assertEquals(FIRST, review.current(), "it stays on the screen until Next");
        assertThrows(IllegalStateException.class, () -> review.choose(3), "one choice only");
        review.next();
        assertEquals(SECOND, review.current());
        assertEquals(1, review.getFixed());
        assertEquals(State.CHOOSING, review.getState());
        assertEquals(-1, review.getChosen());
    }

    @Test
    void aWrongAnswerLeavesTheQuestionForLater() {
        assertEquals(State.WRONG_AGAIN, review.choose(3));
        assertEquals(0, review.getFixed());

        review.next();
        assertEquals(SECOND, review.current());
        review.next();
        assertEquals(FIRST, review.current(), "it came back");
    }

    @Test
    void lookingAtTheAnswerDoesNotFixTheMistake() {
        review.showAnswer();

        assertEquals(State.SHOWN, review.getState());
        assertFalse(review.canChoose(2), "too late to choose");
        assertEquals(0, review.getFixed());
    }

    @Test
    void showingTheAnswerAfterAChoiceChangesNothing() {
        review.choose(2);
        review.showAnswer();
        assertEquals(State.FIXED, review.getState());
    }

    @Test
    void whenEveryMistakeIsFixedTheReviewIsDone() {
        review.next();
        review.choose(2);
        review.next();
        assertEquals(FIRST, review.current(), "after the last one it starts again");
        review.choose(2);
        review.next();

        assertTrue(review.isDone());
        assertEquals(2, review.getFixed());
        assertEquals(2, review.getTotal());
        assertFalse(review.canChoose(2));
        assertThrows(IllegalStateException.class, review::current);
        review.next();
        review.showAnswer();
        assertTrue(review.isDone());
    }

    @Test
    void aReviewWithoutMistakesIsDoneAtOnce() {
        assertTrue(new MistakeReview(List.of()).isDone());
    }
}
