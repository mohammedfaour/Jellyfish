package Model;

import java.util.List;
import java.util.Optional;

/**
 * A hint of the Smart Move Advisor (bonus, Exercise 7): the move it recommends, why, and the
 * other pieces of the player that are in danger.
 * <p>
 * Every danger here is a real one: an opponent's piece can capture the piece with one
 * possible roll of the level's dice, by the movement and capture rules of the game. The
 * smart computer's DANGER and ESCAPE points are an estimate by distance; {@link #landingThreat}
 * and {@link #currentThreat} tell whether that estimate is a real threat.
 *
 * @param player        the player the hint is for (the current player)
 * @param evaluation    the recommended move with the reasons for its points
 * @param warnings      the player's other pieces that an opponent can capture with its next
 *                      roll after the recommended move, and that opponent; in piece order
 * @param choices       how many pieces may move with this roll
 * @param landingThreat the opponent piece that can capture the recommended piece where it
 *                      lands, or empty
 * @param currentThreat the opponent piece that can capture the recommended piece where it
 *                      stands now (the move gets away from it), or empty
 */
public record MoveAdvice(Player player, MoveEvaluation evaluation, List<Warning> warnings, int choices,
                         Optional<Piece> landingThreat, Optional<Piece> currentThreat) {

    /**
     * A piece of the player in danger after the recommended move.
     *
     * @param piece  the player's piece
     * @param threat the opponent piece that can capture it with its next roll
     */
    public record Warning(Piece piece, Piece threat) {

        public Warning {
            if (piece == null || threat == null) {
                throw new IllegalArgumentException("piece and threat must not be null");
            }
        }
    }

    public MoveAdvice {
        if (player == null || evaluation == null || warnings == null || landingThreat == null
                || currentThreat == null) {
            throw new IllegalArgumentException("player, evaluation, warnings and threats must not be null");
        }
        if (choices < 1) {
            throw new IllegalArgumentException("a hint needs a piece that may move: " + choices);
        }
        warnings = List.copyOf(warnings);
    }

    /** A hint without any threat to the recommended piece. */
    public MoveAdvice(Player player, MoveEvaluation evaluation, List<Warning> warnings, int choices) {
        this(player, evaluation, warnings, choices, Optional.empty(), Optional.empty());
    }

    /** @return the recommended piece */
    public Piece piece() {
        return evaluation.piece();
    }
}
