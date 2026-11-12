package Model;

/**
 * One of the six squares on a colour's personal home path. Only pieces of that colour
 * can enter it, so its occupants are protected (SRS FR-B-07). Step 6 is the finish.
 */
public class HomeSquare extends Square {

    private final PlayerColor color;

    /**
     * @param step  1-6; 1 is the first square after the arrow, 6 is the finish
     * @param color the colour that owns this home path
     */
    public HomeSquare(int step, PlayerColor color) {
        super(step);
        if (step < 1 || step > Board.HOME_PATH_LENGTH) {
            throw new IllegalArgumentException("home step must be 1-" + Board.HOME_PATH_LENGTH + ": " + step);
        }
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.color = color;
    }

    /** @return the colour that owns this home path */
    public PlayerColor getColor() {
        return color;
    }

    /** @return true for the last square of the home path, where a piece is finished */
    public boolean isFinish() {
        return getIndex() == Board.HOME_PATH_LENGTH;
    }

    @Override
    public SquareType getType() {
        return SquareType.HOME;
    }

    @Override
    public boolean isProtected() {
        return true;
    }

    @Override
    public String getSymbol() {
        return isFinish() ? "⌂" : ""; // house symbol on the finish square
    }

    @Override
    public String toString() {
        return "HOME(" + getIndex() + ", " + color + ")";
    }
}
