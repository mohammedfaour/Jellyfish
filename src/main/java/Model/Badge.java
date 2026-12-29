package Model;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * A badge a player earns by what they did in the saved games (bonus, FR-H-09 proposed). Each
 * badge holds its own rule, so adding one does not change any other class.
 */
public enum Badge {

    /** One win at any level. */
    FIRST_WIN("First win", "Win a game", player -> player.wins() >= 1),

    /** Three wins one after the other. */
    HAT_TRICK("Hat-trick", "Win 3 games in a row", player -> player.longestStreak() >= 3),

    /** A win in a game shorter than {@link #LIGHTNING_MINUTES}. */
    LIGHTNING("Lightning", "Win a game in less than 10 minutes", player -> player.fastestWin()
            .filter(time -> time.compareTo(Duration.ofMinutes(Badge.LIGHTNING_MINUTES)) < 0).isPresent()),

    /** A win on the hard board. */
    HARD_HERO("Hard hero", "Win a game on Hard", player -> player.wins(Difficulty.HARD) >= 1),

    /** A win on every board. */
    ALL_ROUNDER("All-rounder", "Win on Easy, Medium and Hard", player -> {
        for (Difficulty level : Difficulty.values()) {
            if (player.wins(level) == 0) {
                return false;
            }
        }
        return true;
    }),

    /** Many games, won or lost. */
    VETERAN("Veteran", "Finish 10 games", player -> player.games() >= Badge.VETERAN_GAMES);

    /** A win must be shorter than this many minutes for {@link #LIGHTNING}. */
    public static final int LIGHTNING_MINUTES = 10;
    /** Games needed for {@link #VETERAN}. */
    public static final int VETERAN_GAMES = 10;

    private final String title;
    private final String howToEarn;
    private final Predicate<PlayerStatistics> rule;

    Badge(String title, String howToEarn, Predicate<PlayerStatistics> rule) {
        this.title = title;
        this.howToEarn = howToEarn;
        this.rule = rule;
    }

    /** @return the name the player sees, e.g. "Hat-trick" */
    public String title() {
        return title;
    }

    /** @return what the player has to do, e.g. "Win 3 games in a row" */
    public String howToEarn() {
        return howToEarn;
    }

    /** @return true if the player has this badge */
    public boolean isEarnedBy(PlayerStatistics player) {
        return rule.test(player);
    }

    /** @return every badge the player has */
    public static Set<Badge> earnedBy(PlayerStatistics player) {
        Set<Badge> earned = EnumSet.noneOf(Badge.class);
        for (Badge badge : values()) {
            if (badge.isEarnedBy(player)) {
                earned.add(badge);
            }
        }
        return earned;
    }
}
