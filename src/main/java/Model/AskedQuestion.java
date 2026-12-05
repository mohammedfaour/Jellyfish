package Model;

/**
 * A question that is waiting for an answer: the player who must answer it, the piece that
 * landed on the Question square, and the question (SRS FR-Q-03, FR-Q-04).
 * <p>
 * The player is stored because the turn may already have passed to the next player when the
 * question is asked: after a move without a six, {@link Game#move(Piece)} passes the turn
 * first. The question window shows {@link #player()}'s name.
 *
 * @param player   the player who moved onto the Question square and must answer
 * @param piece    the piece standing on the Question square
 * @param question the question chosen for the square's level
 */
public record AskedQuestion(Player player, Piece piece, Question question) {

    public AskedQuestion {
        if (player == null || piece == null || question == null) {
            throw new IllegalArgumentException("player, piece and question must not be null");
        }
    }

    /** @return the level of the question, which is the level of the square */
    public QuestionLevel level() {
        return question.getLevel();
    }
}
