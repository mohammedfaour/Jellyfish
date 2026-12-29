package Model;

/**
 * A question that a player answered wrong (bonus, FR-Q-10 proposed). It keeps the whole
 * question, so it can be reviewed later even if the administrator changes or deletes it.
 *
 * @param playerName  the player who answered
 * @param question    the question
 * @param chosenIndex the wrong option the player chose, 0 to 3
 */
public record Mistake(String playerName, Question question, int chosenIndex) {

    /**
     * @throws IllegalArgumentException if a value is missing, or the chosen option is not one
     *                                  of the three wrong ones
     */
    public Mistake {
        if (playerName == null || playerName.isBlank() || question == null) {
            throw new IllegalArgumentException("a mistake needs a player and a question");
        }
        if (question.isCorrect(chosenIndex)) {
            throw new IllegalArgumentException("a right answer is not a mistake");
        }
        playerName = playerName.trim();
    }

    /** @return true if this player made the mistake; capital and small letters are the same */
    public boolean isOf(String name) {
        return name != null && playerName.equalsIgnoreCase(name.trim());
    }

    /** @return true if both are the same question of the same player, whatever they chose */
    public boolean isSameQuestion(Mistake other) {
        return isOf(other.playerName) && question.equals(other.question);
    }
}
