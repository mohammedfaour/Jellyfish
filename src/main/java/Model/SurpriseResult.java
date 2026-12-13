package Model;

import java.util.List;

/**
 * What a Surprise event did (SRS FR-S-09: the system reports the event and its outcome).
 *
 * @param event        the event that was drawn
 * @param player       the player whose piece landed on the Surprise square
 * @param piece        that piece
 * @param movedPiece   the piece the event moved: the same piece for events 1, 3 and 4, the
 *                     chosen opponent piece for event 2, {@code null} if nothing moved
 *                     (events 5 and 6, or event 2 without an eligible opponent piece)
 * @param fromProgress progress of {@code movedPiece} before the event (0 if none)
 * @param toProgress   its progress after the event ({@link Piece#IN_CASTLE} for event 3)
 * @param dieRoll      the regular die rolled for event 2, or 0
 * @param captured     opponent pieces captured where the moved piece landed (read-only)
 * @param finished     true if the moved piece reached its finish square
 * @param limit        why the moved piece went less far than the event asked, if it did
 */
public record SurpriseResult(SurpriseEvent event, Player player, Piece piece,
                             Piece movedPiece, int fromProgress, int toProgress, int dieRoll,
                             List<Piece> captured, boolean finished,
                             QuestionEffectResult.Limit limit) {

    public SurpriseResult {
        if (event == null || player == null || piece == null || limit == null) {
            throw new IllegalArgumentException("event, player, piece and limit must not be null");
        }
        captured = List.copyOf(captured);
    }

    /** @return true if the event moved a piece to another square or to the castle */
    public boolean moved() {
        return movedPiece != null && toProgress != fromProgress;
    }

    /** @return true if the event captured an opponent piece */
    public boolean capturedAny() {
        return !captured.isEmpty();
    }
}
