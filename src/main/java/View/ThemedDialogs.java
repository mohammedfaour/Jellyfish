package View;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Small message, question and choice windows drawn by the theme in use (FR-UI-09), used
 * instead of Swing's plain {@code JOptionPane} so every window of the game has the same look.
 * Each window is modal: the method returns after the player answered.
 */
public final class ThemedDialogs {

    /** Width of the text in a window, so long messages wrap instead of making it very wide. */
    static final int TEXT_WIDTH = 380;

    private ThemedDialogs() {
    }

    /**
     * Asks a yes/no question. Closing the window or pressing Escape counts as "no".
     *
     * @return true if the player pressed the yes button
     */
    public static boolean confirm(Component parent, String title, String message, String yes, String no) {
        boolean[] answer = {false};
        JDialog dialog = dialog(parent, title);
        JButton yesButton = new ThemedButton(yes, true, 16);
        JButton noButton = new ThemedButton(no, false, 16);
        yesButton.addActionListener(e -> {
            answer[0] = true;
            dialog.dispose();
        });
        noButton.addActionListener(e -> dialog.dispose());
        closeOnEscape(dialog);
        show(dialog, parent, title, message, row(noButton, yesButton), yesButton);
        return answer[0];
    }

    /** Shows a message with an OK button. */
    public static void inform(Component parent, String title, String message) {
        JDialog dialog = dialog(parent, title);
        JButton ok = new ThemedButton("OK", true, 16);
        ok.addActionListener(e -> dialog.dispose());
        closeOnEscape(dialog);
        show(dialog, parent, title, message, row(ok), ok);
    }

    /**
     * Asks the player to pick one option; there is no way to skip the choice.
     *
     * @param options the options, one button each, from top to bottom
     * @return the index of the chosen option
     */
    public static int choose(Component parent, String title, String message, String[] options) {
        if (options.length == 0) {
            throw new IllegalArgumentException("there is nothing to choose from");
        }
        int[] chosen = {-1};
        JDialog dialog = dialog(parent, title);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE); // a choice is required
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 8));
        list.setOpaque(false);
        List<JButton> buttons = new ArrayList<>();
        for (int i = 0; i < options.length; i++) {
            JButton button = new ThemedButton(options[i], i == 0, 15);
            button.setPreferredSize(new Dimension(TEXT_WIDTH, 46));
            int index = i;
            button.addActionListener(e -> {
                chosen[0] = index;
                dialog.dispose();
            });
            list.add(button);
            buttons.add(button);
        }
        ChoiceKeys.arrows(list, buttons);       // the arrows and Enter also choose (bonus)
        show(dialog, parent, title, message, list, null);
        return chosen[0];
    }

    // ------------------------------------------------------------------ building the window

    private static JDialog dialog(Component parent, String title) {
        Window owner = parent == null ? null
                : parent instanceof Window window ? window : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        return dialog;
    }

    private static void closeOnEscape(JDialog dialog) {
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private static JPanel row(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        row.setOpaque(false);
        for (JButton button : buttons) {
            button.setPreferredSize(new Dimension(150, 46));
            row.add(button);
        }
        return row;
    }

    /**
     * Fills the window: the theme's screen around a card with the title, the message and
     * the buttons. Then shows it and waits until it is closed.
     */
    private static void show(JDialog dialog, Component parent, String title, String message,
                             JComponent buttons, JButton defaultButton) {
        dialog.setContentPane(content(title, message, buttons));
        if (defaultButton != null) {
            dialog.getRootPane().setDefaultButton(defaultButton);
        }
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true); // blocks until the window is closed
    }

    /** @return the inside of a window: a card on the theme's screen (also used by tests) */
    static JPanel content(String title, String message, JComponent buttons) {
        ThemedPanel screen = new ThemedPanel(new BorderLayout(), ThemedPanel.Kind.SCREEN);
        screen.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 14), ThemedPanel.Kind.CARD);
        card.add(new ThemedLabel(title, ThemedLabel.Role.TITLE, 22, true, SwingConstants.CENTER),
                BorderLayout.NORTH);
        card.add(new ThemedLabel(html(message), ThemedLabel.Role.BODY, 16, true, SwingConstants.CENTER),
                BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        screen.add(card, BorderLayout.CENTER);
        return screen;
    }

    /**
     * @return the message as HTML that wraps at {@link #TEXT_WIDTH}; plain text is escaped and
     *         its line breaks kept, text that is already HTML is used as it is
     */
    static String html(String message) {
        String body;
        if (message.startsWith("<html>")) {
            body = message.substring("<html>".length()).replace("</html>", "");
        } else {
            body = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\n", "<br>");
        }
        return "<html><div style='text-align:center;width:" + TEXT_WIDTH + "px'>" + body + "</div></html>";
    }
}
