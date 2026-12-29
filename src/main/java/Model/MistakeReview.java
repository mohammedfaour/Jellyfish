package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * One player goes through their mistakes and tries every question again (bonus, FR-Q-10
 * proposed). A right answer fixes the mistake. After a wrong answer, or after looking at the
 * solution, the question stays and comes back later. The review ends when all are fixed.
 */
public final class MistakeReview {

    /** What the player did with the question shown now. */
    public enum State {
        /** The player may choose an option. */
        CHOOSING,
        /** The player chose the right option: the mistake is fixed. */
        FIXED,
        /** The player chose a wrong option again. */
        WRONG_AGAIN,
        /** The player asked to see the answer. */
        SHOWN
    }

    private final List<Mistake> open;
    private final int total;
    private int index;
    private int chosen = -1;
    private State state = State.CHOOSING;

    /** @param mistakes the mistakes of one player, in the order to review them */
    public MistakeReview(List<Mistake> mistakes) {
        open = new ArrayList<>(mistakes);
        total = open.size();
    }

    /** @return true if there is no mistake left */
    public boolean isDone() {
        return open.isEmpty();
    }

    /**
     * @return the mistake shown now
     * @throws IllegalStateException if the review is done
     */
    public Mistake current() {
        if (isDone()) {
            throw new IllegalStateException("there is no mistake left");
        }
        return open.get(index);
    }

    public State getState() {
        return state;
    }

    /** @return the option chosen now, or -1 if none was chosen */
    public int getChosen() {
        return chosen;
    }

    /** @return how many mistakes the review started with */
    public int getTotal() {
        return total;
    }

    /** @return how many are fixed, with the one shown now */
    public int getFixed() {
        return total - open.size() + (state == State.FIXED ? 1 : 0);
    }

    /** @return true if the player may choose this option; the old wrong answer is closed */
    public boolean canChoose(int option) {
        return !isDone() && state == State.CHOOSING && option >= 0 && option < Question.OPTION_COUNT
                && option != current().chosenIndex();
    }

    /**
     * The player tries the question again.
     *
     * @return {@link State#FIXED} or {@link State#WRONG_AGAIN}
     * @throws IllegalStateException if this option may not be chosen now
     */
    public State choose(int option) {
        if (!canChoose(option)) {
            throw new IllegalStateException("option " + option + " may not be chosen now");
        }
        chosen = option;
        state = current().question().isCorrect(option) ? State.FIXED : State.WRONG_AGAIN;
        return state;
    }

    /** Shows the right answer without fixing the mistake; does nothing after a choice. */
    public void showAnswer() {
        if (!isDone() && state == State.CHOOSING) {
            state = State.SHOWN;
        }
    }

    /** Goes to the next open mistake; after the last one the review starts again. */
    public void next() {
        if (isDone()) {
            return;
        }
        if (state == State.FIXED) {
            open.remove(index);
        } else {
            index++;
        }
        if (index >= open.size()) {
            index = 0;
        }
        chosen = -1;
        state = State.CHOOSING;
    }
}
