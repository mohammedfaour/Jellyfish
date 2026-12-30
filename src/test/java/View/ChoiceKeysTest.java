package View;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.event.KeyEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the keys that choose an answer (bonus, FR-UI-13 proposed). */
class ChoiceKeysTest {

    private final JPanel window = new JPanel();
    private final List<JRadioButton> answers = List.of(new JRadioButton("A"), new JRadioButton("B"),
            new JRadioButton("C"), new JRadioButton("D"));

    @BeforeEach
    void install() {
        ButtonGroup group = new ButtonGroup();
        answers.forEach(group::add);
        ChoiceKeys.letters(window, answers);
    }

    private int chosen() {
        for (int i = 0; i < answers.size(); i++) {
            if (answers.get(i).isSelected()) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void everyLetterChoosesItsAnswer() {
        for (int i = 0; i < 4; i++) {
            Keyboard.type(window, KeyEvent.VK_A + i);
            assertEquals(i, chosen());
        }
    }

    /** The key of A writes another letter in Hebrew; it is still the same key. */
    @Test
    void theLettersWorkWhileTheKeyboardWritesHebrew() {
        Keyboard.send(window, new KeyEvent(window, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_C, '\u05D1'));

        assertEquals(2, chosen());
    }

    @Test
    void otherLettersAndAClosedAnswerDoNothing() {
        answers.get(1).setEnabled(false);
        Keyboard.type(window, KeyEvent.VK_E);
        Keyboard.type(window, KeyEvent.VK_B);

        assertEquals(-1, chosen());
        assertFalse(answers.get(1).isSelected());
    }

    @Test
    void theArrowsGoRoundInAList() {
        assertEquals(1, ChoiceKeys.next(0, 1, 3));
        assertEquals(0, ChoiceKeys.next(2, 1, 3));
        assertEquals(2, ChoiceKeys.next(0, -1, 3));
        assertTrue(ChoiceKeys.next(0, 1, 1) == 0, "one option only");
    }
}
