package View;

import Model.MatchReport;
import Model.PlayerMatchStats;
import Model.SurpriseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The Advanced Match Report (bonus, Exercise 7): what every player did in the match that has
 * just ended. It opens from the results screen and goes back to it.
 * <ul>
 *   <li>a summary line: level, game time, number of players, winner;</li>
 *   <li>a table with one line per player, in the order of the places; resting the mouse on a
 *       column title says how the number is counted;</li>
 *   <li>a comparison: bars in the players' colours for captures, accuracy and sixes;</li>
 *   <li>the Surprise events of the match, by type and player.</li>
 * </ul>
 * The view only shows the {@link MatchReport} the controller gives it; every number is counted
 * in the Model.
 */
public class MatchReportView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /** The columns of the player table and how each number is counted (the column tooltips). */
    static final String[][] COLUMNS = {
        {"Place", "1st to 4th; the last player did not finish"},
        {"Player", "Name and colour"},
        {"Type", "Human, or which computer played"},
        {"Captures", "Opponent pieces this player sent back to their castle (moves, questions and Surprise moves)"},
        {"Captured", "This player's pieces that opponents captured"},
        {"Right", "Questions answered right"},
        {"Wrong", "Questions answered wrong"},
        {"Accuracy", "Right answers out of all answers; N/A if no question was answered"},
        {"Turns", "Turns in which the player rolled; extra rolls after a 6 are the same turn"},
        {"Sixes", "Rolls of the regular die that showed 6, the special roll included"},
        {"Skipped", "Turns (or the extra roll of a 6) lost to the Surprise event \"Lose a turn\""},
        {"Surprises", "Surprise events drawn for this player's pieces"},
    };

    private final ThemedLabel summary = new ThemedLabel(" ", ThemedLabel.Role.BODY, 17, true, SwingConstants.CENTER);
    private final DefaultTableModel playerModel = readOnlyModel(names(COLUMNS));
    private final JTable playerTable = new JTable(playerModel) {
        private static final long serialVersionUID = 1L;

        @Override
        protected JTableHeader createDefaultTableHeader() {
            return new JTableHeader(columnModel) {
                private static final long serialVersionUID = 1L;

                @Override
                public String getToolTipText(MouseEvent e) {
                    int column = columnAtPoint(e.getPoint());
                    return column < 0 ? null : COLUMNS[convertColumnIndexToModel(column)][1];
                }
            };
        }
    };
    private final DefaultTableModel surpriseModel = readOnlyModel(new String[] {"Surprise event"});
    private final JTable surpriseTable = new JTable(surpriseModel);
    private final MatchChart chart = new MatchChart();
    private final ThemedLabel surpriseTitle = title("Surprise events");
    private final JButton backButton = new ThemedButton("Back to Results", true, 17);
    private transient MatchReport report;

    public MatchReportView() {
        super(new BorderLayout(0, 12), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(18, 32, 18, 32));

        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        top.add(new ThemedLabel("Match Report", ThemedLabel.Role.TITLE, 34, false, SwingConstants.CENTER));
        top.add(summary);
        add(top, BorderLayout.NORTH);

        ThemedPanel card = new ThemedPanel(new BorderLayout(0, 14), Kind.CARD);
        card.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        card.add(table(playerTable, 152), BorderLayout.NORTH);
        JPanel lower = new JPanel(new GridLayout(1, 2, 22, 0));
        lower.setOpaque(false);
        lower.add(titled(title("Comparison"), chart));
        lower.add(titled(surpriseTitle, table(surpriseTable, 190)));
        card.add(lower, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setOpaque(false);
        backButton.setPreferredSize(new Dimension(220, 50));
        buttons.add(backButton);
        add(buttons, BorderLayout.SOUTH);
    }

    private static String[] names(String[][] columns) {
        String[] names = new String[columns.length];
        for (int i = 0; i < columns.length; i++) {
            names[i] = columns[i][0];
        }
        return names;
    }

    private static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JScrollPane table(JTable table, int height) {
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowSelectionAllowed(false);
        table.setFocusable(false);
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Object.class, centred);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(600, height));
        ThemedTable.style(table, scroll);
        return scroll;
    }

    private static ThemedLabel title(String text) {
        return new ThemedLabel(text, ThemedLabel.Role.STRONG, 16, true, SwingConstants.LEFT);
    }

    private static JPanel titled(ThemedLabel title, java.awt.Component content) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(title, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Shows a report.
     *
     * @param report the report of the match that has just ended
     */
    public void showReport(MatchReport report) {
        if (report == null) {
            throw new IllegalArgumentException("report must not be null");
        }
        this.report = report;
        List<PlayerMatchStats> players = report.players();
        summary.setText(level(report) + "  \u00b7  Game time " + report.durationText() + "  \u00b7  "
                + players.size() + " players  \u00b7  Winner: " + report.winner().name()
                + (report.complete() ? "" : "  (not finished)"));

        playerModel.setRowCount(0);
        for (PlayerMatchStats p : players) {
            playerModel.addRow(row(p));
        }
        int[] widths = {48, 130, 118, 68, 68, 48, 52, 70, 48, 48, 62, 72};
        for (int i = 0; i < widths.length; i++) {
            playerTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        List<String> columns = new ArrayList<>(List.of("Surprise event"));
        for (PlayerMatchStats p : players) {
            columns.add(p.name());
        }
        columns.add("Total");
        surpriseModel.setColumnIdentifiers(columns.toArray());
        surpriseModel.setRowCount(0);
        for (SurpriseEvent event : SurpriseEvent.values()) {
            List<Object> row = new ArrayList<>(List.of(event.getTitle()));
            for (PlayerMatchStats p : players) {
                row.add(p.surprises(event));
            }
            row.add(report.surpriseTotal(event));
            surpriseModel.addRow(row.toArray());
        }
        surpriseTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        for (int i = 1; i < surpriseTable.getColumnCount(); i++) {
            surpriseTable.getColumnModel().getColumn(i).setPreferredWidth(46);
        }
        // The Easy board has no Surprise squares (FR-B-04): its zeros are not missing data.
        surpriseTitle.setText(report.difficulty() == Model.Difficulty.EASY
                ? "Surprise events (the Easy board has none)" : "Surprise events");

        chart.setPlayers(players);
        revalidate();
        repaint();
    }

    /** @return one line of the player table */
    static Object[] row(PlayerMatchStats p) {
        return new Object[] {
            p.place() == 0 ? "-" : ordinal(p.place()),
            p.name() + " (" + p.color().getDisplayName() + ")",
            p.type().getDisplayName(),
            p.captures(), p.timesCaptured(), p.rightAnswers(), p.wrongAnswers(), p.accuracyText(),
            p.turnsPlayed(), p.sixesRolled(), p.skippedTurns(), p.surpriseCount()};
    }

    private static String level(MatchReport report) {
        String name = report.difficulty().name();
        return name.charAt(0) + name.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private static String ordinal(int place) {
        return switch (place) {
            case 1 -> "1st";
            case 2 -> "2nd";
            case 3 -> "3rd";
            default -> place + "th";
        };
    }

    /** @param listener called when "Back to Results" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    /** @return the report on the screen, or null before the first one (tests) */
    MatchReport getReport() {
        return report;
    }

    /** @return the text of the summary line (tests) */
    String getSummaryText() {
        return summary.getText();
    }

    /** @return the player table (tests) */
    JTable getPlayerTable() {
        return playerTable;
    }

    /** @return the comparison chart (tests) */
    MatchChart getChart() {
        return chart;
    }

    /** @return the title over the Surprise table (tests) */
    String getSurpriseTitle() {
        return surpriseTitle.getText();
    }

    /** @return the Surprise table (tests) */
    JTable getSurpriseTable() {
        return surpriseTable;
    }
}
