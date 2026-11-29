package Model;

/**
 * A Surprise square. Pieces on it cannot be captured (SRS FR-B-07). Its location is chosen
 * at random at the start of each game (FR-B-06). The surprise events it starts are planned
 * for Iteration 3 (FR-S-01..09).
 */
public class SurpriseSquare extends Square {

    public SurpriseSquare(int index) {
        super(index);
    }

    @Override
    public SquareType getType() {
        return SquareType.SURPRISE;
    }

    @Override
    public boolean isProtected() {
        return true;
    }

    @Override
    public String getSymbol() {
        return "!";
    }
}
