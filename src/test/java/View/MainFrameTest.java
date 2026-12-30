package View;

import org.junit.jupiter.api.Test;

import javax.swing.KeyStroke;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Tests for the place of the window and for the full screen. */
class MainFrameTest {

    @Test
    void onABigScreenTheWindowIsInTheMiddle() {
        assertEquals(new Rectangle(460, 170, 1000, 700), MainFrame.startBounds(new Rectangle(0, 0, 1920, 1040)));
    }

    /** A Full HD laptop at 150%: 1280 x 720, and the taskbar takes 48 of the height. */
    @Test
    void onALaptopTheWindowEndsAboveTheTaskbar() {
        assertEquals(new Rectangle(140, 0, 1000, 672), MainFrame.startBounds(new Rectangle(0, 0, 1280, 672)));
    }

    @Test
    void aTaskbarOnTheLeftOrOnTopIsNotCovered() {
        assertEquals(new Rectangle(60, 48, 960, 672), MainFrame.startBounds(new Rectangle(60, 48, 960, 672)));
    }

    /** The window is not shown in these tests; it only gets its size. */
    private static MainFrame window() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "a window needs a screen");
        MainFrame frame = new MainFrame();
        frame.setBounds(40, 30, 700, 500);
        return frame;
    }

    private static void press(MainFrame frame, KeyStroke key) {
        ActionListener action = frame.getRootPane().getActionForKeyStroke(key);
        assertNotNull(action, key.toString());
        action.actionPerformed(null);
    }

    private static final KeyStroke F11 = KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0, true);
    private static final KeyStroke ESCAPE = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);

    @Test
    void f11CoversTheScreenAndBringsTheWindowBackToItsPlace() {
        MainFrame frame = window();
        Rectangle screen = frame.getGraphicsConfiguration().getBounds();

        press(frame, F11);
        assertTrue(frame.isFullScreen());
        assertTrue(frame.isUndecorated(), "no title bar");
        assertEquals(screen, frame.getBounds());

        press(frame, F11);
        assertFalse(frame.isFullScreen());
        assertFalse(frame.isUndecorated());
        assertEquals(new Rectangle(40, 30, 700, 500), frame.getBounds());
        frame.dispose();
    }

    @Test
    void escapeOnlyLeavesTheFullScreen() {
        MainFrame frame = window();
        press(frame, ESCAPE);
        assertFalse(frame.isFullScreen(), "in the window it does nothing");

        press(frame, F11);
        press(frame, ESCAPE);
        assertFalse(frame.isFullScreen());
        assertEquals(new Rectangle(40, 30, 700, 500), frame.getBounds());
        frame.dispose();
    }

    /** The computer sends "pressed" again and again for a key that is held down. */
    @Test
    void holdingF11DownDoesNotSwitchAgainAndAgain() {
        MainFrame frame = window();
        assertNull(frame.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0)));
        frame.dispose();
    }
}
