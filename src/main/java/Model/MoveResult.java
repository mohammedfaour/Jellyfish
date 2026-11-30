package Model;

import java.util.List;

/**
 * What happened when a piece was moved.
 *
 * @param piece        the piece that moved
 * @param fromProgress its progress before the move ({@link Piece#IN_CASTLE} if it left the castle)
 * @param toProgress   its progress after the move
 * @param captured     opponent pieces sent back to their castles by this move (read-only, may be empty)
 * @param finished     true if the piece reached its finish square
 * @param stoppedByBlock true if an opponent's Double Block stopped the piece on the square
 *                       before it, so it did not use all its steps (FR-M-07, Ludo Project V2)
 */
public record MoveResult(Piece piece, int fromProgress, int toProgress,
                         List<Piece> captured, boolean finished, boolean stoppedByBlock) {

    public MoveResult {
        if (piece == null) {
            throw new IllegalArgumentException("piece must not be null");
        }
        captured = List.copyOf(captured);
    }

    /** A move that used all its steps (not stopped by a Double Block). */
    public MoveResult(Piece piece, int fromProgress, int toProgress,
                      List<Piece> captured, boolean finished) {
        this(piece, fromProgress, toProgress, captured, finished, false);
    }

    /** @return true if the move captured at least one opponent piece */
    public boolean capturedAny() {
        return !captured.isEmpty();
    }

    /** @return true if the piece left its castle with this move */
    public boolean leftCastle() {
        return fromProgress == Piece.IN_CASTLE;
    }
}
