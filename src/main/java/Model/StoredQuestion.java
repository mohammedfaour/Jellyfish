package Model;

/**
 * A question as it is saved in the questions database: the question and the number the
 * database gave it (FR-Q-01). The Question Manager uses the id to edit or delete a
 * question (FR-A-06..11).
 *
 * @param id       the row id in the {@code questions} table; never reused after a delete
 * @param question the question itself
 */
public record StoredQuestion(int id, Question question) {

    /**
     * @throws IllegalArgumentException if id is not positive or question is null
     */
    public StoredQuestion {
        if (id < 1) {
            throw new IllegalArgumentException("id must be positive: " + id);
        }
        if (question == null) {
            throw new IllegalArgumentException("question must not be null");
        }
    }
}
