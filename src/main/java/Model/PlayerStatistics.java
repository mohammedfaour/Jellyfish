package Model;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * What one player did in all the saved games (bonus, FR-H-08 proposed): games, wins, average
 * place, fastest win and longest winning streak.
 * <p>
 * Only the results of the games are kept; every number is computed from them, so the numbers
 * can never disagree with each other.
 *
 * @param name    the player's name, as it was written in their last game
 * @param results the player's games, oldest first; at least one (read-only)
 */
public record PlayerStatistics(String name, List<Result> results) {

    /**
     * How one game ended for the player.
     *
     * @param difficulty level of the game
     * @param place      1 for the winner
     * @param duration   how long the whole game took
     */
    public record Result(Difficulty difficulty, int place, Duration duration) {

        public Result {
            if (difficulty == null || duration == null) {
                throw new IllegalArgumentException("difficulty and duration are required");
            }
            if (place < 1 || place > GameRecord.MAX_PLACES) {
                throw new IllegalArgumentException("place must be 1-4: " + place);
            }
        }

        /** @return true if the player came first */
        public boolean isWin() {
            return place == 1;
        }
    }

    /**
     * @throws IllegalArgumentException if the name is blank or there is no game
     */
    public PlayerStatistics {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a player needs a name");
        }
        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException("a player in the statistics played at least one game");
        }
        results = List.copyOf(results);
    }

    /** @return how many finished games the player took part in */
    public int games() {
        return results.size();
    }

    /** @return how many games the player won */
    public int wins() {
        return (int) results.stream().filter(Result::isWin).count();
    }

    /** @return how many games of this level the player won */
    public int wins(Difficulty level) {
        return (int) results.stream().filter(r -> r.isWin() && r.difficulty() == level).count();
    }

    /** @return the share of games won, from 0 (none) to 1 (all) */
    public double winRate() {
        return (double) wins() / games();
    }

    /** @return the average place: 1.0 for a player who always wins; lower is better */
    public double averagePlace() {
        return results.stream().mapToInt(Result::place).average().orElseThrow();
    }

    /** @return the time of the shortest game the player won, or empty without a win */
    public Optional<Duration> fastestWin() {
        return results.stream().filter(Result::isWin).map(Result::duration).min(Duration::compareTo);
    }

    /** @return the most games the player won in a row */
    public int longestStreak() {
        int longest = 0;
        int current = 0;
        for (Result result : results) {
            current = result.isWin() ? current + 1 : 0;
            longest = Math.max(longest, current);
        }
        return longest;
    }
}
