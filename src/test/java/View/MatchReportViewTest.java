package View;

import Model.Difficulty;
import Model.MatchReport;
import Model.PlayerColor;
import Model.PlayerMatchStats;
import Model.PlayerType;
import Model.SurpriseEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Advanced Match Report screen and its button on the results screen (bonus, Exercise 7). */
class MatchReportViewTest {

    private static PlayerMatchStats player(String name, PlayerColor color, PlayerType type, int place,
                                           int right, int wrong, Map<SurpriseEvent, Integer> surprises) {
        return new PlayerMatchStats(name, color, type, place, place == 1 ? 4 : 1, 3, place, right, wrong,
                20 + place, 4, place - 1, surprises);
    }

    static MatchReport fourPlayers() {
        return new MatchReport(Difficulty.HARD, 1325, true, List.of(
                player("Dana", PlayerColor.RED, PlayerType.HUMAN, 1, 2, 1,
                        Map.of(SurpriseEvent.BACK_THREE, 2, SurpriseEvent.SPECIAL_ROLL, 1)),
                player("Omar", PlayerColor.GREEN, PlayerType.COMPUTER_SMART, 2, 0, 0,
                        Map.of(SurpriseEvent.LOSE_NEXT_TURN, 1)),
                player("Lior", PlayerColor.YELLOW, PlayerType.COMPUTER_EASY, 3, 1, 1, Map.of()),
                player("Noa", PlayerColor.BLUE, PlayerType.HUMAN, 4, 0, 3, Map.of(SurpriseEvent.BACK_THREE, 1))));
    }

