package Controller;

import Model.Mistake;
import Model.MistakeFile;
import Model.MistakeReview;
import View.ReviewView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Controller of "Review Your Mistakes" (bonus, FR-Q-10 proposed). It reads the saved
 * mistakes each time the screen opens, starts a {@link MistakeReview} for the chosen player,
 * and takes a mistake out of the file as soon as the player fixes it.
 */
public class ReviewController {

    static final String NOTHING = "No mistakes to review.<br><br>Questions are asked on the Medium and Hard boards.<br>"
            + "A question that is answered wrong is kept here until the player fixes it.";

    private final ReviewView view;
    private final MistakeFile file;
    private final Consumer<Boolean> answerSound;

    private List<Mistake> newestFirst = List.of();
    private MistakeReview review = new MistakeReview(List.of());
    private Runnable goBack = () -> { };

    /**
     * @param view        the review screen
     * @param file        where the mistakes are saved
     * @param answerSound told after every try whether it was right, to play a sound
     */
    public ReviewController(ReviewView view, MistakeFile file, Consumer<Boolean> answerSound) {
        this.view = view;
        this.file = file;
        this.answerSound = answerSound;
        view.setAnswerListener(this::choose);
        view.addPlayerListener(this::startReview);
        view.addShowListener(e -> {
            review.showAnswer();
            view.showReview(review);
        });
        view.addNextListener(e -> {
            review.next();
            view.showReview(review);
        });
        view.addBackListener(e -> goBack.run());
    }

    /** @return true if there is a saved mistake to review; false also if the file cannot be read */
    public boolean hasMistakes() {
        try {
            return !file.read().isEmpty();
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Reads the mistakes and shows those of the player who made the newest one.
     *
     * @param back what to do when "Back" is pressed: the screen is opened from two places
     */
    public void open(Runnable back) {
        goBack = back;
        try {
            newestFirst = new ArrayList<>(file.read());
        } catch (IOException e) {
            newestFirst = List.of();
            view.setPlayers(List.of());
            view.showMessage("The saved mistakes could not be read. The file was not changed.", false);
            return;
        }
        Collections.reverse(newestFirst);
        List<String> players = new ArrayList<>();
        Set<String> seen = new TreeSet<>();
        for (Mistake mistake : newestFirst) {
            if (seen.add(mistake.playerName().toLowerCase(Locale.ROOT))) {
                players.add(mistake.playerName());
            }
        }
        view.setPlayers(players);
        if (players.isEmpty()) {
            view.showMessage(NOTHING, false);
        } else {
            startReview(players.get(0));
        }
    }

    private void startReview(String player) {
        review = new MistakeReview(newestFirst.stream().filter(mistake -> mistake.isOf(player)).toList());
        view.showReview(review);
    }

    private void choose(int option) {
        if (!review.canChoose(option)) {
            return;
        }
        Mistake mistake = review.current();
        boolean right = review.choose(option) == MistakeReview.State.FIXED;
        answerSound.accept(right);
        view.showReview(review);
        if (right) {
            newestFirst.remove(mistake);
            try {
                file.remove(mistake);
            } catch (IOException e) {
                // It stays in the file, so the player will see this question once more.
            }
        }
    }
}
