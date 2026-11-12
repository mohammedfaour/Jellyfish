package Model;

/**
 * A die that can be rolled. Each kind of die (regular, Boost, UltraBoost) is a separate
 * implementation, so the game can use any of them through this interface
 * (Strategy pattern, SRS DC-03).
 */
public interface Dice {

    /**
     * Rolls the die.
     *
     * @return a value between {@link #getMinValue()} and {@link #getMaxValue()}, inclusive
     */
    int roll();

    /** @return the smallest value this die can produce */
    int getMinValue();

    /** @return the largest value this die can produce */
    int getMaxValue();

    /** @return the result of the most recent roll, or 0 if the die was not rolled yet */
    int getLastValue();

    /** @return a short name for the screen, e.g. "Regular" */
    String getName();
}
