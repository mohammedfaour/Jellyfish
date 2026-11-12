package Model;

import java.util.List;

/**
 * What happened when the current player rolled the die.
 *
 * @param player     the player who rolled
 * @param value      the value rolled
 * @param legalMoves pieces the player may now move (read-only); empty unless
 *                   {@code outcome} is {@link TurnManager.Outcome#CHOOSE_PIECE}
 * @param outcome    what the game does next
 */
public record RollResult(Player player, int value, List<Piece> legalMoves,
                         TurnManager.Outcome outcome) {

    public RollResult {
        if (player == null || outcome == null) {
            throw new IllegalArgumentException("player and outcome must not be null");
        }
        legalMoves = List.copyOf(legalMoves);
    }
}
