package Model;

/** A plain square on the shared route. Pieces on it can be captured. */
public class RegularSquare extends Square {

    public RegularSquare(int index) {
        super(index);
    }

    @Override
    public SquareType getType() {
        return SquareType.REGULAR;
    }

    @Override
    public boolean isProtected() {
        return false;
    }

    @Override
    public String getSymbol() {
        return "";
    }
}
