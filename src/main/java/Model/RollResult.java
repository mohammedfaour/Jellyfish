package Model;

import java.util.List;

/**
 * What happened when the current player rolled the dice.
 *
 * @param player          the player who rolled
 * @param value           the value of the regular die
 * @param legalMoves      pieces the player may now move (read-only); empty unless
 *                        {@code outcome} is {@link TurnManager.Outcome#CHOOSE_PIECE}
 * @param outcome         what the game does next
 * @param multiplierValue the Boost or UltraBoost die N on the Medium and Hard levels, or
 *                        {@link DiceRoll#NO_MULTIPLIER} on the Easy level (FR-G-06)
 */
public record RollResult(Player player, int value, List<Piece> legalMoves,
                         TurnManager.Outcome outcome, int multiplierValue) {

    public RollResult {
        if (player == null || outcome == null) {
            throw new IllegalArgumentException("player and outcome must not be null");
        }
        legalMoves = List.copyOf(legalMoves);
    }

    /** A roll of the regular die only (the Easy level). */
    public RollResult(Player player, int value, List<Piece> legalMoves,
                      TurnManager.Outcome outcome) {
        this(player, value, legalMoves, outcome, DiceRoll.NO_MULTIPLIER);
    }

    /** @return true if a Boost or UltraBoost die was rolled as well */
    public boolean hasMultiplier() {
        return multiplierValue != DiceRoll.NO_MULTIPLIER;
    }

    /** @return the rolled values together, as the movement rules use them */
    public DiceRoll diceRoll() {
        return new DiceRoll(value, multiplierValue);
    }
}
