package View;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the two "Review Mistakes" buttons (bonus, FR-Q-10 proposed). */
class ReviewButtonsTest {

    @Test
    void theStatisticsScreenOpensTheReview() {
        StatisticsView view = new StatisticsView();
        int[] pressed = {0};
        view.addReviewListener(e -> pressed[0]++);

        view.pressReview();

        assertEquals(1, pressed[0]);
    }

    @Test
    void theResultsShowTheButtonOnlyWhenThereIsSomethingToReview() {
        ResultsView view = new ResultsView();
        assertFalse(view.isReviewVisible());
        view.setReviewVisible(true);
        assertTrue(view.isReviewVisible());
    }
}
