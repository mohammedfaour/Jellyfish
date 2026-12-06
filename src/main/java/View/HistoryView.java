package View;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.List;

/**
 * Game History screen (FR-H-03, FR-UI-05): a read-only table of the finished games, with
 * the eight fields of the course CSV file.
 * <ul>
 *   <li>An empty place of a 2- or 3-player game is shown as a dash (FR-H-04).</li>
 *   <li>If some saved rows could not be read, a warning says how many were skipped and
 *       the readable rows are still shown (FR-H-06).</li>
 *   <li>The table cannot be edited (FR-H-07); clicking a column title sorts by it.</li>
 * </ul>
 * The view only shows the rows the controller gives it; reading the CSV file is done in
 * the Model.
 */
public class HistoryView extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Column titles, in the order of the eight CSV fields. */
    public static final String[] COLUMNS = {"Game ID", "Difficulty", "Date and time",
        "1st place", "2nd place", "3rd place", "4th place", "Duration"};
    /** Shown instead of an empty place (FR-H-04). */
    public static final String EMPTY_PLACE = "-";

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final String TABLE = "TABLE";
    private static final String NO_GAMES = "NO_GAMES";

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false; // history is read-only (FR-H-07)
        }
    };
    private final JTable table = new JTable(tableModel);
    private final CardLayout centreCards = new CardLayout();
    private final JPanel centre = new JPanel(centreCards);
    private final JLabel warningLabel = new JLabel(" ");
    private final JButton menuButton = new JButton("Back to Menu");

    public HistoryView() {
        setLayout(new BorderLayout(0, 12));
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("Game History", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 32));
        add(title, BorderLayout.NORTH);

        table.setFont(new Font("Arial", Font.PLAIN, 15));
        table.setRowHeight(26);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 15));
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowSorter(new TableRowSorter<>(tableModel));
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Object.class, centred);
        table.getColumnModel().getColumn(2).setPreferredWidth(190); // date and time is the longest

        JLabel noGames = new JLabel("No finished games yet.", SwingConstants.CENTER);
        noGames.setFont(new Font("Arial", Font.PLAIN, 18));
        centre.setOpaque(false);
        centre.add(new JScrollPane(table), TABLE);
        centre.add(noGames, NO_GAMES);
        add(centre, BorderLayout.CENTER);

        warningLabel.setForeground(new Color(190, 30, 30));
        warningLabel.setFont(new Font("Arial", Font.BOLD, 14));
        menuButton.setFont(new Font("Arial", Font.BOLD, 17));
        menuButton.setFocusPainted(false);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(warningLabel, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setOpaque(false);
        buttons.add(menuButton);
        bottom.add(buttons, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    /**
     * Shows the saved games.
     *
     * @param rows        one row per game, each with the eight CSV fields in order; an empty
     *                    or missing value is shown as a dash
     * @param skippedRows how many saved rows could not be read (0 for none)
     */
    public void showRecords(List<String[]> rows, int skippedRows) {
        tableModel.setRowCount(0);
        for (String[] row : rows) {
            Object[] cells = new Object[COLUMNS.length];
            for (int i = 0; i < COLUMNS.length; i++) {
                String value = i < row.length && row[i] != null ? row[i].trim() : "";
                cells[i] = value.isEmpty() ? EMPTY_PLACE : value;
            }
            tableModel.addRow(cells);
        }
        centreCards.show(centre, rows.isEmpty() ? NO_GAMES : TABLE);
        if (skippedRows > 0) {
            warningLabel.setText("Warning: " + skippedRows + " saved "
                    + (skippedRows == 1 ? "game could" : "games could")
                    + " not be read and " + (skippedRows == 1 ? "is" : "are")
                    + " not shown. The history file was not changed.");
        } else {
            warningLabel.setText(" ");
        }
    }

    /**
     * Shows that the history cannot be shown at all, e.g. the file has a wrong header
     * (DATA-02). The table is emptied and the message is shown in red.
     */
    public void showProblem(String message) {
        tableModel.setRowCount(0);
        centreCards.show(centre, NO_GAMES);
        warningLabel.setText(message);
    }

    /** @return number of rows in the table (used by tests) */
    public int getRowCount() {
        return tableModel.getRowCount();
    }

    /** @return the text shown in a cell (used by tests) */
    public String getCell(int row, int column) {
        return String.valueOf(tableModel.getValueAt(row, column));
    }

    /** @return the warning about unreadable rows, or a blank text */
    public String getWarning() {
        return warningLabel.getText();
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }
}
