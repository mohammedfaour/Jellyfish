package Model;

import java.util.List;

/**
 * A hint of the Smart Move Advisor (bonus, Exercise 7): the move it recommends, why, and the
 * other pieces of the player that are in danger now.
 *
 * @param player     the player the hint is for (the current player)
 * @param evaluation the recommended move with the reasons for its points
 * @param warnings   the player's other pieces that an opponent could capture with its next
 *                   roll, and that opponent; in the order of the pieces
 * @param choices    how many pieces may move with this roll
 */
public record MoveAdvice(Player player, MoveEvaluation evaluation, List<Warning> warnings, int choices) {

    /**
     * A piece of the player in danger where it stands now.
     *
     * @param piece  the player's piece
     * @param threat the opponent piece that could capture it with its next roll
     */
    public record Warning(Piece piece, Piece threat) {

        public Warning {
            if (piece == null || threat == null) {
                throw new IllegalArgumentException("piece and threat must not be null");
            }
        }
    }

    public MoveAdvice {
        if (player == null || evaluation == null || warnings == null) {
            throw new IllegalArgumentException("player, evaluation and warnings must not be null");
        }
        if (choices < 1) {
            throw new IllegalArgumentException("a hint needs a piece that may move: " + choices);
        }
        warnings = List.copyOf(warnings);
    }

    /** @return the recommended piece */
    public Piece piece() {
        return evaluation.piece();
    }
}
