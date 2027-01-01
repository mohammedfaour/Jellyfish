package Controller;

import Model.MatchReport;
import View.MatchReportView;

import java.util.Optional;

/**
 * Connects the Advanced Match Report screen (bonus, Exercise 7) to the report of the game that
 * has just ended. The report is counted in the Model ({@link Model.MatchRecorder}); this
 * controller only keeps the last one and gives it to the view.
 */
public class MatchReportController {

    private final MatchReportView view;
    private MatchReport report;

    /**
     * @param view the report screen
     * @param back what "Back to Results" does
     */
    public MatchReportController(MatchReportView view, Runnable back) {
        if (view == null || back == null) {
            throw new IllegalArgumentException("view and back must not be null");
        }
        this.view = view;
        view.addBackListener(e -> back.run());
    }

    /**
     * @param finished the report of the game that has just ended, or empty if there is none
     * @return true if there is a report to open
     */
    public boolean setReport(Optional<MatchReport> finished) {
        report = finished.orElse(null);
        return report != null;
    }

    /** @return the report the screen opens with, if any */
    public Optional<MatchReport> getReport() {
        return Optional.ofNullable(report);
    }

    /**
     * Shows the report on the screen.
     *
     * @return false if there is no report (nothing is shown then)
     */
    public boolean open() {
        if (report == null) {
            return false;
        }
        view.showReport(report);
        return true;
    }
}
