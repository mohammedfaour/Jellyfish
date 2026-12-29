package View;

import Model.Difficulty;
import Model.GameRecord;
import Model.Leaderboard;
import Model.PlayerStatistics;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the bar chart of the wins (bonus, FR-H-08 proposed). */
class WinsChartTest {

    /** Dana wins 2 easy games and 1 hard one; Noy wins 1 medium game; Omar wins nothing. */
    private static final List<PlayerStatistics> PLAYERS = Leaderboard.of(List.of(
            game(Difficulty.EASY, "Dana", "Noy"),
            game(Difficulty.EASY, "Dana", "Omar", "Noy"),
            game(Difficulty.MEDIUM, "Noy", "Dana"),
            game(Difficulty.HARD, "Dana", "Noy"))).getPlayers();

    private static GameRecord game(Difficulty level, String... placeNames) {
        return new GameRecord(1, level, LocalDateTime.of(2026, 12, 29, 20, 0), List.of(placeNames),
                Duration.ofMinutes(20));
    }

    private static MouseEvent mouseAt(double x, double y) {
        return new MouseEvent(new WinsChart(), MouseEvent.MOUSE_MOVED, 0, 0, (int) x, (int) y, 0, false);
    }

    @Test
    void theBarsAreAsLongAsTheWins() {
        WinsChart chart = new WinsChart();
        chart.setSize(420, 210);
        chart.setPlayers(PLAYERS);

        List<WinsChart.Part> parts = chart.parts();

        assertEquals(3, parts.size(), "easy and hard for Dana, medium for Noy");
        WinsChart.Part easy = parts.get(0);
        WinsChart.Part hard = parts.get(1);
        WinsChart.Part medium = parts.get(2);
        assertEquals("Dana: 2 wins on Easy", easy.text());
        assertEquals("Dana: 1 win on Hard", hard.text());
        assertEquals("Noy: 1 win on Medium", medium.text());
        assertEquals(easy.bounds().x + easy.bounds().width, hard.bounds().x, "the parts of a bar touch");
        assertEquals(2.0 * hard.bounds().width, easy.bounds().width, 2.0);
        assertEquals(hard.bounds().width, medium.bounds().width, 2.0);
        assertTrue(hard.bounds().x + hard.bounds().width < 420, "there is room for the number");
    }

    @Test
    void aChartWithoutAnyWinHasNoBars() {
        WinsChart chart = new WinsChart();
        chart.setSize(420, 210);
        chart.setPlayers(Leaderboard.of(List.of(game(Difficulty.EASY, "Computer 1", "Dana"))).getPlayers());

        assertTrue(chart.parts().isEmpty());
        assertNull(chart.getToolTipText(mouseAt(200, 100)));
    }

    @Test
    void theMouseExplainsAPartOfABar() {
        WinsChart chart = new WinsChart();
        chart.setSize(420, 210);
        chart.setPlayers(PLAYERS);
        Rectangle bar = chart.parts().get(0).bounds();

        assertEquals("Dana: 2 wins on Easy", chart.getToolTipText(mouseAt(bar.getCenterX(), bar.getCenterY())));
        assertEquals("Dana: 2 wins on Easy", chart.getToolTipText(mouseAt(bar.getCenterX(), bar.y - 3)),
                "a little above the bar is close enough");
        assertNull(chart.getToolTipText(mouseAt(2, bar.getCenterY())), "the name is not a bar");
    }

    @Test
    void onlyTheBestPlayersGetABar() {
        List<GameRecord> games = new ArrayList<>();
        for (String winner : List.of("A", "B", "C", "D", "E", "F", "G")) {
            games.add(game(Difficulty.EASY, winner, "Loser"));
        }
        WinsChart chart = new WinsChart();
        chart.setSize(420, 210);
        chart.setPlayers(Leaderboard.of(games).getPlayers());

        assertEquals(WinsChart.MAX_BARS, chart.parts().size());
    }

    @Test
    void itIsDrawnAtEverySizeAndMomentOfTheOpening() {
        WinsChart chart = new WinsChart();
        chart.setPlayers(PLAYERS);
        for (double growth : new double[] {0, 0.1, 1}) {
            chart.setGrowth(growth);
            assertTrue(PodiumPanelTest.draws(chart, 420, 210));
            assertTrue(PodiumPanelTest.draws(chart, 60, 40));
            assertTrue(PodiumPanelTest.draws(chart, 900, 500));
        }
    }
}
