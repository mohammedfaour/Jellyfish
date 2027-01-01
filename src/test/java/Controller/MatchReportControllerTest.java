package Controller;

import Model.Difficulty;
import Model.DiceSet;
import Model.Game;
import Model.GameConfig;
import Model.MatchRecorder;
import Model.MatchReport;
import Model.PlayerColor;
import Model.RegularDie;
import View.MatchReportView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Match Report controller keeps the last report and opens it (bonus, Exercise 7). */
class MatchReportControllerTest {

    private static MatchReport report() {
        Game game = new Game(new GameConfig(Difficulty.MEDIUM, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN)), new DiceSet(new RegularDie(new Random(1)), null),
                new Random(1));
        return MatchRecorder.observe(game).report(42);
    }

    @Test
    @DisplayName("MC-01 Without a report nothing opens; with one the view shows it")
    void opensOnlyWithAReport() throws Exception {
        AtomicInteger back = new AtomicInteger();
        SwingUtilities.invokeAndWait(() -> {
            MatchReportView view = new MatchReportView();
            MatchReportController controller = new MatchReportController(view, back::incrementAndGet);
            assertFalse(controller.setReport(Optional.empty()));
            assertFalse(controller.open(), "no report yet");
            MatchReport report = report();
            assertTrue(controller.setReport(Optional.of(report)));
            assertTrue(controller.open());
            assertEquals(Optional.of(report), controller.getReport());
        });
        assertEquals(0, back.get(), "opening does not go back");
        assertThrows(IllegalArgumentException.class, () -> new MatchReportController(null, () -> { }));
    }
}
