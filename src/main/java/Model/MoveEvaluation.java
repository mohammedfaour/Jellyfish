package Model;

import java.util.List;
import java.util.Optional;

/**
 * The points the smart computer gives one move, with the reason for every part of them
 * (bonus, Exercise 7). {@link SmartComputer} plays the move with the highest
 * {@link #total()}; the {@link MoveAdvisor} uses the reasons to explain a hint.
 *
 * @param piece   the piece that would move
 * @param target  its progress after the move
 * @param reasons the parts of the points, in the order the rules were applied
 */
public record MoveEvaluation(Piece piece, int target, List<Reason> reasons) {

    /** What a part of the points is for. */
    public enum Kind {
        /** One point per step of progress, so among equal moves the piece further ahead moves. */
        PROGRESS,
        /** The piece reaches its finish square. */
        FINISH,
        /** The piece lands on a lone opponent piece and captures it ({@link Reason#other()}). */
        CAPTURE,
        /** The piece comes out of its castle. */
        LEAVE_CASTLE,
        /** The piece ends on a protected square or on its home path. */
        SAFE,
        /** The piece leaves a square where an opponent ({@link Reason#other()}) could capture it. */
        ESCAPE,
        /** The piece ends where an opponent ({@link Reason#other()}) could capture it next turn. */
        DANGER
    }

    /**
     * One part of the points.
     *
     * @param kind   what it is for
     * @param points how many points (negative for a danger)
     * @param other  the opponent piece it is about (captured, escaped from, or threatening),
     *               or null
     */
    public record Reason(Kind kind, int points, Piece other) {

        public Reason {
            if (kind == null) {
                throw new IllegalArgumentException("kind must not be null");
            }
        }
    }

    public MoveEvaluation {
        if (piece == null || reasons == null) {
            throw new IllegalArgumentException("piece and reasons must not be null");
        }
        reasons = List.copyOf(reasons);
    }

    /** @return the sum of all the parts: the points the smart computer compares */
    public int total() {
        int sum = 0;
        for (Reason reason : reasons) {
            sum += reason.points();
        }
        return sum;
    }

    /** @return the part of this kind, or empty if the move does not have it */
    public Optional<Reason> reason(Kind kind) {
        for (Reason reason : reasons) {
            if (reason.kind() == kind) {
                return Optional.of(reason);
            }
        }
        return Optional.empty();
    }

    /** @return true if the move has a part of this kind */
    public boolean has(Kind kind) {
        return reason(kind).isPresent();
    }
}
