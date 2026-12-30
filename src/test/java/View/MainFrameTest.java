package View;

import org.junit.jupiter.api.Test;

import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests for the first place of the window. */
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
}
