package View;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the row of dice on the "Choose a theme" screen (bonus, FR-UI-12 proposed). */
class DicePickerTest {

    private final String themeBefore = ThemeManager.get().current().id();

    @AfterEach
    void takeTheThemeBack() {
        ThemeManager.get().select(themeBefore);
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
            }
            if (child instanceof Container inside) {
                found.addAll(find(type, inside));
            }
        }
        return found;
    }

    private static int[] classicCard(DicePicker picker) {
        AbstractButton card = picker.getCard(DiceDesign.CLASSIC);
        card.setSize(150, 78);
        layOut(card);
        BufferedImage image = new BufferedImage(150, 78, BufferedImage.TYPE_INT_RGB);
        card.paint(image.getGraphics());
        return image.getRGB(0, 0, 150, 78, null, 0, 150);
    }

    @Test
    void oneCardIsAlwaysChosen() {
        DicePicker picker = new DicePicker();
        assertEquals(DiceDesign.CLASSIC, picker.getChosen());

        picker.getCard(DiceDesign.MARBLE).doClick(0);
        picker.getCard(DiceDesign.MARBLE).doClick(0);

        assertEquals(DiceDesign.MARBLE, picker.getChosen());
        assertFalse(picker.getCard(DiceDesign.CLASSIC).isSelected());
    }

    @Test
    void theClassicDiceChangeWithTheChosenTheme() {
        ThemeView view = new ThemeView();
        view.showThemes(ThemeManager.get().themes());
        view.choose(WoodTheme.ID);
        int[] onWood = classicCard(view.getDicePicker());

        view.choose(BeachTheme.ID);

        assertFalse(Arrays.equals(onWood, classicCard(view.getDicePicker())));
    }

    /** The first window on a laptop, and a window that the player made smaller. */
    @ParameterizedTest
    @CsvSource({"986, 635", "800, 480"})
    void everythingOnTheScreenIsInsideTheWindow(int width, int height) {
        for (Theme theme : ThemeManager.get().themes()) {
            ThemeManager.get().select(theme.id());
            ThemeView view = new ThemeView();
            view.showThemes(ThemeManager.get().themes());
            view.setSize(width, height);
            layOut(view);

            List<Component> parts = new ArrayList<>(find(AbstractButton.class, view));
            parts.addAll(find(ThemePreview.class, view));
            assertEquals(3 + 5 + 2 + 3, parts.size(), "themes, dice, buttons and pictures");
            for (Component part : parts) {
                Rectangle place = javax.swing.SwingUtilities.convertRectangle(part.getParent(), part.getBounds(), view);
                assertTrue(new Rectangle(0, 0, width, height).contains(place), theme.id() + ": " + place);
                assertTrue(place.height >= 48 && place.width >= 100, theme.id() + ": " + place);
            }
            for (JLabel name : find(JLabel.class, view.getDicePicker())) {
                assertTrue(name.getPreferredSize().width <= name.getWidth(), theme.id() + ": " + name.getText());
            }
        }
    }
}
