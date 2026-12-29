package View;

import Model.Difficulty;
import Model.Leaderboard;
import Model.PlayerStatistics;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Player Statistics screen (bonus, FR-H-08 and FR-H-09 proposed): the winners' podium, a
 * chart of the wins, a table with the numbers of every player, and the badges of the player
 * chosen in the table. A list at the top shows all the games or only one level.
 * <p>
 * The view only shows the {@link Leaderboard} the controller gives it; the numbers and the
 * rules of the badges are in the Model. The screen is drawn by the theme in use (FR-UI-09).
 */
public class StatisticsView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    /** Column titles of the table. */
    static final String[] COLUMNS = {"#", "Player", "Games", "Wins", "Win rate", "Avg. place",
        "Fastest win", "Best streak"};
    /** Shown for a player who has not won yet. */
    static final String NONE = "-";
    static final String ALL_LEVELS = "All levels";

    private static final String PLAYERS = "PLAYERS";
    private static final String EMPTY = "EMPTY";
    /** How long the podium and the bars grow when the screen opens, in milliseconds. */
    private static final int GROW_MS = 700;

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JComboBox<String> levelBox = ThemedInputs.style(new JComboBox<>(levelNames()));
    private final PodiumPanel podium = new PodiumPanel();
    private final WinsChart chart = new WinsChart();
    private final BadgePanel badges = new BadgePanel();
    private final CardLayout centreCards = new CardLayout();
    private final JPanel centre = new JPanel(centreCards);
    private final JLabel gamesLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 15, false, SwingConstants.RIGHT);
    private final JLabel emptyLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 18, true, SwingConstants.CENTER);
    private final JLabel badgesLabel = new ThemedLabel(" ", ThemedLabel.Role.STRONG, 15, true, SwingConstants.CENTER);
    private final JLabel warningLabel = new ThemedLabel(" ", ThemedLabel.Role.ERROR, 14, true, SwingConstants.CENTER);
    private final JButton menuButton = new ThemedButton("Back to Menu", false, 17);
    private final JButton reviewButton = new ThemedButton("Review Mistakes", true, 17);

    /** The players in the table, and the same players in all the games (for the badges). */
    private transient Leaderboard shown = Leaderboard.of(List.of());
    private transient Leaderboard all = shown;
    private transient Timer growing;

    public StatisticsView() {
        super(new BorderLayout(0, 10), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(16, 30, 12, 30));
        add(createTop(), BorderLayout.NORTH);

        centre.setOpaque(false);
        centre.add(createPlayers(), PLAYERS);
        ThemedPanel empty = new ThemedPanel(new BorderLayout(), Kind.CARD);
        empty.add(emptyLabel, BorderLayout.CENTER);
        centre.add(empty, EMPTY);
        add(centre, BorderLayout.CENTER);

        menuButton.setPreferredSize(new Dimension(200, 46));
        reviewButton.setPreferredSize(new Dimension(200, 46));
        reviewButton.setToolTipText("Try the questions that were answered wrong again");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        buttons.add(menuButton);
        buttons.add(reviewButton);
        add(buttons, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> showBadgesOfSelected());
        showStatistics(shown, all, 0);
    }

    private static String[] levelNames() {
        List<String> names = new ArrayList<>(List.of(ALL_LEVELS));
        for (Difficulty level : Difficulty.values()) {
            names.add(WinsChart.nameOf(level));
        }
        return names.toArray(new String[0]);
    }

    /** The title, with the level list at its left and the number of games at its right. */
    private JPanel createTop() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        left.setOpaque(false);
        levelBox.setToolTipText("Count all the games, or only the games of one level");
        left.add(levelBox);
        // Both sides are equally wide, so the title is in the middle of the screen.
        left.setPreferredSize(new Dimension(220, 46));
        gamesLabel.setPreferredSize(new Dimension(220, 46));
        gamesLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6)); // the last letter needs a little room

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(left, BorderLayout.WEST);
        top.add(new ThemedLabel("Player Statistics", ThemedLabel.Role.TITLE, 32, false, SwingConstants.CENTER),
                BorderLayout.CENTER);
        top.add(gamesLabel, BorderLayout.EAST);
        return top;
    }

    /** The podium and the chart on one card, the table and the badges on another. */
    private JPanel createPlayers() {
        ThemedPanel best = new ThemedPanel(new BorderLayout(24, 0), Kind.CARD);
        best.setBorder(BorderFactory.createEmptyBorder(18, 26, 18, 26));
        best.add(podium, BorderLayout.WEST);
        best.add(chart, BorderLayout.CENTER);

        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setToolTipText("Choose a player to see their badges");
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Object.class, centred);
        int[] widths = {26, 122, 60, 50, 74, 82, 92, 92};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JScrollPane scroll = new JScrollPane(table);
        ThemedTable.style(table, scroll);

        JPanel badgeSide = new JPanel(new BorderLayout(0, 4));
        badgeSide.setOpaque(false);
        badgeSide.add(badgesLabel, BorderLayout.NORTH);
        badgeSide.add(badges, BorderLayout.CENTER);

        ThemedPanel details = new ThemedPanel(new BorderLayout(18, 4), Kind.CARD);
        details.setBorder(BorderFactory.createEmptyBorder(18, 26, 14, 26));
        details.add(scroll, BorderLayout.CENTER);
        details.add(badgeSide, BorderLayout.EAST);
        details.add(warningLabel, BorderLayout.SOUTH);

        JPanel players = new JPanel(new java.awt.GridLayout(2, 1, 0, 10));
        players.setOpaque(false);
        players.add(best);
        players.add(details);
        return players;
    }

    /**
     * Shows the players.
     *
     * @param shown       the players of the games to show (all the levels, or one)
     * @param all         the players of all the games: a badge stays earned on every level
     * @param skippedRows how many saved rows could not be read (0 for none)
     */
    public void showStatistics(Leaderboard shown, Leaderboard all, int skippedRows) {
        this.shown = shown;
        this.all = all;
        tableModel.setRowCount(0);
        int rank = 1;
        for (PlayerStatistics player : shown.getPlayers()) {
            tableModel.addRow(row(rank++, player));
        }
        podium.setPlayers(shown.getPlayers());
        chart.setPlayers(shown.getPlayers());
        gamesLabel.setText(shown.getGames() == 1 ? "1 finished game" : shown.getGames() + " finished games");
        warningLabel.setText(skippedRows == 0 ? " " : "Warning: " + skippedRows + " saved "
                + (skippedRows == 1 ? "game" : "games") + " could not be read and not counted.");
        emptyLabel.setText(shown.getGames() == 0 ? "No finished games here yet. Finish a game to stand on the podium!"
                : "Only computer players finished these games.");
        centreCards.show(centre, shown.isEmpty() ? EMPTY : PLAYERS);
        if (!shown.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
        showBadgesOfSelected();
    }

    /** Shows why there are no statistics, e.g. the history file has a wrong header (DATA-02). */
    public void showProblem(String message) {
        Leaderboard nobody = Leaderboard.of(List.of());
        showStatistics(nobody, nobody, 0);
        // HTML, so that a long message continues on the next line.
        emptyLabel.setText("<html><div style='text-align:center'>" + message + "</div></html>");
    }

    /** The text of one row of the table. */
    static String[] row(int rank, PlayerStatistics player) {
        return new String[] {String.valueOf(rank), player.name(), String.valueOf(player.games()),
            String.valueOf(player.wins()), Math.round(player.winRate() * 100) + "%",
            String.format(Locale.ROOT, "%.1f", player.averagePlace()),
            player.fastestWin().map(StatisticsView::time).orElse(NONE), String.valueOf(player.longestStreak())};
    }

    /** @return e.g. 08:05 for eight minutes and five seconds, 1:02:03 from an hour on */
    static String time(Duration duration) {
        long seconds = duration.getSeconds();
        return seconds < 3600 ? String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
                : String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private void showBadgesOfSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shown.getPlayers().size()) {
            badgesLabel.setText(" ");
            badges.setPlayer(null);
            return;
        }
        String name = shown.getPlayers().get(row).name();
        badgesLabel.setText("Badges of " + name);
        badges.setPlayer(all.find(name).orElse(null));
    }

    /** The podium and the bars grow to their height; called when the screen opens. */
    public void playOpening() {
        if (growing != null) {
            growing.stop();
        }
        long start = System.nanoTime();
        grow(0);
        growing = new Timer(16, e -> {
            double time = (System.nanoTime() - start) / 1e6 / GROW_MS;
            grow(time >= 1 ? 1 : 1 - Math.pow(1 - time, 3)); // quick at first, then slower
            if (time >= 1) {
                growing.stop();
            }
        });
        growing.start();
    }

    private void grow(double share) {
        podium.setGrowth(share);
        chart.setGrowth(share);
    }

    /** @return the level to count, or null for every level */
    public Difficulty getLevel() {
        int index = levelBox.getSelectedIndex();
        return index <= 0 ? null : Difficulty.values()[index - 1];
    }

    /** @param level the level to count, or null for every level */
    public void setLevel(Difficulty level) {
        levelBox.setSelectedIndex(level == null ? 0 : level.ordinal() + 1);
    }

    /** @param listener called with the new level (null for every level) when it is chosen */
    public void addLevelListener(Consumer<Difficulty> listener) {
        levelBox.addActionListener(e -> listener.accept(getLevel()));
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }

    /** @param listener called when "Review Mistakes" is pressed (FR-Q-10, proposed) */
    public void addReviewListener(ActionListener listener) {
        reviewButton.addActionListener(listener);
    }

    // ------------------------------------------------------------------ for the tests

    JTable getTable() {
        return table;
    }

    BadgePanel getBadges() {
        return badges;
    }

    PodiumPanel getPodium() {
        return podium;
    }

    /** @return the number of rows in the table */
    public int getRowCount() {
        return tableModel.getRowCount();
    }

    /** @return the text of a cell of the table */
    public String getCell(int row, int column) {
        return String.valueOf(tableModel.getValueAt(row, column));
    }

    /** @return the message shown instead of the players when there are none */
    public String getEmptyText() {
        return emptyLabel.getText();
    }

    /** @return the warning about rows that could not be read, or a blank text */
    public String getWarning() {
        return warningLabel.getText();
    }

    /** Presses "Review Mistakes". */
    public void pressReview() {
        reviewButton.doClick(0);
    }

    /** Presses "Back to Menu". */
    public void pressMenu() {
        menuButton.doClick(0);
    }
}
