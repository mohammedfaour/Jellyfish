package Model;

import java.util.EnumMap;
import java.util.Map;
import java.util.OptionalInt;

/**
 * What one player did in one match (bonus, Exercise 7: the Advanced Match Report). It is a
 * finished, read-only record: {@link MatchRecorder} counts the events and makes it at the end.
 * <p>
 * How every number is counted:
 * <ul>
 *   <li><b>captures</b>: opponent pieces this player's pieces sent back to their castle, by an
 *       ordinary move, a question's move or a Surprise move. A piece sent home by Surprise
 *       event 3 ("Back to the castle") is not a capture.</li>
 *   <li><b>timesCaptured</b>: this player's pieces that opponents captured, in the same way.</li>
 *   <li><b>rightAnswers / wrongAnswers</b>: questions this player answered (FR-Q-05).</li>
 *   <li><b>turnsPlayed</b>: turns in which the player rolled at least once. Extra rolls after a
 *       6 and the special roll of Surprise event 6 are part of the same turn.</li>
 *   <li><b>sixesRolled</b>: rolls of the regular die that showed 6, the special roll included.</li>
 *   <li><b>skippedTurns</b>: turn opportunities lost to Surprise event 5 (see
 *       {@link TurnManager#getSkippedTurns(int)}).</li>
 *   <li><b>surprises</b>: the Surprise events drawn for this player's pieces, by type.</li>
 * </ul>
 *
 * @param name          the player's name
 * @param color         the player's colour
 * @param type          human, or which computer
 * @param place         1 for the winner; 0 if the match ended before the player was placed
 * @param piecesHome    pieces on the finish square at the end, 0 to 4
 * @param captures      opponent pieces captured
 * @param timesCaptured own pieces captured by opponents
 * @param rightAnswers  questions answered right
 * @param wrongAnswers  questions answered wrong
 * @param turnsPlayed   turns played
 * @param sixesRolled   sixes rolled
 * @param skippedTurns  turn opportunities lost
 * @param surprises     how many times each Surprise event was drawn (read-only, every event)
 */
public record PlayerMatchStats(String name, PlayerColor color, PlayerType type, int place, int piecesHome,
                               int captures, int timesCaptured, int rightAnswers, int wrongAnswers,
                               int turnsPlayed, int sixesRolled, int skippedTurns,
                               Map<SurpriseEvent, Integer> surprises) {

    public PlayerMatchStats {
        if (name == null || color == null || type == null || surprises == null) {
            throw new IllegalArgumentException("name, colour, type and surprises must not be null");
        }
        if (place < 0 || piecesHome < 0 || piecesHome > Player.PIECES_PER_PLAYER || captures < 0
                || timesCaptured < 0 || rightAnswers < 0 || wrongAnswers < 0 || turnsPlayed < 0
                || sixesRolled < 0 || skippedTurns < 0) {
            throw new IllegalArgumentException("a count must not be negative: " + name);
        }
        EnumMap<SurpriseEvent, Integer> all = new EnumMap<>(SurpriseEvent.class);
        for (SurpriseEvent event : SurpriseEvent.values()) {
            int count = surprises.getOrDefault(event, 0);
            if (count < 0) {
                throw new IllegalArgumentException("a count must not be negative: " + event);
            }
            all.put(event, count);
        }
        surprises = java.util.Collections.unmodifiableMap(all);
    }

    /** @return right and wrong answers together */
    public int questionsAnswered() {
        return rightAnswers + wrongAnswers;
    }

    /** @return the share of right answers in whole percent (rounded), or empty if none was answered */
    public OptionalInt accuracyPercent() {
        if (questionsAnswered() == 0) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) Math.round(100.0 * rightAnswers / questionsAnswered()));
    }

    /** @return e.g. "67%", or "N/A" if the player answered no question */
    public String accuracyText() {
        OptionalInt percent = accuracyPercent();
        return percent.isPresent() ? percent.getAsInt() + "%" : "N/A";
    }

    /**
     * @param event a Surprise event
     * @return how many times it was drawn for this player
     */
    public int surprises(SurpriseEvent event) {
        return surprises.get(event);
    }

    /** @return all the Surprise events drawn for this player */
    public int surpriseCount() {
        int total = 0;
        for (int count : surprises.values()) {
            total += count;
        }
        return total;
    }

    /** @return true if a computer played for this player */
    public boolean isComputer() {
        return type.isComputer();
    }
}