    @Test
    @DisplayName("MV-01 The report shows a summary, one line per player in place order, and the Surprise events")
    void theReportShowsEverything() throws Exception {
        MatchReportView[] view = new MatchReportView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new MatchReportView();
            view[0].showReport(fourPlayers());
        });
        assertEquals("Hard  \u00b7  Game time 22:05  \u00b7  4 players  \u00b7  Winner: Dana", view[0].getSummaryText());
        JTable table = view[0].getPlayerTable();
        assertEquals(4, table.getRowCount());
        assertEquals(MatchReportView.COLUMNS.length, table.getColumnCount());
        assertEquals("1st", table.getValueAt(0, 0));
        assertEquals("Dana (Red)", table.getValueAt(0, 1));
        assertEquals("Human", table.getValueAt(0, 2));
        assertEquals("Computer (smart)", table.getValueAt(1, 2));
        assertEquals("67%", table.getValueAt(0, 7));
        assertEquals("N/A", table.getValueAt(1, 7), "Omar answered no question");
        assertEquals("0%", table.getValueAt(3, 7));
        assertEquals(3, table.getValueAt(0, 11), "Dana drew three Surprise events");
        assertFalse(table.isCellEditable(0, 3));

        JTable surprises = view[0].getSurpriseTable();
        assertEquals(SurpriseEvent.values().length, surprises.getRowCount());
        assertEquals(1 + 4 + 1, surprises.getColumnCount(), "event, the four players, the total");
        int backThree = SurpriseEvent.BACK_THREE.ordinal();
        assertEquals(SurpriseEvent.BACK_THREE.getTitle(), surprises.getValueAt(backThree, 0));
        assertEquals(2, surprises.getValueAt(backThree, 1));
        assertEquals(3, surprises.getValueAt(backThree, 5), "total");
        assertEquals("Noa", surprises.getColumnName(4));
    }

    @Test
    @DisplayName("MV-02 Every column title says how its number is counted")
    void everyColumnIsExplained() {
        for (String[] column : MatchReportView.COLUMNS) {
            assertFalse(column[1].isBlank(), column[0]);
        }
        assertTrue(MatchReportView.COLUMNS[7][1].contains("N/A"));
    }

    @Test
    @DisplayName("MV-03 On the 1000 x 700 start window everything fits: all lines of both tables and the Back button")
    void everythingFitsTheStartWindow() throws Exception {
        MatchReportView[] view = new MatchReportView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new MatchReportView();
            view[0].showReport(fourPlayers());
            view[0].setSize(1000, 700);
            layOut(view[0]);
            BufferedImage img = new BufferedImage(1000, 700, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            view[0].paint(g);
            g.dispose();
        });
        for (JTable table : List.of(view[0].getPlayerTable(), view[0].getSurpriseTable())) {
            JScrollPane scroll = (JScrollPane) table.getParent().getParent();
            int needed = table.getRowCount() * table.getRowHeight();
            assertTrue(scroll.getViewport().getHeight() >= needed,
                    "all lines visible: " + scroll.getViewport().getHeight() + " < " + needed);
        }
        MatchChart chart = view[0].getChart();
        int row = MatchChart.rowHeight(chart.getHeight(), 4);
        assertTrue(MatchChart.GROUPS.size() * (MatchChart.GROUP_SPACE + 4 * row) <= chart.getHeight(),
                "all three groups of four bars fit: chart " + chart.getHeight() + " px, line " + row);
        assertEquals("Surprise events", view[0].getSurpriseTitle());
        JButton back = find(view[0], "Back to Results");
        Rectangle inView = SwingUtilities.convertRectangle(back.getParent(), back.getBounds(), view[0]);
        assertTrue(inView.y + inView.height <= 700 && inView.height > 30, "Back is on the screen: " + inView);
    }

    @Test
    @DisplayName("MV-04 Back to Results runs the controller's action")
    void backIsPressed() throws Exception {
        AtomicInteger pressed = new AtomicInteger();
        SwingUtilities.invokeAndWait(() -> {
            MatchReportView view = new MatchReportView();
            view.addBackListener(e -> pressed.incrementAndGet());
            find(view, "Back to Results").doClick();
        });
        assertEquals(1, pressed.get());
    }

    @Test
    @DisplayName("MV-05 The results screen shows Match Report only when there is a report, in its card")
    void theResultsButtonAppearsOnlyWithAReport() throws Exception {
        AtomicInteger pressed = new AtomicInteger();
        SwingUtilities.invokeAndWait(() -> {
            ResultsView results = new ResultsView();
            assertFalse(results.isMatchReportVisible(), "hidden at first");
            results.addMatchReportListener(e -> pressed.incrementAndGet());
            results.setMatchReportVisible(true);
            assertTrue(results.isMatchReportVisible());
            JButton button = find(results, "Match Report");
            assertNotNull(button.getToolTipText());
            button.doClick();
            results.setMatchReportVisible(false);
            assertFalse(results.isMatchReportVisible());
        });
        assertEquals(1, pressed.get());
    }

    @Test
    @DisplayName("MV-06 The comparison bars: the largest number fills the bar; no answers is 'N/A' with no bar")
    void theBarsCompareThePlayers() {
        List<PlayerMatchStats> players = fourPlayers().players();
        MatchChart.Group captures = MatchChart.GROUPS.get(0);
        MatchChart.Group accuracy = MatchChart.GROUPS.get(1);
        assertEquals("3", MatchChart.label(captures, players.get(0)));
        assertEquals(200, MatchChart.length(captures, players.get(0), players, 200), "every player captured 3");
        assertEquals("67%", MatchChart.label(accuracy, players.get(0)));
        assertEquals(134, MatchChart.length(accuracy, players.get(0), players, 200), "out of 100%");
        assertEquals("N/A", MatchChart.label(accuracy, players.get(1)));
        assertEquals(0, MatchChart.length(accuracy, players.get(1), players, 200));
        assertEquals(0, MatchChart.length(accuracy, players.get(3), players, 200), "0% has no bar");

        MatchChart chart = new MatchChart();
        chart.setPlayers(players);
        chart.setSize(420, chart.getPreferredSize().height);
        BufferedImage img = new BufferedImage(420, chart.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        chart.paint(g);
        g.dispose();
        assertTrue(chart.getPreferredSize().height >= 3 * 4 * 12, "room for three groups of four bars");
    }

    @Test
    @DisplayName("MV-07 The bars get thinner in a small chart and thicker in a big one, within limits")
    void theBarsFitTheRoom() {
        assertEquals(10, MatchChart.rowHeight(215, 4), "(215 - 3 x 30) / 12");
        assertEquals(15, MatchChart.rowHeight(1000, 2), "never thicker than 15");
        assertEquals(9, MatchChart.rowHeight(50, 4), "never thinner than 9");
        assertEquals(15, MatchChart.rowHeight(400, 0), "no players: no division by zero");
    }

    @Test
    @DisplayName("MV-08 On Easy the Surprise table says the board has no Surprise squares")
    void easyHasNoSurpriseSquares() throws Exception {
        MatchReport easy = new MatchReport(Difficulty.EASY, 60, true, fourPlayers().players().subList(0, 2));
        MatchReportView[] view = new MatchReportView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new MatchReportView();
            view[0].showReport(easy);
        });
        assertEquals("Surprise events (the Easy board has none)", view[0].getSurpriseTitle());
        assertEquals(1 + 2 + 1, view[0].getSurpriseTable().getColumnCount());
    }

    @Test
    @DisplayName("MV-09 Four players, Time Travel and Match Report in one row: the results still fit 1000 x 700")
    void theResultsFitWithBothBonusButtons() throws Exception {
        Model.WinnerSummary summary = new Model.WinnerSummary(List.of(
                new Model.WinnerSummary.Place(1, "Dana", PlayerColor.RED, 4, Model.WinnerSummary.Medal.GOLD),
                new Model.WinnerSummary.Place(2, "Omar", PlayerColor.GREEN, 4, Model.WinnerSummary.Medal.SILVER),
                new Model.WinnerSummary.Place(3, "Lior", PlayerColor.YELLOW, 4, Model.WinnerSummary.Medal.BRONZE),
                new Model.WinnerSummary.Place(4, "Noa", PlayerColor.BLUE, 2, Model.WinnerSummary.Medal.NONE)),
                Difficulty.HARD, 1325, java.util.OptionalInt.of(7));
        ResultsView[] results = new ResultsView[1];
        SwingUtilities.invokeAndWait(() -> {
            results[0] = new ResultsView();
            results[0].showResults(summary);
            results[0].setTimeTravelVisible(true);
            results[0].setMatchReportVisible(true);
            results[0].setSize(1000, 700);
            layOut(results[0]);
        });
        JButton report = find(results[0], "Match Report");
        JButton travel = find(results[0], "Time Travel: watch it again");
        JButton newGame = find(results[0], "New Game");
        Rectangle r = SwingUtilities.convertRectangle(report.getParent(), report.getBounds(), results[0]);
        Rectangle t = SwingUtilities.convertRectangle(travel.getParent(), travel.getBounds(), results[0]);
        Rectangle n = SwingUtilities.convertRectangle(newGame.getParent(), newGame.getBounds(), results[0]);
        assertEquals(t.y, r.y, "one row");
        assertTrue(r.height >= 30 && r.x > t.x + t.width, "side by side: " + t + " " + r);
        assertTrue(r.y + r.height < n.y, "above the bottom buttons: " + r + " " + n);
    }

    private static void layOut(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container c) {
                layOut(c);
            }
        }
    }

    static JButton find(Container root, String text) {
        List<Container> todo = new ArrayList<>(List.of(root));
        while (!todo.isEmpty()) {
            Container c = todo.remove(0);
            for (Component child : c.getComponents()) {
                if (child instanceof JButton b && text.equals(b.getText())) {
                    return b;
                }
                if (child instanceof Container next) {
                    todo.add(next);
                }
            }
        }
        throw new AssertionError("no button " + text);
    }
}
