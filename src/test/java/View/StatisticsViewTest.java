package View;

import Model.Badge;
import Model.Difficulty;
import Model.GameRecord;
import Model.Leaderboard;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for what the Player Statistics screen shows (bonus, FR-H-08 and FR-H-09 proposed). */
class StatisticsViewTest {

    /** Dana wins 2 easy games and 1 hard one; Noy wins 1 medium game; Omar wins nothing. */
    private static final List<GameRecord> GAMES = List.of(
            game(Difficulty.EASY, 545, "Dana", "Noy"),
            game(Difficulty.EASY, 1200, "Dana", "Omar", "Noy"),
            game(Difficulty.MEDIUM, 1800, "Noy", "Dana"),
            game(Difficulty.HARD, 3723, "Dana", "Noy"));

    private final StatisticsView view = new StatisticsView();

    static GameRecord game(Difficulty level, int seconds, String... placeNames) {
        return new GameRecord(1, level, LocalDateTime.of(2026, 12, 29, 20, 0), List.of(placeNames),
                Duration.ofSeconds(seconds));
    }

    private void showAll() {
        Leaderboard all = Leaderboard.of(GAMES);
        view.showStatistics(all, all, 0);
    }

    @Test
    void theTableHasOneRowForEachPlayerBestFirst() {
        showAll();

        assertEquals(3, view.getRowCount());
        assertEquals("Dana", view.getCell(0, 1));
        assertEquals("Noy", view.getCell(1, 1));
        assertEquals("Omar", view.getCell(2, 1));
    }

    @Test
    void aRowShowsTheNumbersOfThePlayer() {
        assertArrayEquals(new String[] {"1", "Dana", "4", "3", "75%", "1.3", "09:05", "2"},
                StatisticsView.row(1, Leaderboard.of(GAMES).find("Dana").orElseThrow()));
    }

    @Test
    void aPlayerWithoutAWinHasNoFastestWin() {
        assertArrayEquals(new String[] {"3", "Omar", "1", "0", "0%", "2.0", StatisticsView.NONE, "0"},
                StatisticsView.row(3, Leaderboard.of(GAMES).find("Omar").orElseThrow()));
    }

    @Test
    void anHourIsShownOnlyWhenThereIsOne() {
        assertEquals("59:59", StatisticsView.time(Duration.ofSeconds(3599)));
        assertEquals("1:00:00", StatisticsView.time(Duration.ofSeconds(3600)));
        assertEquals("1:02:03", StatisticsView.time(Duration.ofSeconds(3723)));
    }

    @Test
    void theBadgesAreThoseOfTheChosenPlayer() {
        showAll();
        assertTrue(view.getBadges().isShownAsEarned(Badge.HARD_HERO), "Dana is chosen at first");

        view.getTable().setRowSelectionInterval(1, 1);

        assertTrue(view.getBadges().isShownAsEarned(Badge.FIRST_WIN));
        assertFalse(view.getBadges().isShownAsEarned(Badge.HARD_HERO), "Noy did not win on Hard");
    }

    @Test
    void aBadgeStaysEarnedWhenOnlyOneLevelIsShown() {
        view.showStatistics(Leaderboard.of(GAMES, Difficulty.EASY), Leaderboard.of(GAMES), 0);

        assertEquals("2", view.getCell(0, 3), "only the easy wins are counted");
        assertTrue(view.getBadges().isShownAsEarned(Badge.HARD_HERO), "Dana won on Hard");
    }

    @Test
    void withoutGamesTheScreenSaysSo() {
        assertEquals(0, view.getRowCount());
        assertTrue(view.getEmptyText().startsWith("No finished games here yet"));
        for (Badge badge : Badge.values()) {
            assertFalse(view.getBadges().isShownAsEarned(badge));
        }
    }

    @Test
    void skippedRowsAreCountedInTheWarning() {
        Leaderboard all = Leaderboard.of(GAMES);
        view.showStatistics(all, all, 1);
        assertEquals("Warning: 1 saved game could not be read and not counted.", view.getWarning());
        view.showStatistics(all, all, 2);
        assertEquals("Warning: 2 saved games could not be read and not counted.", view.getWarning());
        view.showStatistics(all, all, 0);
        assertTrue(view.getWarning().isBlank());
    }

    @Test
    void theLevelListGivesTheLevelAndNullForAll() {
        assertNull(view.getLevel());
        view.setLevel(Difficulty.HARD);
        assertEquals(Difficulty.HARD, view.getLevel());
        view.setLevel(null);
        assertNull(view.getLevel());
    }
}
