package View;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.IntConsumer;

/**
 * The keys of the game screen (bonus, FR-UI-13 proposed): Space rolls the dice and 1 to 4 move
 * the piece with that number. They are a second way to play; the mouse works as before.
 * <p>
 * A key counts when it is let go, like Space on a Swing button, and only if it also went down
 * here. So a key that is held down rolls once and never plays the next player's turn, and a key
 * that closed another window does nothing on the board. The keys work only while the game
 * screen is shown and its window is the active one, so not under a question.
 */
final class GameKeys {

    /** The pieces of one player: the keys 1 to 4. */
    private static final int PIECES = 4;

    /** The key that went down here and is not up yet, or 0. */
    private int down;

    private GameKeys() {
    }

    /**
     * @param screen the game screen
     * @param roll   what Space does
     * @param move   what 1 to 4 do; it gets the number on the key
     */
    static void install(JComponent screen, Runnable roll, IntConsumer move) {
        install(screen, roll, move, () -> { });
    }

    /**
     * As {@link #install(JComponent, Runnable, IntConsumer)}, and H asks for a hint (Smart Move
     * Advisor, bonus, Exercise 7).
     */
    static void install(JComponent screen, Runnable roll, IntConsumer move, Runnable hint) {
        GameKeys keys = new GameKeys();
        keys.bind(screen, KeyEvent.VK_SPACE, roll);
        keys.bind(screen, KeyEvent.VK_H, hint);
        for (int i = 1; i <= PIECES; i++) {
            int number = i;
            keys.bind(screen, KeyEvent.VK_0 + i, () -> move.accept(number));
            keys.bind(screen, KeyEvent.VK_NUMPAD0 + i, () -> move.accept(number));
        }
    }

    private void bind(JComponent screen, int key, Runnable action) {
        on(screen, KeyStroke.getKeyStroke(key, 0, false), () -> down = key);
        on(screen, KeyStroke.getKeyStroke(key, 0, true), () -> {
            boolean pressedHere = down == key;
            down = 0;
            if (pressedHere) {
                action.run();
            }
        });
    }

    private static void on(JComponent screen, KeyStroke stroke, Runnable action) {
        screen.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, stroke);
        screen.getActionMap().put(stroke, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }
}
