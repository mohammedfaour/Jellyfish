package View;

import org.junit.jupiter.api.Test;

import java.awt.Component;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests for the room that the legend takes (FR-UI-07). */
class LegendPanelTest {

    private static int rowHeight(int height) {
        LegendPanel legend = new LegendPanel();
        legend.setSize(274, height);
        legend.doLayout();
        Component first = legend.getComponent(0);
        for (int i = 0; i < legend.getComponentCount(); i++) {
            assertEquals(i * first.getHeight(), legend.getComponent(i).getY(), "the rows follow each other");
        }
        return first.getHeight();
    }

    @Test
    void theRowsShareTheHeight() {
        int rows = new LegendPanel().getComponentCount();

        assertEquals(22, rowHeight(22 * rows + 5));
    }

    @Test
    void theRowsStayReadableAndTogether() {
        assertEquals(18, rowHeight(50), "low enough to read, the rest is reached by scrolling");
        assertEquals(28, rowHeight(2000), "not spread over a high window");
    }
}
