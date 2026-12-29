package Model;

import Model.PlayerStatistics.Result;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the rule of every badge, on both sides of its limit (bonus, FR-H-09 proposed). */
class BadgeTest {

    private static final Duration LONG = Duration.ofMinutes(30);

    private static PlayerStatistics player(Result... results) {
        return new PlayerStatistics("Dana", List.of(results));
    }

    private static Result win(Difficulty level) {
        return new Result(level, 1, LONG);
    }

    private static Result lost() {
        return new Result(Difficulty.EASY, 2, LONG);
    }

    @Test
    void firstWinNeedsAWin() {
        assertFalse(Badge.FIRST_WIN.isEarnedBy(player(lost(), lost())));
        assertTrue(Badge.FIRST_WIN.isEarnedBy(player(lost(), win(Difficulty.EASY))));
    }

    @Test
    void hatTrickNeedsThreeWinsInARow() {
        Result win = win(Difficulty.EASY);
        assertFalse(Badge.HAT_TRICK.isEarnedBy(player(win, win, lost(), win)), "three wins, not in a row");
        assertTrue(Badge.HAT_TRICK.isEarnedBy(player(lost(), win, win, win, lost())));
    }

    @Test
    void lightningNeedsAWinShorterThanTenMinutes() {
        Result tenMinutes = new Result(Difficulty.EASY, 1, Duration.ofMinutes(10));
        Result justUnder = new Result(Difficulty.EASY, 1, Duration.ofSeconds(599));
        Result shortButLost = new Result(Difficulty.EASY, 2, Duration.ofMinutes(5));
        assertFalse(Badge.LIGHTNING.isEarnedBy(player(tenMinutes)));
        assertFalse(Badge.LIGHTNING.isEarnedBy(player(shortButLost)));
        assertTrue(Badge.LIGHTNING.isEarnedBy(player(justUnder)));
    }

    @Test
    void hardHeroNeedsAWinOnHard() {
        assertFalse(Badge.HARD_HERO.isEarnedBy(player(win(Difficulty.MEDIUM), new Result(Difficulty.HARD, 2, LONG))));
        assertTrue(Badge.HARD_HERO.isEarnedBy(player(win(Difficulty.HARD))));
    }

    @Test
    void allRounderNeedsAWinOnEveryLevel() {
        assertFalse(Badge.ALL_ROUNDER.isEarnedBy(player(win(Difficulty.EASY), win(Difficulty.HARD))));
        assertTrue(Badge.ALL_ROUNDER.isEarnedBy(
                player(win(Difficulty.EASY), win(Difficulty.HARD), win(Difficulty.MEDIUM))));
    }

    @Test
    void veteranNeedsTenGames() {
        List<Result> games = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            games.add(lost());
        }
        assertFalse(Badge.VETERAN.isEarnedBy(new PlayerStatistics("Dana", games)));
        games.add(lost());
        assertTrue(Badge.VETERAN.isEarnedBy(new PlayerStatistics("Dana", games)));
    }

    @Test
    void earnedByGivesEveryBadgeOfThePlayer() {
        assertEquals(Set.of(), Badge.earnedBy(player(lost())));
        assertEquals(EnumSet.of(Badge.FIRST_WIN, Badge.HARD_HERO), Badge.earnedBy(player(win(Difficulty.HARD))));
    }

    @Test
    void everyBadgeSaysWhatItIs() {
        for (Badge badge : Badge.values()) {
            assertFalse(badge.title().isBlank());
            assertFalse(badge.howToEarn().isBlank());
        }
    }
}
