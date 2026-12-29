package Model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for one wrong answer (bonus, FR-Q-10 proposed). */
class MistakeTest {

    /** A question whose right answer is C. */
    static Question question(String text) {
        return new Question(text, List.of("one", "two", "three", "four"), 2, QuestionLevel.MEDIUM, "Because.");
    }

    @Test
    void aRightAnswerIsNotAMistake() {
        assertThrows(IllegalArgumentException.class, () -> new Mistake("Dana", question("Q"), 2));
        for (int wrong : new int[] {0, 1, 3}) {
            assertEquals(wrong, new Mistake("Dana", question("Q"), wrong).chosenIndex());
        }
    }

    @Test
    void missingValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Mistake(null, question("Q"), 0));
        assertThrows(IllegalArgumentException.class, () -> new Mistake("  ", question("Q"), 0));
        assertThrows(IllegalArgumentException.class, () -> new Mistake("Dana", null, 0));
        assertThrows(IllegalArgumentException.class, () -> new Mistake("Dana", question("Q"), 4));
    }

    @Test
    void thePlayerIsTheSameInCapitalAndSmallLetters() {
        Mistake mistake = new Mistake(" Dana ", question("Q"), 0);

        assertEquals("Dana", mistake.playerName());
        assertTrue(mistake.isOf("dana "));
        assertFalse(mistake.isOf("Omar"));
        assertFalse(mistake.isOf(null));
    }

    @Test
    void theSameQuestionCountsOnceWhateverWasChosen() {
        Mistake mistake = new Mistake("Dana", question("Q"), 0);

        assertTrue(mistake.isSameQuestion(new Mistake("DANA", question("Q"), 3)));
        assertFalse(mistake.isSameQuestion(new Mistake("Omar", question("Q"), 0)));
        assertFalse(mistake.isSameQuestion(new Mistake("Dana", question("Other"), 0)));
    }
}
