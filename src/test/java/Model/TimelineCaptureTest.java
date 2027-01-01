package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Finding the captures of a finished game (bonus, FR-TT-04 proposed). */
class TimelineCaptureTest {

    private static Timeline timelineOf(Difficulty level, long seed) {
        return Timeline.of(GameTapeTest.playWholeGame(level, 4, seed)).orElseThrow();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void aStepHasACaptureExactlyWhenItsWordsSaySo(Difficulty level) {
        int found = 0;
        for (long seed = 1; seed <= 5; seed++) {
            Timeline timeline = timelineOf(level, seed);
            for (Timeline.Step step : timeline.getSteps()) {
                boolean said = step.text().contains("back to the castle");
                assertEquals(said, timeline.captureAt(step.number()).isPresent(), step.text());
                found += said ? 1 : 0;
            }
        }
        assertTrue(found > 20, "only " + found + " captures");
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void theVictimStoodOnTheSquareBeforeAndIsInItsCastleAfter(Difficulty level) {
        int checked = 0;
        Timeline timeline = timelineOf(level, 11);
        for (Timeline.Step step : timeline.getSteps()) {
            Optional<Capture> capture = timeline.captureAt(step.number());
            if (capture.isEmpty() || step.text().contains("Surprise") || step.text().contains("question")) {
                continue; // there the pieces can move twice in one step
            }
            Game before = timeline.goTo(step.number() - 1);
            Piece victim = capture.get().victimIn(before).orElseThrow();
            assertEquals(capture.get().square(), victim.getSquare(before.getBoard()).getIndex(), step.text());
            Game after = timeline.goTo(step.number());
            assertTrue(capture.get().victimIn(after).orElseThrow().isInCastle(), step.text());
            assertNotEquals(capture.get().by(), capture.get().of());
            checked++;
        }
        assertTrue(checked > 3, "only " + checked + " captures");
    }

    @Test
    void stepsOutsideTheGameHaveNoCapture() {
        Timeline timeline = timelineOf(Difficulty.EASY, 1);
        assertTrue(timeline.captureAt(0).isEmpty());
        assertTrue(timeline.captureAt(-3).isEmpty());
        assertTrue(timeline.captureAt(timeline.size() + 1).isEmpty());
    }
}
