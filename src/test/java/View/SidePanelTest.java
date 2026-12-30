package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.PlayerColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Everything on the panel beside the flat board can be seen and pressed (FR-UI-03).
 * <p>
 * Regression: the panel was one column that was higher than the window, so Back to Menu was
 * outside it, the sound buttons were half outside, and long messages lost their last lines.
 */
class SidePanelTest {

    /** Above and below the panel. */
    private static final int MARGIN = 20;
    /** The room for a screen on a Full HD laptop at 150%, above the taskbar, without the title bar. */
    private static final int LAPTOP = 635;

    private final String themeBefore = ThemeManager.get().current().id();

    @AfterEach
    void takeTheThemeBack() {
        ThemeManager.get().select(themeBefore);
    }

    private static JPanel panel(Difficulty level, int room) {
        GameView view = new GameView();
        view.watch(new Game(new GameConfig(level, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE))));
        JPanel panel = view.getSidePanel();
        panel.setSize(310, room - MARGIN);
        layOut(panel);
        return panel;
    }

    private static void layOut(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container inside) {
                layOut(inside);
            }
        }
    }

    private static <T extends Component> List<T> find(Class<T> type, Container container) {
        List<T> found = new ArrayList<>();
        for (Component child : container.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            } else if (child instanceof Container inside) {
                found.addAll(find(type, inside));
            }
        }
        return found;
    }

    private static Rectangle place(Component component, JPanel panel) {
        return SwingUtilities.convertRectangle(component.getParent(), component.getBounds(), panel);
    }

    /** Also in a window that the player made much smaller. */
    @ParameterizedTest
    @ValueSource(ints = {500, LAPTOP, 663, 1000})
    void everyButtonIsInsideThePanelAndHighEnough(int room) {
        for (Theme theme : ThemeManager.get().themes()) {
            ThemeManager.get().select(theme.id());
            JPanel panel = panel(Difficulty.MEDIUM, room);
            List<JButton> buttons = find(JButton.class, panel).stream().filter(b -> !b.getText().isEmpty()).toList();

            assertEquals(6, buttons.size(), "Roll Dice, Hint, Music, Sounds, View, Back to Menu");
            Rectangle inside = new Rectangle(0, 0, panel.getWidth(), panel.getHeight());
            for (JButton button : buttons) {
                Rectangle place = place(button, panel);
                String what = button.getText() + " in " + theme.id() + ", window " + room + ": " + place;
                assertTrue(inside.contains(place), what);
                assertTrue(place.height >= 36, what);
                assertTrue(button.getFontMetrics(button.getFont()).stringWidth(button.getText()) + 12 <= place.width,
                        what);
                for (JButton other : buttons) {
                    assertFalse(other != button && place.intersects(place(other, panel)), what);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void onALaptopTheWholeLegendIsSeenWithoutScrolling(Difficulty level) {
        for (Theme theme : ThemeManager.get().themes()) {
            ThemeManager.get().select(theme.id());
            JScrollPane legend = find(JScrollPane.class, panel(level, LAPTOP)).get(0);

            assertTrue(legend.getHeight() >= legend.getViewport().getView().getPreferredSize().height,
                    theme.id() + ": " + legend.getHeight());
        }
    }

    @Test
    void inASmallWindowTheLegendGivesItsRoomToTheButtons() {
        JScrollPane legend = find(JScrollPane.class, panel(Difficulty.HARD, 500)).get(0);

        assertTrue(legend.getHeight() < legend.getViewport().getView().getPreferredSize().height);
        assertTrue(legend.getVerticalScrollBar().isVisible(), "the rest of the legend can be reached");
    }

    @Test
    void aMessageHasRoomForThreeLines() {
        JPanel panel = panel(Difficulty.MEDIUM, 500);
        JLabel message = find(JLabel.class, panel).stream()
                .filter(l -> l.getText() != null && l.getText().contains("You need a 6")).findFirst().orElseThrow();

        assertTrue(message.getHeight() >= 58, "the message is " + message.getHeight() + " pixels high");
    }
}
