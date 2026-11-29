package Model;

/**
 * A square marked with a question mark. A piece that lands on it gets a question of the
 * square's level (SRS FR-B-07, FR-B-09). It is not protected: pieces on it can be captured.
 * Its location is chosen at random at the start of each game (FR-B-06).
 */
public class QuestionSquare extends Square {

    private final QuestionLevel level;

    public QuestionSquare(int index, QuestionLevel level) {
        super(index);
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        this.level = level;
    }

    /** @return the level of the questions asked on this square */
    public QuestionLevel getLevel() {
        return level;
    }

    @Override
    public SquareType getType() {
        return SquareType.QUESTION;
    }

    @Override
    public boolean isProtected() {
        return false;
    }

    @Override
    public String getSymbol() {
        return "?";
    }

    @Override
    public String toString() {
        return "QUESTION(" + getIndex() + ", " + level + ")";
    }
}
