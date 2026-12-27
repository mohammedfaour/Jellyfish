package Controller;

import View.TutorialProgress;
import View.TutorialView;

/**
 * Controller of "How to play" (bonus). {@link #open(Runnable)} starts the tutorial at its
 * first picture; Skip, or "Let's play!" on the last picture, closes it, remembers that it
 * was seen, and runs what should come next (the main menu).
 */
public class TutorialController {

    private final TutorialView view;
    private final TutorialProgress progress;
    private Runnable whenDone = () -> { };

    /**
     * @param view     the tutorial screen
     * @param progress where it is remembered that the tutorial was seen
     */
    public TutorialController(TutorialView view, TutorialProgress progress) {
        this.view = view;
        this.progress = progress;
        view.addSkipListener(e -> close());
        view.addFinishListener(e -> close());
    }

    /** @return true if the tutorial should open by itself (it was never closed before) */
    public boolean shouldShowAtStart() {
        return !progress.isSeen();
    }

    /**
     * Shows the first picture of the tutorial.
     *
     * @param next what to do when the tutorial is closed
     */
    public void open(Runnable next) {
        whenDone = next == null ? () -> { } : next;
        view.showSlide(0);
    }

    private void close() {
        progress.markSeen();
        whenDone.run();
    }
}
