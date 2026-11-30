package Model;

import java.util.List;

/**
 * What an answered question did to the piece on the Question square (SRS FR-Q-06..09).
 *
 * @param piece        the piece that was on the Question square
 * @param level        the level of the question
 * @param correct      true if the answer was correct (forward), false if wrong (backward)
 * @param fromProgress the piece's progress before the effect
 * @param toProgress   its progress after the effect (equal to {@code fromProgress} if it
 *                     did not move)
 * @param captured     the opponent piece captured on the landing square (FR-Q-09),
 *                     read-only, may be empty
 * @param finished     true if the piece reached its finish square
 * @param limit        why the piece moved less than the full number of steps, if it did
 */
public record QuestionEffectResult(Piece piece, QuestionLevel level, boolean correct,
                                   int fromProgress, int toProgress, List<Piece> captured,
                                   boolean finished, Limit limit) {

    /** Why a question effect moved the piece less than its full number of steps. */
    public enum Limit {
        /** The piece moved the full number of steps. */
        NONE,
        /** Going back would pass the owner's Start square; it stopped there (FR-Q-07). */
        STOPPED_AT_START,
        /** An opponent's Double Block was in the way; it stopped before it (FR-Q-08). */
        STOPPED_BEFORE_BLOCK,
        /** Going forward would pass the finish square, so it did not move (FR-Q-08). */
        OVERSHOOT_NO_MOVE
    }

    public QuestionEffectResult {
        if (piece == null || level == null || limit == null) {
            throw new IllegalArgumentException("piece, level and limit must not be null");
        }
        captured = List.copyOf(captured);
    }

    /** @return true if the piece changed square */
    public boolean moved() {
        return toProgress != fromProgress;
    }

    /** @return the signed number of squares moved: positive forward, negative back */
    public int stepsMoved() {
        return toProgress - fromProgress;
    }

    /** @return true if the effect captured an opponent piece */
    public boolean capturedAny() {
        return !captured.isEmpty();
    }
}
