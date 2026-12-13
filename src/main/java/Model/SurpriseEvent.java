package Model;

/**
 * The six events of a Surprise square (SRS FR-S-02..08, Ludo Project V2). The declaration
 * order is the order of the client's list; each event has the probability given there.
 * The probabilities add up to 100%.
 */
public enum SurpriseEvent {

    /** FR-S-03: the piece goes straight to its finish square (10%). */
    GO_TO_FINISH(10, "Straight home", "the piece goes straight to its finish square"),
    /**
     * FR-S-04 as changed by Ludo V2 (pending PO confirmation): the player picks an opponent's
     * piece, a regular die is rolled, and that piece moves back half the roll, rounded up
     * (10%).
     */
    MOVE_OPPONENT_BACK(10, "Push an opponent back",
            "choose an opponent's piece; it moves back half a regular roll, rounded up"),
    /** FR-S-05: the piece goes back to its castle (10%). */
    BACK_TO_CASTLE(10, "Back to the castle", "the piece goes back to its castle"),
    /** FR-S-06: the piece moves back three steps (30%). */
    BACK_THREE(30, "Three steps back", "the piece moves back 3 steps"),
    /** FR-S-07: the player loses the next turn, even an extra roll after a 6 (30%). */
    LOSE_NEXT_TURN(30, "Lose a turn", "the player loses the next turn"),
    /** FR-S-08: an immediate special roll of the regular and UltraBoost dice (10%). */
    SPECIAL_ROLL(10, "Special roll",
            "an extra roll of the regular die and the UltraBoost die right now");

    /** Number of percent values a draw chooses from: 0 to 99. */
    public static final int PERCENT_RANGE = 100;

    private final int probability;
    private final String title;
    private final String description;

    SurpriseEvent(int probability, String title, String description) {
        this.probability = probability;
        this.title = title;
        this.description = description;
    }

    /**
     * Maps a percent value to an event (FR-S-02). The values 0-99 are divided in the
     * declaration order: 0-9 {@link #GO_TO_FINISH}, 10-19 {@link #MOVE_OPPONENT_BACK},
     * 20-29 {@link #BACK_TO_CASTLE}, 30-59 {@link #BACK_THREE}, 60-89
     * {@link #LOSE_NEXT_TURN}, 90-99 {@link #SPECIAL_ROLL}. A uniformly random percent
     * therefore draws each event with its probability.
     *
     * @param percent a value from 0 to 99
     * @return the event for that value
     * @throws IllegalArgumentException if percent is outside 0-99
     */
    public static SurpriseEvent fromPercent(int percent) {
        if (percent < 0 || percent >= PERCENT_RANGE) {
            throw new IllegalArgumentException("percent must be 0-99: " + percent);
        }
        int upperBound = 0;
        for (SurpriseEvent event : values()) {
            upperBound += event.probability;
            if (percent < upperBound) {
                return event;
            }
        }
        throw new IllegalStateException("the probabilities do not add up to 100");
    }

    /** @return the probability of this event in percent (FR-S-02) */
    public int getProbability() {
        return probability;
    }

    /** @return a short name for the screen, e.g. "Lose a turn" */
    public String getTitle() {
        return title;
    }

    /** @return what the event does, for the screen (FR-S-09) */
    public String getDescription() {
        return description;
    }
}
