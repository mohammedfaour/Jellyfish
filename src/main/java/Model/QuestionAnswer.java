package Model;

/**
 * What happened when a question was answered (SRS FR-Q-05, FR-Q-06).
 *
 * @param asked       the question that was answered, with its player and piece
 * @param chosenIndex the option the player chose, 0 to 3
 * @param correct     true if it was the correct option
 * @param effect      what the answer did to the piece (forward or back 1-3 steps)
 */
public record QuestionAnswer(AskedQuestion asked, int chosenIndex, boolean correct,
                             QuestionEffectResult effect) {

    public QuestionAnswer {
        if (asked == null || effect == null) {
            throw new IllegalArgumentException("asked and effect must not be null");
        }
    }
}
