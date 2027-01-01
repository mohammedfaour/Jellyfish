package Model;

import java.util.List;

/**
 * The Advanced Match Report of one match (bonus, Exercise 7): the level, the game time and
 * what every player did. It is about this match only; Player Statistics (FR-H-08) count all
 * the saved games. A report never changes once it is made.
 *
 * @param difficulty the level of the match
 * @param seconds    the game time, as on the results screen
 * @param complete   true if the match was played to the end (every player has a place)
 * @param players    every player, in the order of their places (unplaced players last, in turn order)
 */
public record MatchReport(Difficulty difficulty, int seconds, boolean complete, List<PlayerMatchStats> players) {

    public MatchReport {
        if (difficulty == null || players == null) {
            throw new IllegalArgumentException("difficulty and players must not be null");
        }
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be 0 or more: " + seconds);
        }
        if (players.isEmpty()) {
            throw new IllegalArgumentException("a match has players");
        }
        players = List.copyOf(players);
    }

    /** @return e.g. "12:05" (the format of the results screen) */
    public String durationText() {
        return WinnerSummary.formatDuration(seconds);
    }

    /** @return the player in first place, or the first player if nobody has a place yet */
    public PlayerMatchStats winner() {
        return players.get(0);
    }

    /**
     * @param event a Surprise event
     * @return how many times it was drawn in the whole match
     */
    public int surpriseTotal(SurpriseEvent event) {
        int total = 0;
        for (PlayerMatchStats player : players) {
            total += player.surprises(event);
        }
        return total;
    }

    /** @return all the pieces captured in the match */
    public int captureTotal() {
        int total = 0;
        for (PlayerMatchStats player : players) {
            total += player.captures();
        }
        return total;
    }
}
