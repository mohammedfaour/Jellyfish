package View;

import Model.QuestionLevel;
import org.junit.jupiter.api.Test;

import javax.swing.JRadioButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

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

    /** The question is answered with the keyboard (bonus, FR-UI-13 proposed); submitted once (FR-Q-05). */
    @Test
    void theLettersChooseUntilTheAnswerIsSubmitted() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "a window needs a screen");
        QuestionDialog window = new QuestionDialog(null, "Dana", QuestionLevel.EASY, "Which one?",
                List.of("one", "two", "three", "four"), 3, "because");
        List<JRadioButton> options = new ArrayList<>();
        collect(window.getContentPane(), options);
        try {
            assertFalse(window.getRootPane().getDefaultButton().isEnabled(), "nothing is chosen yet");
            Keyboard.type(window.getRootPane(), KeyEvent.VK_B);
            Keyboard.type(window.getRootPane(), KeyEvent.VK_D);
            assertTrue(options.get(3).isSelected());

            window.getRootPane().getDefaultButton().doClick(0);     // what Enter does
            assertEquals("Continue", window.getRootPane().getDefaultButton().getText());
            Keyboard.type(window.getRootPane(), KeyEvent.VK_A);
            assertTrue(options.get(3).isSelected(), "the submitted answer stays");
        } finally {
            window.dispose();
        }
    }

    private static void collect(Container container, List<JRadioButton> found) {
        for (Component child : container.getComponents()) {
            if (child instanceof JRadioButton option) {
                found.add(option);
            } else if (child instanceof Container inside) {
                collect(inside, found);
            }
        }
    }
}
