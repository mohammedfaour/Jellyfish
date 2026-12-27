package View;

import java.util.ArrayList;
import java.util.List;

/**
 * The places a moving piece is drawn on, one after another, so the player sees it walk
 * square by square instead of jumping (bonus). Pure arithmetic, so it is tested without a
 * screen.
 */
final class MoveAnimation {

    /** The most pictures of one move; a longer move skips squares, so it never takes long. */
    static final int MAX_FRAMES = 12;
    /** How long each picture is shown, in milliseconds. */
    static final int FRAME_MS = 55;

    private MoveAnimation() {
    }

    /**
     * @param from      the progress before the move, or -1 if the piece was in its castle
     * @param to        the progress after the move
     * @param maxFrames the most frames to return (at least 1)
     * @return the progress values to draw the piece at, in order; the last one is always
     *         {@code to}. Leaving the castle shows only the Start square (0). The list is
     *         empty if the piece did not move.
     */
    static List<Integer> frames(int from, int to, int maxFrames) {
        if (maxFrames < 1) {
            throw new IllegalArgumentException("maxFrames must be at least 1: " + maxFrames);
        }
        List<Integer> all = new ArrayList<>();
        if (from == to) {
            return all;
        }
        int first = from < 0 ? 0 : from;
        if (from < 0) {
            all.add(0); // out of the castle onto the Start square
        }
        int step = to > first ? 1 : -1;
        for (int p = first + step; step > 0 ? p <= to : p >= to; p += step) {
            all.add(p);
        }
        if (all.size() <= maxFrames) {
            return all;
        }
        List<Integer> sampled = new ArrayList<>();
        for (int i = 1; i <= maxFrames; i++) {
            int index = (int) Math.round((double) i * all.size() / maxFrames) - 1;
            sampled.add(all.get(Math.max(0, index)));
        }
        return sampled;
    }
}
