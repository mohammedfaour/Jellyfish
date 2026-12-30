package View;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.KeyEvent;

/** Presses keys on a screen in a test, without a window: the way Swing finds the key's action. */
final class Keyboard {

    private Keyboard() {
    }

    /** Presses the key and lets it go. */
    static void type(JComponent screen, int key) {
        down(screen, key);
        up(screen, key);
    }

    static void down(JComponent screen, int key) {
        send(screen, new KeyEvent(screen, KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
    }

    static void up(JComponent screen, int key) {
        send(screen, new KeyEvent(screen, KeyEvent.KEY_RELEASED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
    }

    static void send(JComponent screen, KeyEvent event) {
        Object name = screen.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .get(KeyStroke.getKeyStrokeForEvent(event));
        Action action = name == null ? null : screen.getActionMap().get(name);
        if (action != null) {
            action.actionPerformed(null);
        }
    }
}
