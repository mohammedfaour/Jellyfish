package View;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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
import java.awt.FlowLayout;
import java.awt.Font;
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
public class QuestionManagerView extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The columns of the table; the four answers are shown below it for the selected row. */
    public static final String[] COLUMNS = {"ID", "Level", "Question", "Correct answer"};
    /** Text of the level filter that shows every question. */
    public static final String ALL_LEVELS = "All levels";

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color ERROR = new Color(190, 30, 30);
    private static final Color SUCCESS = new Color(20, 120, 50);
    private static final Font TEXT = new Font("Arial", Font.PLAIN, 15);
    private static final Font BOLD = new Font("Arial", Font.BOLD, 15);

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
    private final JLabel summaryLabel = new JLabel(" ");
    private final JLabel questionLabel = new JLabel(" ");
    private final JLabel[] answerLabels = new JLabel[4];
    private final JLabel messageLabel = new JLabel(" ");
    private final JButton addButton = new JButton("Add Question");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton menuButton = new JButton("Back to Menu");

    /** The four answers and the correct one (1-4) of every row, in the order of the model. */
    private final List<String[]> answersOfRows = new ArrayList<>();
    private final List<Integer> correctOfRows = new ArrayList<>();

    public QuestionManagerView() {
        setLayout(new BorderLayout(0, 12));
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 36, 24, 36));

        JLabel title = new JLabel("Question Manager", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 32));
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        JPanel filterRow = new JPanel(new BorderLayout());
        filterRow.setOpaque(false);
        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filterLeft.setOpaque(false);
        JLabel show = new JLabel("Show: ");
        show.setFont(BOLD);
        levelFilter.setFont(TEXT);
        filterLeft.add(show);
        filterLeft.add(levelFilter);
        summaryLabel.setFont(TEXT);
        filterRow.add(filterLeft, BorderLayout.WEST);
        filterRow.add(summaryLabel, BorderLayout.EAST);
        top.add(filterRow, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        table.setFont(TEXT);
        table.setRowHeight(26);
        table.getTableHeader().setFont(BOLD);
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
        answers.setBackground(Color.WHITE);
        answers.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Selected question"),
                BorderFactory.createEmptyBorder(4, 8, 6, 8)));
        questionLabel.setFont(BOLD);
        answers.add(questionLabel);
        for (int i = 0; i < answerLabels.length; i++) {
            answerLabels[i] = new JLabel(" ");
            answerLabels[i].setFont(TEXT);
            answers.add(answerLabels[i]);
        }

        JPanel centre = new JPanel(new BorderLayout(0, 10));
        centre.setOpaque(false);
        centre.add(new JScrollPane(table), BorderLayout.CENTER);
        centre.add(answers, BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);

        messageLabel.setFont(BOLD);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {addButton, editButton, deleteButton, menuButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 17));
            button.setFocusPainted(false);
            buttons.add(button);
        }
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        levelFilter.addActionListener(e -> applyFilter());
        updateButtons();
    }

    /**
     * Shows the questions. Each row is {id, level, question, correct answer, answer 1..4,
     * number of the correct answer (1-4)}; the table shows the first four values.
     *
     * @param rows the questions, already in the order to show
     */
    public void showQuestions(List<String[]> rows) {
        tableModel.setRowCount(0);
        answersOfRows.clear();
        correctOfRows.clear();
        for (String[] row : rows) {
            tableModel.addRow(new Object[] {row[0], row[1], row[2], row[3]});
            answersOfRows.add(new String[] {row[4], row[5], row[6], row[7]});
            correctOfRows.add(Integer.parseInt(row[8]));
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
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete question " + id + "?\n\n" + question, "Delete question",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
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
                answerLabels[i].setFont(isCorrect ? BOLD : TEXT);
            }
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
