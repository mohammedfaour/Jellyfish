package View;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The answer options of the question window (FR-Q-02, FR-UI-04). */
class QuestionDialogTest {

    @Test
    void aShortOptionIsShownAsPlainTextWithItsLetter() {
        assertEquals("C.  Liskov Substitution Principle",
                QuestionDialog.optionLabel(2, "Liskov Substitution Principle"));
    }

    @Test
    void aLongOptionWrapsSoTheWindowKeepsItsWidth() {
        String option = "Strategy puts the changing behaviour in a separate object that can be "
                + "swapped at run time; Template Method changes steps through subclasses";

        String label = QuestionDialog.optionLabel(3, option);

        assertTrue(label.startsWith("<html><body style='width: "), label);
        assertTrue(label.contains("D.&nbsp; Strategy puts"), label);
        assertTrue(label.endsWith("subclasses</body></html>"), label);
    }

    @Test
    void htmlCharactersInALongOptionAreShownAsText() {
        String option = "List<String> keeps the order & allows duplicates, while Set<String> "
                + "keeps every value only once";

        String label = QuestionDialog.optionLabel(0, option);

        assertTrue(label.contains("List&lt;String&gt; keeps the order &amp; allows"), label);
        assertFalse(label.contains("<String>"), label);
    }
}
