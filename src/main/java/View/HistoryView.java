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
import java.awt.Dimension;
import java.awt.FlowLayout;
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
 * the Model. The screen is drawn by the theme in use (FR-UI-09).
 */
public class HistoryView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /** Column titles, in the order of the eight CSV fields. */
    public static final String[] COLUMNS = {"Game ID", "Difficulty", "Date and time",
        "1st place", "2nd place", "3rd place", "4th place", "Duration"};
    /** Shown instead of an empty place (FR-H-04). */
    public static final String EMPTY_PLACE = "-";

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
    private final JLabel warningLabel = new ThemedLabel(" ", ThemedLabel.Role.ERROR, 14, true,
            SwingConstants.LEFT);
    private final JButton menuButton = new ThemedButton("Back to Menu", false, 17);

    public HistoryView() {
        super(new BorderLayout(0, 16), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 26, 40));

        add(new ThemedLabel("Game History", ThemedLabel.Role.TITLE, 34, false, SwingConstants.CENTER),
                BorderLayout.NORTH);

        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowSorter(new TableRowSorter<>(tableModel));
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Object.class, centred);
        table.getColumnModel().getColumn(2).setPreferredWidth(190); // date and time is the longest

        JLabel noGames = new ThemedLabel("No finished games yet.", ThemedLabel.Role.BODY, 18, true,
                SwingConstants.CENTER);
        JScrollPane scroll = new JScrollPane(table);
        ThemedTable.style(table, scroll);
        centre.setOpaque(false);
        centre.add(scroll, TABLE);
        centre.add(noGames, NO_GAMES);

        // The table and its warning sit on a card in the middle of the screen.
        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 8), Kind.CARD);
        card.add(centre, BorderLayout.CENTER);
        card.add(warningLabel, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        menuButton.setPreferredSize(new Dimension(200, 50));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setOpaque(false);
        buttons.add(menuButton);
        add(buttons, BorderLayout.SOUTH);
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
