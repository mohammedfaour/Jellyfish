package View;

import Model.QuestionLevel;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The window for adding or editing a question (FR-A-07, FR-A-08): the question text, the
 * four answers, which answer is correct, the level and an optional explanation (bonus).
 * <p>
 * Save does not close the window by itself: it hands the typed values to the controller,
 * which checks them (FR-A-10). If the controller returns an error message, the message is
 * shown in red and the window stays open with everything the administrator typed; if it
 * returns null, the question was saved and the window closes.
 */
public final class QuestionFormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final Font TEXT = new Font("Arial", Font.PLAIN, 15);
    private static final Font BOLD = new Font("Arial", Font.BOLD, 15);

    /**
     * What the administrator typed.
     *
     * @param text         the question text
     * @param answers      the four answers, in order A-D
     * @param correctIndex which answer is correct, 0-3, or -1 if none was chosen
     * @param level        the level
     * @param explanation  why the correct answer is right; may be empty
     */
    public record Values(String text, List<String> answers, int correctIndex, QuestionLevel level,
                         String explanation) {

        /** Values without an explanation. */
        public Values(String text, List<String> answers, int correctIndex, QuestionLevel level) {
            this(text, answers, correctIndex, level, "");
        }
    }

    private final JTextArea questionArea = new JTextArea(3, 46);
    private final JTextField[] answerFields = new JTextField[4];
    private final JRadioButton[] correctButtons = new JRadioButton[4];
    private final JComboBox<QuestionLevel> levelBox = new JComboBox<>(QuestionLevel.values());
    private final JTextArea explanationArea = new JTextArea(3, 46);
    private final JLabel errorLabel = new JLabel(" ");
    private final Function<Values, String> onSave;
    private boolean saved;

    private QuestionFormDialog(Window owner, String title, Values initial,
                               Function<Values, String> onSave) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.onSave = onSave;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;

        questionArea.setFont(TEXT);
        questionArea.setLineWrap(true);
        questionArea.setWrapStyleWord(true);
        addRow(form, c, 0, "Question:", new JScrollPane(questionArea));

        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            answerFields[i] = new JTextField(40);
            answerFields[i].setFont(TEXT);
            correctButtons[i] = new JRadioButton("correct");
            correctButtons[i].setFont(TEXT);
            group.add(correctButtons[i]);
            JPanel line = new JPanel(new BorderLayout(8, 0));
            line.add(answerFields[i], BorderLayout.CENTER);
            line.add(correctButtons[i], BorderLayout.EAST);
            addRow(form, c, 1 + i, "Answer " + (char) ('A' + i) + ":", line);
        }

        levelBox.setFont(TEXT);
        levelBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                if (value instanceof QuestionLevel level) {
                    setText(level.getDisplayName()); // "Easy", not "EASY"
                }
                return this;
            }
        });
        JPanel levelLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        levelLine.add(levelBox);
        addRow(form, c, 5, "Level:", levelLine);

        explanationArea.setFont(TEXT);
        explanationArea.setLineWrap(true);
        explanationArea.setWrapStyleWord(true);
        explanationArea.setToolTipText("Optional: shown to the player after the answer");
        addRow(form, c, 6, "Explanation:", new JScrollPane(explanationArea));

        errorLabel.setFont(BOLD);
        errorLabel.setForeground(new Color(190, 30, 30));
        c.gridx = 0;
        c.gridy = 7;
        c.gridwidth = 2;
        form.add(errorLabel, c);

        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");
        for (JButton button : new JButton[] {saveButton, cancelButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 16));
            button.setFocusPainted(false);
        }
        saveButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);

        if (initial != null) {
            questionArea.setText(initial.text());
            for (int i = 0; i < 4; i++) {
                answerFields[i].setText(initial.answers().get(i));
            }
            if (initial.correctIndex() >= 0 && initial.correctIndex() < 4) {
                correctButtons[initial.correctIndex()].setSelected(true);
            }
            levelBox.setSelectedItem(initial.level());
            explanationArea.setText(initial.explanation() == null ? "" : initial.explanation());
        }

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Opens the window and waits until it is closed.
     *
     * @param parent  any component of the screen behind the window
     * @param title   "Add question" or "Edit question N"
     * @param initial the values to start with when editing, or null to start empty
     * @param onSave  checks and saves the values; returns null when saved, otherwise the
     *                message to show
     * @return true if the question was saved, false if the window was cancelled or closed
     */
    public static boolean open(Component parent, String title, Values initial,
                               Function<Values, String> onSave) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        QuestionFormDialog dialog = new QuestionFormDialog(owner, title, initial, onSave);
        dialog.setVisible(true);
        return dialog.saved;
    }

    private void save() {
        List<String> answers = new ArrayList<>();
        for (JTextField field : answerFields) {
            answers.add(field.getText());
        }
        int correct = -1;
        for (int i = 0; i < 4; i++) {
            if (correctButtons[i].isSelected()) {
                correct = i;
            }
        }
        Values values = new Values(questionArea.getText(), answers, correct,
                (QuestionLevel) levelBox.getSelectedItem(), explanationArea.getText());
        String error = onSave.apply(values);
        if (error == null) {
            saved = true;
            dispose();
        } else {
            errorLabel.setText(error);
            pack();
        }
    }

    private static void addRow(JPanel form, GridBagConstraints c, int row, String label,
                               JComponent field) {
        JLabel text = new JLabel(label);
        text.setFont(BOLD);
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        form.add(text, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
    }
}
