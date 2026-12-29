package View;

import Model.Difficulty;
import Model.GameRecord;
import Model.Leaderboard;
import Model.PlayerStatistics;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the winners' podium (bonus, FR-H-08 proposed). */
class PodiumPanelTest {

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

    /** @return true if the component drew something at this size */
    static boolean draws(JComponent component, int width, int height) {
        component.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        component.paint(g);
        g.dispose();
        for (int pixel : image.getRGB(0, 0, width, height, null, 0, width)) {
            if (pixel >>> 24 != 0) {
                return true;
            }
        }
        return false;
    }

    @Test
    void theBestThreeStandOnThePodium() {
        PodiumPanel podium = new PodiumPanel();
        podium.setPlayers(PLAYERS);
        assertEquals("1. Dana, 3 wins; 2. Noy, 1 win; 3. Omar, 0 wins", podium.describe());
    }

    @Test
    void theFourthPlayerIsNotOnThePodium() {
        PodiumPanel podium = new PodiumPanel();
        podium.setPlayers(Leaderboard.of(List.of(game(Difficulty.EASY, "A", "B", "C", "D"))).getPlayers());
        assertFalse(podium.describe().contains("D"));
    }

    @Test
    void itIsDrawnAtEverySizeAndWithAnyNumberOfPlayers() {
        PodiumPanel podium = new PodiumPanel();
        for (int players = 0; players <= PLAYERS.size(); players++) {
            podium.setPlayers(PLAYERS.subList(0, players));
            assertTrue(draws(podium, 360, 210));
            assertTrue(draws(podium, 60, 40));
            assertTrue(draws(podium, 900, 500));
        }
    }

    @Test
    void theStepsGrowFromTheFloor() {
        PodiumPanel podium = new PodiumPanel();
        podium.setGrowth(0);
        assertFalse(draws(podium, 360, 210), "flat, and nobody on it");
        podium.setGrowth(5);
        assertTrue(draws(podium, 360, 210), "never higher than the full height");
    }

    @Test
    void aNameThatIsTooWideIsCut() {
        FontMetrics metrics = new PodiumPanel().getFontMetrics(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        assertEquals("Dana", PodiumPanel.fit("Dana", metrics, 200));
        String cut = PodiumPanel.fit("WWWWWWWWWWWWWWW", metrics, 80);
        assertTrue(cut.startsWith("W") && cut.endsWith("..."));
        assertTrue(metrics.stringWidth(cut) <= 80);
    }
}
