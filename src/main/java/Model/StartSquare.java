package Model;

/**
 * The square (marked #) where a colour's pieces enter the route from the castle.
 * Its location is fixed for each difficulty (SRS FR-B-05) and it is protected (FR-B-07).
 */
public class StartSquare extends Square {

    private final PlayerColor color;

    public StartSquare(int index, PlayerColor color) {
        super(index);
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.color = color;
    }

    /** @return the colour whose pieces enter the board here */
    public PlayerColor getColor() {
        return color;
    }

    @Override
    public SquareType getType() {
        return SquareType.START;
    }

    @Override
    public boolean isProtected() {
        return true;
    }

    @Override
    public String getSymbol() {
        return "#";
    }

    @Override
    public String toString() {
        return "START(" + getIndex() + ", " + color + ")";
    }
}
