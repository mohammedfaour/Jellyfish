package View;

import org.junit.jupiter.api.Test;

import javax.swing.DefaultButtonModel;
import javax.swing.SwingConstants;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the screen parts that take their look from the theme (FR-UI-09). */
class ThemedComponentsTest {

    @Test
    void theWoodThemeUsesTheFontsThatComeWithTheGame() {
        WoodTheme wood = new WoodTheme();

        assertEquals("Rye", wood.titleFont(30).getFamily());
        assertEquals("Alegreya Sans", wood.bodyFont(Font.PLAIN, 14).getFamily());
    }

    @Test
    void aMissingFontFileFallsBackToAFontJavaAlwaysHas() {
        Font font = ThemeFonts.get("no-such-font.ttf", Font.SERIF, Font.BOLD, 20);

        assertEquals(Font.SERIF, font.getName());
        assertEquals(20, font.getSize());
    }

    @Test
    void theWoodBackgroundPictureComesWithTheGame() {
        assertTrue(ThemeImages.get("wood-table.jpg").isPresent());
    }

    @Test
    void aMissingPictureGivesNothingInsteadOfAnError() {
        assertTrue(ThemeImages.get("no-such-picture.jpg").isEmpty());
    }

    @Test
    void aBackgroundPictureCoversTheWholeScreenAtAnySize() {
        BufferedImage picture = ThemeImages.get("wood-table.jpg").orElseThrow();
        for (int[] size : new int[][] {{300, 900}, {1600, 400}, {1000, 700}}) {
            BufferedImage screen = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = screen.createGraphics();
            ThemeImages.drawCover(g, picture, size[0], size[1]);
            g.dispose();
            // ARGB 0 means a pixel nothing was drawn on: check the four corners
            assertTrue(screen.getRGB(0, 0) != 0 && screen.getRGB(size[0] - 1, size[1] - 1) != 0
                    && screen.getRGB(size[0] - 1, 0) != 0 && screen.getRGB(0, size[1] - 1) != 0,
                    size[0] + "x" + size[1]);
        }
    }

    @Test
    void aFontIsGivenInTheSizeAskedFor() {
        assertEquals(26f, ThemeFonts.get("Rye-Regular.ttf", Font.SERIF, Font.PLAIN, 26).getSize2D(), 0.01);
    }

    @Test
    void aButtonTakesItsFontFromTheThemeInUse() {
        ThemedButton button = new ThemedButton("Start Game", true, 17);

        Font expected = ThemeManager.get().current().bodyFont(Font.BOLD, 17);
        assertEquals(expected, button.getFont());
        assertTrue(button.isPrimary());
    }

    @Test
    void aLabelOnAPanelUsesThePanelTextColour() {
        ThemedLabel label = new ThemedLabel("Difficulty:", ThemedLabel.Role.STRONG, 15, true,
                SwingConstants.LEFT);

        assertEquals(ThemeManager.get().current().panelText(), label.getForeground());
    }

    @Test
    void anErrorLabelUsesTheErrorColour() {
        ThemedLabel label = new ThemedLabel("Name is missing", ThemedLabel.Role.ERROR, 14, false,
                SwingConstants.LEFT);

        assertEquals(ThemeManager.get().current().errorText(), label.getForeground());
    }

    @Test
    void theButtonStateFollowsTheSwingModel() {
        DefaultButtonModel model = new DefaultButtonModel();
        assertEquals(ButtonState.NORMAL, ButtonState.of(model));

        model.setRollover(true);
        assertEquals(ButtonState.HOVER, ButtonState.of(model));

        model.setArmed(true);
        model.setPressed(true);
        assertEquals(ButtonState.PRESSED, ButtonState.of(model));

        model.setEnabled(false);
        assertEquals(ButtonState.DISABLED, ButtonState.of(model));
    }

    @Test
    void everyThemeDrawsButtonsAndPanelsInEveryState() {
        for (Theme theme : ThemeManager.get().themes()) {
            BufferedImage image = new BufferedImage(200, 80, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            for (ButtonState state : ButtonState.values()) {
                theme.paintButton(g, new java.awt.Rectangle(0, 0, 200, 50), true, state);
                theme.paintButton(g, new java.awt.Rectangle(0, 0, 200, 50), false, state);
            }
            theme.paintPanel(g, new java.awt.Rectangle(0, 0, 200, 80));
            theme.paintScreen(g, 200, 80);
            g.dispose();
        }
    }

    @Test
    void everyThemeDrawsEveryDieValueAndTheBoardFrame() {
        for (Theme theme : ThemeManager.get().themes()) {
            BufferedImage image = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            for (int value = 0; value <= 6; value++) {
                theme.paintDie(g, new java.awt.Rectangle(0, 0, 70, 74), value, false);
                theme.paintDie(g, new java.awt.Rectangle(0, 0, 70, 74), value, true);
            }
            theme.paintBoardFrame(g, new java.awt.Rectangle(30, 30, 240, 240));
            g.dispose();
            assertTrue(image.getRGB(150, 150) != 0, theme.id() + " left the board area empty");
        }
    }

    @Test
    void aDieRemembersTheValueItShows() {
        DieView die = new DieView(false);
        assertEquals(0, die.getValue());

        die.setValue(5);

        assertEquals(5, die.getValue());
        assertEquals("The die shows 5", die.getToolTipText());
    }

    @Test
    void aTextFieldTakesTheFieldColoursAndFontOfTheTheme() {
        javax.swing.JTextField field = ThemedInputs.style(new javax.swing.JTextField(10));
        Theme theme = ThemeManager.get().current();

        assertEquals(theme.fieldBackground(), field.getBackground());
        assertEquals(theme.panelText(), field.getForeground());
        assertEquals(theme.bodyFont(Font.PLAIN, 15), field.getFont());
    }

    @Test
    void aDropDownListTakesTheFieldColoursAndStillWorks() {
        javax.swing.JComboBox<String> box = ThemedInputs.style(new javax.swing.JComboBox<>(new String[] {"2", "3", "4"}));

        assertEquals(ThemeManager.get().current().fieldBackground(), box.getBackground());
        box.setSelectedItem("3");
        assertEquals("3", box.getSelectedItem());
        assertTrue(box.getPreferredSize().height >= 32, "room around the value");
    }
}
