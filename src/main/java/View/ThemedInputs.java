package View;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Font;

/**
 * Gives text fields, password fields and drop-down lists the colours, frame and font of the
 * theme in use, and gives them again when the player chooses another theme (FR-UI-09).
 * Typing, choosing and the keyboard work exactly as in a plain Swing field.
 */
public final class ThemedInputs {

    private static final float SIZE = 15;

    private ThemedInputs() {
    }

    /** Styles a text field, password field or text area now and after every change of theme. */
    public static <T extends JTextComponent> T style(T field) {
        apply(field, ThemeManager.get().current());
        ThemeManager.get().addListener(theme -> apply(field, theme));
        return field;
    }

    /** Styles a drop-down list now and after every change of theme. */
    public static <T extends JComboBox<?>> T style(T box) {
        // The basic look draws the box with the colours we give it (the default look does not).
        box.setUI(new ThemedComboUI());
        apply(box, ThemeManager.get().current());
        ThemeManager.get().addListener(theme -> apply(box, theme));
        return box;
    }

    static void apply(JTextComponent field, Theme theme) {
        field.setFont(theme.bodyFont(Font.PLAIN, SIZE));
        field.setBackground(theme.fieldBackground());
        field.setForeground(theme.panelText());
        field.setCaretColor(theme.panelText());
        field.setSelectionColor(ThemedTable.mix(theme.accent(), Color.WHITE, 0.45));
        field.setSelectedTextColor(theme.panelText());
        field.setDisabledTextColor(ThemedTable.mix(theme.panelText(), theme.fieldBackground(), 0.5));
        field.setBorder(frame(theme, 4, 8));
        field.repaint();
    }

    static void apply(JComboBox<?> box, Theme theme) {
        box.setFont(theme.bodyFont(Font.PLAIN, SIZE));
        box.setBackground(theme.fieldBackground());
        box.setForeground(theme.panelText());
        box.setBorder(frame(theme, 2, 6));
        Object popup = box.getUI().getAccessibleChild(box, 0);
        if (popup instanceof ComboPopup comboPopup) {
            JList<?> list = comboPopup.getList();
            list.setFont(box.getFont());
            list.setBackground(theme.fieldBackground());
            list.setForeground(theme.panelText());
            list.setSelectionBackground(ThemedTable.mix(theme.accent(), Color.WHITE, 0.45));
            list.setSelectionForeground(theme.panelText());
        }
        if (box.getUI() instanceof ThemedComboUI ui) {
            ui.recolourArrow(theme);
        }
        // Leave room around the chosen value, so short values like "2" are easy to read.
        box.setPreferredSize(null);
        java.awt.Dimension size = box.getPreferredSize();
        box.setPreferredSize(new java.awt.Dimension(size.width + 18, Math.max(size.height, 32)));
        box.repaint();
    }

    private static javax.swing.border.Border frame(Theme theme, int vertical, int horizontal) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(theme.fieldBorder(), 2),
                BorderFactory.createEmptyBorder(vertical, horizontal, vertical, horizontal));
    }

    /** A drop-down list whose arrow button takes the theme's colours. */
    private static final class ThemedComboUI extends BasicComboBoxUI {

        @Override
        protected JButton createArrowButton() {
            Theme theme = ThemeManager.get().current();
            BasicArrowButton button = new BasicArrowButton(BasicArrowButton.SOUTH,
                    theme.panelBackground(), theme.fieldBorder(), theme.panelText(), theme.fieldBackground());
            button.setBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, theme.fieldBorder()));
            return button;
        }

        void recolourArrow(Theme theme) {
            if (arrowButton != null) {
                arrowButton.setBackground(theme.panelBackground());
                arrowButton.setBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, theme.fieldBorder()));
            }
        }

        /** Paints the shown value with the box's own colours, also when it has the focus. */
        @Override
        public void paintCurrentValueBackground(java.awt.Graphics g, java.awt.Rectangle bounds,
                                                boolean hasFocus) {
            g.setColor(comboBox.getBackground());
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }
    }
}
