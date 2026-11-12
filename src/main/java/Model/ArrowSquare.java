package Model;

/**
 * A square marked with an arrow in a colour. A piece of the same colour that passes or
 * lands on it turns into its home path; for every other colour it behaves like a regular
 * square (SRS FR-B-08). Arrow squares are not protected (FR-B-07).
 */
public class ArrowSquare extends Square {

    private final PlayerColor color;

    public ArrowSquare(int index, PlayerColor color) {
        super(index);
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.color = color;
    }

    /** @return the colour this arrow leads home */
    public PlayerColor getColor() {
        return color;
    }

    /**
     * @param pieceColor colour of the piece on or passing the arrow
     * @return true if the piece should turn into its home path here
     */
    public boolean redirects(PlayerColor pieceColor) {
        return color == pieceColor;
    }

    @Override
    public SquareType getType() {
        return SquareType.ARROW;
    }

    @Override
    public boolean isProtected() {
        return false;
    }

    @Override
    public String getSymbol() {
        return "→"; // arrow
    }

    @Override
    public String toString() {
        return "ARROW(" + getIndex() + ", " + color + ")";
    }
}
