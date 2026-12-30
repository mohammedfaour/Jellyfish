package View;

import Model.QuestionLevel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * The four-option question window (FR-UI-04, FR-Q-02, FR-Q-05).
 * <p>
 * It shows who must answer, the question level in its board colour, the question and
 * four options. The player chooses one option and presses Submit - only once. The window
 * then marks the correct option in green (and a wrong choice in red), says whether the
 * answer was correct, shows why the correct answer is right (the question's explanation,
 * bonus), and the player closes it with Continue.
 * <p>
 * The window only asks and shows; what the answer does to the piece is decided by the
 * Model. It is modal: {@link #ask} returns only after the player pressed Continue.
 * <p>
 * The window is drawn by the theme in use (FR-UI-09): a card on the theme's background,
 * with the theme's fonts, the level in the theme's question colour and themed buttons.
 */
public final class QuestionDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final Color RIGHT = new Color(200, 235, 200);
    private static final Color WRONG = new Color(245, 195, 195);
    private static final Color RIGHT_TEXT = new Color(30, 120, 50);
    private static final Color WRONG_TEXT = new Color(180, 30, 30);
    /** Options longer than this wrap onto a second line. */
    private static final int MAX_OPTION_CHARS = 60;
    /** Width of a wrapped option, so the window keeps its normal width of about 560 pixels. */
    private static final int OPTION_WRAP_WIDTH = 440;

    private final ArrayList<String> options;
    private final int correctIndex;
    private final ArrayList<JRadioButton> optionButtons = new ArrayList<>();
    private final JButton actionButton = new ThemedButton("Submit", true, 16);
    private final JLabel resultLabel = new ThemedLabel(" ", ThemedLabel.Role.STATUS, 15, true,
            javax.swing.SwingConstants.LEFT);
    /** Why the correct answer is right; hidden until the answer is submitted. */
    private final JTextArea explanationArea = new JTextArea();
    private final String explanation;
    private final transient Theme theme = ThemeManager.get().current();
    private int chosenIndex = -1;
    private boolean submitted;

    /** Package-private for tests; the game uses {@link #ask}. */
    QuestionDialog(Window owner, String playerName, QuestionLevel level, String question,
                           List<String> options, int correctIndex, String explanation) {
        super(owner, "Question", ModalityType.APPLICATION_MODAL);
        this.options = new ArrayList<>(options);
        this.correctIndex = correctIndex;
        this.explanation = explanation == null ? "" : explanation.trim();
        // The player must answer: closing the window does nothing until the answer is shown.
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        // A card on the theme's background, like the other windows of the game (FR-UI-09).
        ThemedPanel screen = new ThemedPanel(new BorderLayout(), ThemedPanel.Kind.SCREEN);
        screen.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        ThemedPanel content = new ThemedPanel(new BorderLayout(0, 12), ThemedPanel.Kind.CARD);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 28, 26));
        content.add(createHeader(playerName, level), BorderLayout.NORTH);
        content.add(createBody(question), BorderLayout.CENTER);
        content.add(createFooter(), BorderLayout.SOUTH);
        screen.add(content, BorderLayout.CENTER);
        setContentPane(screen);

        actionButton.addActionListener(e -> {
            if (submitted) {
                dispose();
            } else {
                submit();
            }
        });
        getRootPane().setDefaultButton(actionButton);
        ChoiceKeys.letters(getRootPane(), optionButtons);       // A to D choose, Enter submits (bonus)
        actionButton.setToolTipText("With the keyboard: A to D choose an answer, Enter presses this button.");
        pack();
        setMinimumSize(new Dimension(560, getHeight()));
        setLocationRelativeTo(owner);
    }

    /**
     * Shows the question and waits until the player has answered and pressed Continue.
     *
     * @param parent       the window the question belongs to (used for position and modality)
     * @param playerName   the player who must answer
     * @param level        the level of the Question square
     * @param question     the question text
     * @param options      exactly four distinct answer options (FR-Q-02)
     * @param correctIndex index (0-3) of the correct option
     * @return the index (0-3) of the option the player submitted
     */
    public static int ask(Component parent, String playerName, QuestionLevel level, String question,
                          List<String> options, int correctIndex) {
        return ask(parent, playerName, level, question, options, correctIndex, "");
    }

    /**
     * Like {@link #ask(Component, String, QuestionLevel, String, List, int)}, and after the
     * answer the window also shows why the correct answer is right.
     *
     * @param explanation the explanation of the question; empty or null shows none
     * @return the index (0-3) of the option the player submitted
     */
    public static int ask(Component parent, String playerName, QuestionLevel level, String question,
                          List<String> options, int correctIndex, String explanation) {
        if (options.size() != 4 || options.stream().distinct().count() != 4) {
            throw new IllegalArgumentException("a question needs four different options");
        }
        if (correctIndex < 0 || correctIndex > 3) {
            throw new IllegalArgumentException("correct option must be 0-3: " + correctIndex);
        }
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null && parent instanceof Window window) {
            owner = window;
        }
        QuestionDialog dialog = new QuestionDialog(owner, playerName, level, question, options,
                correctIndex, explanation);
        dialog.setVisible(true); // blocks until the dialog is closed
        return dialog.chosenIndex;
    }

    private JComponent createHeader(String playerName, QuestionLevel level) {
        JLabel header = new JLabel(playerName + " - " + level.getDisplayName() + " question");
        header.setFont(theme.titleFont(19));
        header.setOpaque(true);
        header.setBackground(theme.questionColor(level));
        header.setForeground(readableOn(theme.questionColor(level)));
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        return header;
    }

    private JComponent createBody(String question) {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JTextArea text = new JTextArea(question);
        text.setFont(theme.bodyFont(Font.BOLD, 17));
        text.setForeground(theme.panelText());
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setColumns(36);
        // pack() asks for the height of the text before the text has a width, so a long
        // question counted as one line: the window was too short and the last options were
        // cut off. Giving the text its width first makes its height count every wrapped line.
        text.setSize(text.getPreferredSize().width, Short.MAX_VALUE);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(text);
        body.add(Box.createVerticalStrut(12));

        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < options.size(); i++) {
            JRadioButton button = new JRadioButton(optionLabel(i, options.get(i)));
            button.setFont(theme.bodyFont(Font.PLAIN, 15));
            button.setForeground(theme.panelText());
            button.setBackground(theme.fieldBackground());
            button.setFocusPainted(false);
            button.setOpaque(true);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(theme.fieldBorder(), 1),
                    BorderFactory.createEmptyBorder(5, 6, 5, 6)));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
            int index = i;
            button.addActionListener(e -> {
                if (submitted) {
                    // One submission only: keep the answer that was submitted.
                    optionButtons.get(chosenIndex).setSelected(true);
                    return;
                }
                chosenIndex = index;
                actionButton.setEnabled(true);
            });
            group.add(button);
            optionButtons.add(button);
            body.add(button);
            body.add(Box.createVerticalStrut(4));
        }

        explanationArea.setFont(theme.bodyFont(Font.PLAIN, 15));
        explanationArea.setForeground(theme.panelText());
        explanationArea.setBackground(theme.fieldBackground());
        explanationArea.setOpaque(true);
        explanationArea.setLineWrap(true);
        explanationArea.setWrapStyleWord(true);
        explanationArea.setEditable(false);
        explanationArea.setFocusable(false);
        explanationArea.setColumns(36);
        explanationArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, theme.accent()),
                BorderFactory.createEmptyBorder(6, 10, 6, 8)));
        explanationArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        explanationArea.setVisible(false); // shown after Submit
        body.add(Box.createVerticalStrut(8));
        body.add(explanationArea);
        return body;
    }

    /**
     * @return "A.  option"; a long option wraps onto more lines (HTML with a fixed width),
     *         so the window does not grow wider than the screen
     */
    static String optionLabel(int index, String option) {
        String label = (char) ('A' + index) + ".  " + option;
        if (label.length() <= MAX_OPTION_CHARS) {
            return label;
        }
        String escaped = label.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replaceFirst("\\.  ", ".&nbsp; "); // HTML would join the two spaces after "A."
        return "<html><body style='width: " + OPTION_WRAP_WIDTH + "px'>" + escaped + "</body></html>";
    }

    private JComponent createFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.add(resultLabel, BorderLayout.CENTER);

        actionButton.setPreferredSize(new Dimension(150, 46));
        actionButton.setEnabled(false); // nothing chosen yet
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(actionButton);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    /** @return black or white, whichever is easier to read on the given colour */
    static Color readableOn(Color background) {
        double light = 0.299 * background.getRed() + 0.587 * background.getGreen()
                + 0.114 * background.getBlue();
        return light > 150 ? new Color(30, 30, 30) : Color.WHITE;
    }

    /** The answer is submitted once (FR-Q-05): lock the options and show the result. */
    private void submit() {
        submitted = true;
        optionButtons.get(correctIndex).setBackground(RIGHT);
        // A happy sound for a right answer, an "oops" for a wrong one (FR-UI-11, proposed).
        SoundManager.get().play(chosenIndex == correctIndex ? Sound.CORRECT : Sound.WRONG);
        if (chosenIndex == correctIndex) {
            resultLabel.setForeground(RIGHT_TEXT);
            resultLabel.setText("Correct!");
        } else {
            optionButtons.get(chosenIndex).setBackground(WRONG);
            resultLabel.setForeground(WRONG_TEXT);
            resultLabel.setText("<html>Wrong. The correct answer is "
                    + (char) ('A' + correctIndex) + ".</html>");
        }
        actionButton.setText("Continue");
        if (!explanation.isEmpty()) {
            explanationArea.setText("Why: " + explanation);
            explanationArea.setSize(explanationArea.getPreferredSize().width, Short.MAX_VALUE);
            explanationArea.setVisible(true);
            int width = getWidth();
            pack();
            setSize(Math.max(width, getWidth()), getHeight());
            setLocationRelativeTo(getOwner());
        }
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    }
}
