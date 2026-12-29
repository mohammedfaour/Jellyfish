package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * All the players of the saved games, the best one first (bonus, FR-H-08 proposed). It is
 * computed from the {@link GameHistory} every time; nothing new is saved.
 * <p>
 * <b>Order:</b> more wins, then a higher win rate, then a better average place, then the name.
 * <p>
 * <b>Who is one player:</b> the same name in capital or small letters, as in the setup rules
 * ({@link GameConfig#validate}). The history file has no column for computer players, so the
 * names the setup screen gives them ("Computer 1" to "Computer 4") are left out of the list.
 * Their games still count for the people who played in them.
 */
public final class Leaderboard {

    /** The names the setup screen gives to computer players. */
    private static final Pattern COMPUTER_NAME = Pattern.compile("computer [1-4]", Pattern.CASE_INSENSITIVE);

    private static final Comparator<PlayerStatistics> BEST_FIRST =
            Comparator.comparingInt((PlayerStatistics player) -> player.wins()).reversed()
                    .thenComparing(Comparator.comparingDouble(PlayerStatistics::winRate).reversed())
                    .thenComparingDouble(PlayerStatistics::averagePlace)
                    .thenComparing(PlayerStatistics::name, String.CASE_INSENSITIVE_ORDER);

    private final List<PlayerStatistics> players;
    private final int games;

    private Leaderboard(List<PlayerStatistics> players, int games) {
        this.players = List.copyOf(players);
        this.games = games;
    }

    /**
     * @param records the saved games, oldest first
     * @return the players of every game
     */
    public static Leaderboard of(List<GameRecord> records) {
        return of(records, null);
    }

    /**
     * @param records the saved games, oldest first
     * @param level   count only games of this level, or null for every level
     * @return the players of those games
     */
    public static Leaderboard of(List<GameRecord> records, Difficulty level) {
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, List<PlayerStatistics.Result>> results = new LinkedHashMap<>();
        int games = 0;
        for (GameRecord record : records) {
            if (level != null && record.difficulty() != level) {
                continue;
            }
            games++;
            for (int i = 0; i < record.placeNames().size(); i++) {
                String name = record.placeNames().get(i).trim();
                String key = name.toLowerCase(Locale.ROOT);
                if (isComputerName(name) || isListedBefore(record, i, key)) {
                    continue;
                }
                names.put(key, name);
                results.computeIfAbsent(key, k -> new ArrayList<>()).add(
                        new PlayerStatistics.Result(record.difficulty(), i + 1, record.duration()));
            }
        }
        List<PlayerStatistics> players = new ArrayList<>();
        results.forEach((key, list) -> players.add(new PlayerStatistics(names.get(key), list)));
        players.sort(BEST_FIRST);
        return new Leaderboard(players, games);
    }

    /** @return true for a name the setup screen gives to a computer player, e.g. "Computer 2" */
    public static boolean isComputerName(String name) {
        return name != null && COMPUTER_NAME.matcher(name.trim()).matches();
    }

    /** A row written by hand may name a player twice: only the better place counts. */
    private static boolean isListedBefore(GameRecord record, int index, String key) {
        for (int i = 0; i < index; i++) {
            if (record.placeNames().get(i).trim().toLowerCase(Locale.ROOT).equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** @return the players, best first (read-only) */
    public List<PlayerStatistics> getPlayers() {
        return players;
    }

    /** @return the player with this name, in capital or small letters, or empty if there is none */
    public Optional<PlayerStatistics> find(String name) {
        return players.stream().filter(player -> player.name().equalsIgnoreCase(name)).findFirst();
    }

    /** @return how many games were counted */
    public int getGames() {
        return games;
    }

    /** @return true if there is no player to show */
    public boolean isEmpty() {
        return players.isEmpty();
    }
}
