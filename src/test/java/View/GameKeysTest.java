package View;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.JPanel;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests of the keys of the game screen (bonus, FR-UI-13 proposed). */
class GameKeysTest {

    private final JPanel screen = new JPanel();
    private final List<String> done = new ArrayList<>();

    @BeforeEach
    void install() {
        GameKeys.install(screen, () -> done.add("roll"), number -> done.add("piece " + number));
    }

    @Test
    void spaceRollsWhenItIsLetGo() {
        Keyboard.down(screen, KeyEvent.VK_SPACE);
        assertEquals(List.of(), done);

        Keyboard.up(screen, KeyEvent.VK_SPACE);
        assertEquals(List.of("roll"), done);
    }

    /** The computer sends "pressed" again and again for a key that is held down. */
    @Test
    void aKeyThatIsHeldDownRollsOnce() {
        for (int i = 0; i < 20; i++) {
            Keyboard.down(screen, KeyEvent.VK_SPACE);
        }
        Keyboard.up(screen, KeyEvent.VK_SPACE);

        assertEquals(List.of("roll"), done);
    }

    /** For example Space on the button that closed a question: it only comes up here. */
    @Test
    void aKeyThatWentDownInAnotherWindowDoesNothing() {
        Keyboard.up(screen, KeyEvent.VK_SPACE);
        Keyboard.up(screen, KeyEvent.VK_1);

        assertEquals(List.of(), done);
    }

    /** The key opened a question, so it came up there; later it works again at once. */
    @Test
    void aKeyThatCameUpInAnotherWindowWorksTheNextTime() {
        Keyboard.down(screen, KeyEvent.VK_2);
        Keyboard.type(screen, KeyEvent.VK_2);

        assertEquals(List.of("piece 2"), done);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void theNumberKeysAndTheNumberPadChooseThePieceWithThatNumber(int number) {
        Keyboard.type(screen, KeyEvent.VK_0 + number);
        Keyboard.type(screen, KeyEvent.VK_NUMPAD0 + number);

        assertEquals(List.of("piece " + number, "piece " + number), done);
    }

    @Test
    void otherKeysAndShortcutsOfTheComputerDoNothing() {
        for (int key : new int[] {KeyEvent.VK_0, KeyEvent.VK_5, KeyEvent.VK_A, KeyEvent.VK_ENTER}) {
            Keyboard.type(screen, key);
        }
        for (int id : new int[] {KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED}) {
            Keyboard.send(screen, new KeyEvent(screen, id, 0, InputEvent.ALT_DOWN_MASK, KeyEvent.VK_SPACE, ' '));
        }

        assertEquals(List.of(), done);
    }
}
