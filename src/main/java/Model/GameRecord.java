package Model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * One finished game as it is kept in the game history (SRS FR-H-01, DATA-01): one row of
 * the course CSV file.
 * <p>
 * The times are kept to the second, as the CSV stores them. Names are listed in place
 * order; a game of two or three players has no third or fourth name, and those CSV
 * columns stay empty (FR-H-04).
 *
 * @param gameId     unique positive number of the game (FR-H-02)
 * @param difficulty level the game was played on
 * @param finishedAt local date and time the game ended (DATA-03)
 * @param placeNames names of the players in place order, first place first; 2 to 4 names
 * @param duration   play time from the first roll to the end of the game (DATA-03)
 */
public record GameRecord(int gameId, Difficulty difficulty, LocalDateTime finishedAt,
                         List<String> placeNames, Duration duration) {

    /** Most places a game can have (one per colour). */
    public static final int MAX_PLACES = 4;

    /**
     * @throws IllegalArgumentException if a value cannot belong to a finished game
     */
    public GameRecord {
        if (gameId < 1) {
            throw new IllegalArgumentException("gameId must be positive: " + gameId);
        }
        if (difficulty == null || finishedAt == null || placeNames == null || duration == null) {
            throw new IllegalArgumentException("difficulty, time, names and duration are required");
        }
        if (placeNames.size() < GameConfig.MIN_PLAYERS || placeNames.size() > MAX_PLACES) {
            throw new IllegalArgumentException("a game has 2 to 4 places, not " + placeNames.size());
        }
        for (String name : placeNames) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("every place needs a name");
            }
        }
        if (duration.isNegative()) {
            throw new IllegalArgumentException("duration must not be negative: " + duration);
        }
        finishedAt = finishedAt.truncatedTo(ChronoUnit.SECONDS);
        placeNames = List.copyOf(placeNames);
        duration = duration.truncatedTo(ChronoUnit.SECONDS);
    }

    /**
     * @param place 1 for first place, up to 4
     * @return the name of the player in that place, or empty if the game had fewer players
     * @throws IllegalArgumentException if place is not 1-4
     */
    public Optional<String> placeName(int place) {
        if (place < 1 || place > MAX_PLACES) {
            throw new IllegalArgumentException("place must be 1-4: " + place);
        }
        return place <= placeNames.size() ? Optional.of(placeNames.get(place - 1)) : Optional.empty();
    }
}
