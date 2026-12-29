package Model;

import Model.PlayerStatistics.Result;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the numbers of one player in the statistics (bonus, FR-H-08 proposed). */
class PlayerStatisticsTest {

    private static Result result(Difficulty level, int place, int minutes) {
        return new Result(level, place, Duration.ofMinutes(minutes));
    }

    private static PlayerStatistics player(Result... results) {
        return new PlayerStatistics("Dana", List.of(results));
    }

    /** One easy game for every place given. */
    private static PlayerStatistics places(int... places) {
        List<Result> results = new ArrayList<>();
        for (int place : places) {
            results.add(result(Difficulty.EASY, place, 20));
        }
        return new PlayerStatistics("Dana", results);
    }

    @Test
    void gamesWinsAndWinRateAreCounted() {
        PlayerStatistics dana = places(1, 3, 1, 4);

        assertEquals(4, dana.games());
        assertEquals(2, dana.wins());
        assertEquals(0.5, dana.winRate(), 1e-9);
    }

    @Test
    void winsAreCountedForEachLevel() {
        PlayerStatistics dana = player(result(Difficulty.EASY, 1, 20), result(Difficulty.HARD, 1, 40),
                result(Difficulty.HARD, 1, 45), result(Difficulty.MEDIUM, 2, 30));

        assertEquals(1, dana.wins(Difficulty.EASY));
        assertEquals(0, dana.wins(Difficulty.MEDIUM), "second place is not a win");
        assertEquals(2, dana.wins(Difficulty.HARD));
    }

    @Test
    void averagePlaceIsNotRounded() {
        assertEquals(7 / 3.0, places(1, 2, 4).averagePlace(), 1e-9);
        assertEquals(1.0, places(1, 1).averagePlace(), 1e-9);
    }

    @Test
    void fastestWinIgnoresShorterGamesThatWereLost() {
        PlayerStatistics dana = player(result(Difficulty.EASY, 1, 25), result(Difficulty.EASY, 2, 5),
                result(Difficulty.EASY, 1, 12));

        assertEquals(Optional.of(Duration.ofMinutes(12)), dana.fastestWin());
    }

    @Test
    void aPlayerWithoutAWinHasNoFastestWinAndNoStreak() {
        PlayerStatistics dana = places(2, 3);

        assertEquals(0, dana.wins());
        assertEquals(0.0, dana.winRate(), 1e-9);
        assertTrue(dana.fastestWin().isEmpty());
        assertEquals(0, dana.longestStreak());
    }

    @Test
    void theLongestStreakCountsAndALostGameEndsIt() {
        assertEquals(3, places(1, 2, 1, 1, 1, 4, 1, 1).longestStreak());
        assertEquals(1, places(1, 2, 1, 2).longestStreak());
        assertEquals(2, places(3, 1, 1).longestStreak(), "a streak may go on to the last game");
    }

    @Test
    void laterChangesToTheListDoNotChangeTheStatistics() {
        List<Result> results = new ArrayList<>(List.of(result(Difficulty.EASY, 1, 20)));
        PlayerStatistics dana = new PlayerStatistics("Dana", results);
        results.add(result(Difficulty.EASY, 4, 20));

        assertEquals(1, dana.games());
        assertThrows(UnsupportedOperationException.class, () -> dana.results().clear());
    }

    @Test
    void onlyFirstPlaceIsAWin() {
        assertTrue(result(Difficulty.EASY, 1, 1).isWin());
        assertFalse(result(Difficulty.EASY, 2, 1).isWin());
    }

    @Test
    void impossibleValuesAreRejected() {
        Result win = result(Difficulty.EASY, 1, 20);
        assertThrows(IllegalArgumentException.class, () -> new PlayerStatistics(null, List.of(win)));
        assertThrows(IllegalArgumentException.class, () -> new PlayerStatistics(" ", List.of(win)));
        assertThrows(IllegalArgumentException.class, () -> new PlayerStatistics("Dana", null));
        assertThrows(IllegalArgumentException.class, () -> new PlayerStatistics("Dana", List.of()));
        assertThrows(IllegalArgumentException.class, () -> result(Difficulty.EASY, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> result(Difficulty.EASY, 5, 20));
        assertThrows(IllegalArgumentException.class, () -> result(null, 1, 20));
        assertThrows(IllegalArgumentException.class, () -> new Result(Difficulty.EASY, 1, null));
    }
}
