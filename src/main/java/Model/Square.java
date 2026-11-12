package Model;

/**
 * One square of the board. Every square knows its type, whether it protects the pieces
 * standing on it from capture, and the symbol the board view draws on it.
 */
public abstract class Square {

    private final int index;

    /**
     * @param index position of the square: 0-51 on the shared route of the Easy board,
     *              or 1-6 for a square on a colour's home path
     */
    protected Square(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("index must not be negative: " + index);
        }
        this.index = index;
    }

    /** @return the position of this square on its path */
    public int getIndex() {
        return index;
    }

    /** @return the type of this square */
    public abstract SquareType getType();

    /**
     * Start, Protection, Surprise and Home squares protect their occupants from capture;
     * other squares do not (SRS FR-B-07).
     *
     * @return true if a piece on this square cannot be captured
     */
    public abstract boolean isProtected();

    /** @return the symbol drawn on the square (SRS FR-B-09); empty for a regular square */
    public abstract String getSymbol();

    @Override
    public String toString() {
        return getType() + "(" + index + ")";
    }
}
