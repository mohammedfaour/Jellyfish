package Model;

/**
 * A square marked with a star. Pieces on it cannot be captured (SRS FR-B-07).
 * Its location is chosen at random at the start of each game (FR-B-06).
 */
public class ProtectionSquare extends Square {

    public ProtectionSquare(int index) {
        super(index);
    }

    @Override
    public SquareType getType() {
        return SquareType.PROTECTION;
    }

    @Override
    public boolean isProtected() {
        return true;
    }

    @Override
    public String getSymbol() {
        return "★"; // star
    }
}
