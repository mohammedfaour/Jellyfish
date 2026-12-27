package View;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * The Question Manager screen (FR-UI-06, FR-A-06..09): a table of every question, the four
 * answers of the selected question, and buttons to add, edit and delete questions.
 * <p>
 * Like the other screens it holds no rules: {@code QuestionManagerController} gives it the
 * rows to show and reacts to its buttons. The level filter only hides rows on the screen.
 */
public class QuestionManagerView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /** The columns of the table; the four answers are shown below it for the selected row. */
    public static final String[] COLUMNS = {"ID", "Level", "Question", "Correct answer"};
    /** Text of the level filter that shows every question. */
    public static final String ALL_LEVELS = "All levels";

    private static final Color ERROR = new Color(190, 30, 30);
    private static final Color SUCCESS = new Color(20, 120, 50);

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false; // questions are changed only through the form (FR-A-10)
        }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    private final JComboBox<String> levelFilter =
            new JComboBox<>(new String[] {ALL_LEVELS, "Easy", "Medium", "Hard"});
    private final JLabel summaryLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, true,
            SwingConstants.RIGHT);
    private final JLabel questionLabel = new ThemedLabel(" ", ThemedLabel.Role.STRONG, 15, true,
            SwingConstants.LEFT);
    private final JLabel[] answerLabels = new JLabel[4];
    private final JLabel explanationLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 14, true,
            SwingConstants.LEFT);
    private final JLabel messageLabel = new ThemedLabel(" ", ThemedLabel.Role.STATUS, 15, true,
            SwingConstants.LEFT);
    private final JButton addButton = new ThemedButton("Add Question", true, 16);
    private final JButton editButton = new ThemedButton("Edit", false, 16);
    private final JButton deleteButton = new ThemedButton("Delete", false, 16);
    private final JButton menuButton = new ThemedButton("Back to Menu", false, 16);

    /** The four answers and the correct one (1-4) of every row, in the order of the model. */
    private final List<String[]> answersOfRows = new ArrayList<>();
    private final List<Integer> correctOfRows = new ArrayList<>();
    private final List<String> explanationOfRows = new ArrayList<>();

    public QuestionManagerView() {
        super(new BorderLayout(0, 12), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        add(new ThemedLabel("Question Manager", ThemedLabel.Role.TITLE, 32, false,
                SwingConstants.CENTER), BorderLayout.NORTH);
        // Everything but the title and the buttons sits on one card (FR-UI-09).
        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 10), Kind.CARD);
        card.setBorder(BorderFactory.createEmptyBorder(22, 26, 26, 26));
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        JPanel filterRow = new JPanel(new BorderLayout());
        filterRow.setOpaque(false);
        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filterLeft.setOpaque(false);
        JLabel show = new ThemedLabel("Show: ", ThemedLabel.Role.STRONG, 15, true, SwingConstants.LEFT);
        ThemedInputs.style(levelFilter);
        filterLeft.add(show);
        filterLeft.add(levelFilter);
        filterRow.add(filterLeft, BorderLayout.WEST);
        filterRow.add(summaryLabel, BorderLayout.EAST);
        top.add(filterRow, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);

        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowSorter(sorter);
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centred);
        table.getColumnModel().getColumn(1).setCellRenderer(centred);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(80);
        table.getColumnModel().getColumn(2).setPreferredWidth(560);
        table.getColumnModel().getColumn(3).setPreferredWidth(260);
        table.getSelectionModel().addListSelectionListener(e -> showSelectedAnswers());

        JPanel answers = new JPanel();
        answers.setLayout(new BoxLayout(answers, BoxLayout.Y_AXIS));
        answers.setOpaque(false);
        ThemedLabel selectedTitle = new ThemedLabel("Selected question", ThemedLabel.Role.STRONG, 13,
                true, SwingConstants.LEFT);
        answers.add(selectedTitle);
        answers.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 2));
        answers.add(questionLabel);
        for (int i = 0; i < answerLabels.length; i++) {
            answerLabels[i] = new ThemedLabel(" ", ThemedLabel.Role.STATUS, 15, true, SwingConstants.LEFT);
            answers.add(answerLabels[i]);
        }
        answers.add(explanationLabel);

        JScrollPane scroll = new JScrollPane(table);
        ThemedTable.style(table, scroll);
        JPanel centre = new JPanel(new BorderLayout(0, 10));
        centre.setOpaque(false);
        centre.add(scroll, BorderLayout.CENTER);
        JPanel lower = new JPanel(new BorderLayout(0, 6));
        lower.setOpaque(false);
        lower.add(answers, BorderLayout.CENTER);
        lower.add(messageLabel, BorderLayout.SOUTH);
        centre.add(lower, BorderLayout.SOUTH);
        card.add(centre, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {addButton, editButton, deleteButton, menuButton}) {
            button.setPreferredSize(new Dimension(180, 48));
            buttons.add(button);
        }
        add(buttons, BorderLayout.SOUTH);

        levelFilter.addActionListener(e -> applyFilter());
        updateButtons();
    }

    /**
     * Shows the questions. Each row is {id, level, question, correct answer, answer 1..4,
     * number of the correct answer (1-4), explanation}; the table shows the first four values.
     *
     * @param rows the questions, already in the order to show
     */
    public void showQuestions(List<String[]> rows) {
        tableModel.setRowCount(0);
        answersOfRows.clear();
        correctOfRows.clear();
        explanationOfRows.clear();
        for (String[] row : rows) {
            tableModel.addRow(new Object[] {row[0], row[1], row[2], row[3]});
            answersOfRows.add(new String[] {row[4], row[5], row[6], row[7]});
            correctOfRows.add(Integer.parseInt(row[8]));
            explanationOfRows.add(row.length > 9 ? row[9] : "");
        }
        showSelectedAnswers();
    }

    /** @param text a short summary such as the number of questions of every level */
    public void showSummary(String text) {
        summaryLabel.setText(text);
    }

    /** Shows a message in green (a change was saved) or red (a change was refused). */
    public void showMessage(String text, boolean isError) {
        messageLabel.setForeground(isError ? ERROR : SUCCESS);
        messageLabel.setText(text == null || text.isEmpty() ? " " : text);
    }

    /** @return the text of the message line */
    public String getMessage() {
        return messageLabel.getText();
    }

    /** @return the id of the selected question, or -1 if no row is selected */
    public int getSelectedId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return -1;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return Integer.parseInt(String.valueOf(tableModel.getValueAt(modelRow, 0)));
    }

    /** Selects the row of a question, for example after it was added or edited. */
    public void selectQuestion(int id) {
        for (int modelRow = 0; modelRow < tableModel.getRowCount(); modelRow++) {
            if (String.valueOf(id).equals(String.valueOf(tableModel.getValueAt(modelRow, 0)))) {
                int viewRow = table.convertRowIndexToView(modelRow);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    /**
     * Asks the administrator to confirm a delete (FR-A-09).
     *
     * @param id       the id of the question
     * @param question its text
     * @return true if the administrator clicked Yes
     */
    public boolean confirmDelete(int id, String question) {
        return ThemedDialogs.confirm(this, "Delete question",
                "Delete question " + id + "?\n\n" + question, "Delete", "Keep it");
    }

    /** @return how many rows the table shows with the current filter */
    public int getVisibleRowCount() {
        return table.getRowCount();
    }

    public void addAddListener(ActionListener listener) {
        addButton.addActionListener(listener);
    }

    public void addEditListener(ActionListener listener) {
        editButton.addActionListener(listener);
    }

    public void addDeleteListener(ActionListener listener) {
        deleteButton.addActionListener(listener);
    }

    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }

    private void applyFilter() {
        String chosen = (String) levelFilter.getSelectedItem();
        if (chosen == null || ALL_LEVELS.equals(chosen)) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("^" + chosen + "$", 1));
        }
        showSelectedAnswers();
    }

    private void showSelectedAnswers() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            questionLabel.setText("Select a question to see all of it and its four answers.");
            answerLabels[0].setText(" ");
            for (int i = 1; i < answerLabels.length; i++) {
                answerLabels[i].setText(" ");
            }
            explanationLabel.setText(" ");
        } else {
            int modelRow = table.convertRowIndexToModel(viewRow);
            // The whole question, wrapped: the table cuts long questions off.
            questionLabel.setText("<html><div style='width:820px'>"
                    + escape(String.valueOf(tableModel.getValueAt(modelRow, 2))) + "</div></html>");
            String[] answers = answersOfRows.get(modelRow);
            int correct = correctOfRows.get(modelRow);
            for (int i = 0; i < answerLabels.length; i++) {
                boolean isCorrect = i + 1 == correct;
                answerLabels[i].setText((char) ('A' + i) + ".  " + answers[i]
                        + (isCorrect ? "   (correct answer)" : ""));
                answerLabels[i].setForeground(isCorrect ? SUCCESS : Color.DARK_GRAY);
            }
            String explanation = explanationOfRows.get(modelRow);
            explanationLabel.setText(explanation == null || explanation.isBlank() ? "No explanation yet."
                    : "<html><div style='width:820px'><b>Why:</b> " + escape(explanation) + "</div></html>");
        }
        updateButtons();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
    }
}
