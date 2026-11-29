package Model;

import java.util.List;

/**
 * What was read from the game history file (SRS FR-H-03, FR-H-06): the games that could be
 * read, in file order, and one message for every row that could not be read and was
 * skipped. The Game History screen shows the games and warns about the skipped rows.
 *
 * @param records     the games, oldest first (read-only)
 * @param skippedRows e.g. "line 4: difficulty 'expert' is not easy, medium or hard" (read-only)
 */
public record HistoryReadResult(List<GameRecord> records, List<String> skippedRows) {

    public HistoryReadResult {
        records = List.copyOf(records);
        skippedRows = List.copyOf(skippedRows);
    }

    /** @return true if at least one row could not be read */
    public boolean hasSkippedRows() {
        return !skippedRows.isEmpty();
    }
}
