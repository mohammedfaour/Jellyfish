package Model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * How many tokens a player gets for a finished game (bonus, FR-T-01 proposed): 10 for
 * finishing and 20 more for every player who came behind. A Medium game counts double and a
 * Hard game three times.
 * <p>
 * The number depends on how many players there were, so winning against three players is
 * worth more than winning against one. The computer counts as a player behind, but gets no
 * tokens itself.
 */
public final class TokenRules {

    /** For taking part in a game that was played to the end. */
    static final int FOR_FINISHING = 10;
    /** For every player who came behind. */
    static final int FOR_EACH_PLAYER_BEHIND = 20;

    private TokenRules() {
    }

    /**
     * @param difficulty the level of the game
     * @param place      1 for the winner
     * @param players    how many players took part
     * @return the tokens for this place
     * @throws IllegalArgumentException if the game has no such place
     */
    public static int earned(Difficulty difficulty, int place, int players) {
        if (place < 1 || place > players) {
            throw new IllegalArgumentException("place " + place + " is not a place among " + players + " players");
        }
        return (FOR_FINISHING + FOR_EACH_PLAYER_BEHIND * (players - place)) * factor(difficulty);
    }

    /**
     * @param difficulty the level of the game
     * @param placeNames the names in place order, first place first
     * @return the tokens for every place; 0 for the names the setup screen gives to computer
     *         players, and for a name that is there twice (only the better place counts)
     */
    public static List<Integer> forGame(Difficulty difficulty, List<String> placeNames) {
        List<Integer> tokens = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < placeNames.size(); i++) {
            String name = placeNames.get(i);
            boolean counts = !Leaderboard.isComputerName(name) && seen.add(name.trim().toLowerCase(Locale.ROOT));
            tokens.add(counts ? earned(difficulty, i + 1, placeNames.size()) : 0);
        }
        return tokens;
    }

    /** @return how many times the tokens of an Easy game are given on this level */
    public static int factor(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 1;
            case MEDIUM -> 2;
            case HARD -> 3;
        };
    }
}
