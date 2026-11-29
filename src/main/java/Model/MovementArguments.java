package Model;

/**
 * Argument checks shared by the concrete {@link MovementStrategy} classes. Package-private:
 * it is a helper of the strategies, not part of their public interface.
 */
final class MovementArguments {

    private MovementArguments() {
    }

    /**
     * @throws IllegalArgumentException if an argument is null or the piece is in its castle
     *                                  (a castle piece enters with a regular 6, FR-G-12, and
     *                                  has no step count)
     */
    static void check(Piece piece, Board board, DiceRoll roll) {
        if (piece == null || board == null || roll == null) {
            throw new IllegalArgumentException("piece, board and roll must not be null");
        }
        if (piece.isInCastle()) {
            throw new IllegalArgumentException(piece + " is in its castle; it enters with a "
                    + MoveService.ENTRY_ROLL + ", not with a step count");
        }
    }
}
