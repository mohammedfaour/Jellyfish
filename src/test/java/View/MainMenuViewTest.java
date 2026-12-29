package View;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the main menu (FR-UI-01) and its Player Statistics button (bonus, FR-H-08 proposed). */
class MainMenuViewTest {

    /** Height inside the 1000x700 window, without its frame and title bar. */
    private static final int ROOM = 661;
    /** The titles of the other themes are a few pixels taller than the one of the default theme. */
    private static final int SPARE = 10;

    private static List<JButton> buttonsOf(Container container) {
        List<JButton> buttons = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (child instanceof JButton button) {
                buttons.add(button);
            } else if (child instanceof Container inside) {
                buttons.addAll(buttonsOf(inside));
            }
        }
        return buttons;
    }

    @Test
    void theMenuFitsTheWindow() {
        int height = new MainMenuView().getPreferredSize().height;

        assertTrue(height + SPARE <= ROOM, "the menu is " + height + " pixels tall, the window has " + ROOM);
    }

    @Test
    void theShopButtonCallsItsListener() {
        MainMenuView menu = new MainMenuView();
        int[] pressed = {0};
        menu.addShopListener(e -> pressed[0]++);

        buttonsOf(menu).stream().filter(b -> b.getText().equals("Token Shop"))
                .findFirst().orElseThrow().doClick(0);

        assertEquals(1, pressed[0]);
    }

    @Test
    void theStatisticsButtonCallsItsListener() {
        MainMenuView menu = new MainMenuView();
        int[] pressed = {0};
        menu.addStatisticsListener(e -> pressed[0]++);

        buttonsOf(menu).stream().filter(b -> b.getText().equals("Player Statistics"))
                .findFirst().orElseThrow().doClick(0);

        assertEquals(1, pressed[0]);
    }
}
