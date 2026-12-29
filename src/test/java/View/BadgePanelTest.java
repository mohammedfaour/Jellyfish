package View;

import Model.Badge;
import Model.Difficulty;
import Model.PlayerStatistics;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the badges on the statistics screen (bonus, FR-H-09 proposed). */
class BadgePanelTest {

    private static final PlayerStatistics HARD_WINNER = new PlayerStatistics("Dana",
            List.of(new PlayerStatistics.Result(Difficulty.HARD, 1, Duration.ofMinutes(40))));

    private final BadgePanel panel = new BadgePanel();

    private String textAt(double x, double y) {
        return panel.getToolTipText(new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0, (int) x, (int) y, 0, false));
    }

    @Test
    void onlyTheBadgesOfThePlayerAreInColour() {
        panel.setPlayer(HARD_WINNER);
        assertTrue(panel.isShownAsEarned(Badge.FIRST_WIN));
        assertTrue(panel.isShownAsEarned(Badge.HARD_HERO));
        assertFalse(panel.isShownAsEarned(Badge.VETERAN));

        panel.setPlayer(null);
        assertFalse(panel.isShownAsEarned(Badge.FIRST_WIN), "nobody is chosen");
    }

    @Test
    void theMouseSaysHowToEarnABadge() {
        panel.setSize(300, 180);
        panel.setPlayer(HARD_WINNER);
        Rectangle hard = panel.boundsOf(Badge.HARD_HERO);
        Rectangle veteran = panel.boundsOf(Badge.VETERAN);

        assertEquals("Hard hero (earned): Win a game on Hard", textAt(hard.getCenterX(), hard.getCenterY()));
        assertEquals("Veteran (not yet): Finish 10 games", textAt(veteran.getCenterX(), veteran.getCenterY()));
        assertNull(textAt(500, 500));
    }

    @Test
    void theBadgesDoNotCoverEachOther() {
        panel.setSize(300, 180);
        for (Badge one : Badge.values()) {
            assertTrue(new Rectangle(0, 0, 300, 180).contains(panel.boundsOf(one)));
            for (Badge other : Badge.values()) {
                assertTrue(one == other || !panel.boundsOf(one).intersects(panel.boundsOf(other)));
            }
        }
    }

    @Test
    void itIsDrawnAtEverySizeWithAndWithoutBadges() {
        for (PlayerStatistics player : new PlayerStatistics[] {null, HARD_WINNER}) {
            panel.setPlayer(player);
            assertTrue(PodiumPanelTest.draws(panel, 300, 180));
            assertTrue(PodiumPanelTest.draws(panel, 40, 30));
            assertTrue(PodiumPanelTest.draws(panel, 800, 500));
        }
    }
}
