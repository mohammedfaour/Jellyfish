package View;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * The keys that choose from a list (bonus, FR-UI-13 proposed): the letters of the answers of a
 * question, and the arrows and Enter in a list of buttons. The mouse works as before.
 */
final class ChoiceKeys {

    private ChoiceKeys() {
    }

    /**
     * The keys A, B, C, D ... press the answer with that letter. They are the keys in the place of
     * these letters, so they also work while the keyboard writes Hebrew.
     *
     * @param window  the window or screen with the answers; the keys work while it is active
     * @param answers the answers in their order: the first one is A
     */
    static void letters(JComponent window, List<? extends AbstractButton> answers) {
        for (int i = 0; i < answers.size(); i++) {
            AbstractButton answer = answers.get(i);
            on(window, JComponent.WHEN_IN_FOCUSED_WINDOW, KeyEvent.VK_A + i, () -> {
                if (answer.isEnabled()) {
                    answer.requestFocusInWindow();      // the arrows go on from this answer
                    answer.doClick(0);
                }
            });
        }
    }

    /**
     * Up and Down go from button to button, Enter presses the one with the dashed frame.
     *
     * @param list    the part of the window with the buttons
     * @param buttons the buttons from top to bottom
     */
    static void arrows(JComponent list, List<? extends AbstractButton> buttons) {
        int where = JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT;
        on(list, where, KeyEvent.VK_UP, () -> buttons.get(next(focused(buttons), -1, buttons.size())).requestFocusInWindow());
        on(list, where, KeyEvent.VK_DOWN, () -> buttons.get(next(focused(buttons), 1, buttons.size())).requestFocusInWindow());
        on(list, where, KeyEvent.VK_ENTER, () -> buttons.get(focused(buttons)).doClick(0));
    }

    /** @return the next place in a list; after the last one comes the first one */
    static int next(int from, int step, int size) {
        return Math.floorMod(from + step, size);
    }

    private static int focused(List<? extends AbstractButton> buttons) {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i).isFocusOwner()) {
                return i;
            }
        }
        return 0;
    }

    private static void on(JComponent screen, int where, int key, Runnable action) {
        KeyStroke stroke = KeyStroke.getKeyStroke(key, 0);
        screen.getInputMap(where).put(stroke, stroke);
        screen.getActionMap().put(stroke, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }
}
