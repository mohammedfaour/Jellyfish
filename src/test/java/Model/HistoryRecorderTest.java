package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link HistoryRecorder}: a finished game is saved once, with the play time
 * from the first roll; a game that is left is not saved (SRS FR-H-01, FR-H-05, DATA-03).
 */
class HistoryRecorderTest {

    private static final LocalDateTime FIRST_ROLL = LocalDateTime.of(2026, 12, 1, 10, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 10, 42, 5);

    @TempDir
    Path folder;

    /** A clock the test sets by hand. */
    private static final class TestClock extends Clock {
        private final ZoneId zone = ZoneId.of("Asia/Jerusalem");
        private Instant now;

        void set(LocalDateTime time) {
            now = time.atZone(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zoneId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final TestClock clock = new TestClock();
    private final List<Exception> failures = new ArrayList<>();

    private static Game game(PlayerColor... colors) {
        List<String> names = List.of("Dana", "Omar", "Lior", "Noa").subList(0, colors.length);
        GameConfig config = new GameConfig(Difficulty.EASY, names, List.of(colors));
        return new Game(config, new RegularDie(new Random(7)), new Random(7));
    }

    /** Plays until the game is over, always moving the first piece that may move. */
    private static void playToTheEnd(Game game) {
        for (int step = 0; step < 200_000 && !game.isOver(); step++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            } else {
                game.move(game.getLegalMoves().get(0));
            }
        }
        assertTrue(game.isOver(), "the game should finish");
    }

    private HistoryRecorder recorderFor(Game game, GameHistory history) {
        HistoryRecorder recorder = new HistoryRecorder(history, clock, failures::add);
        game.addListener(recorder);
        return recorder;
    }

    @Test
    void finishedGameIsSavedWithThePlayTimeFromTheFirstRoll() throws IOException {
        GameHistory history = new GameHistory(folder.resolve("history.csv"));
        Game game = game(PlayerColor.RED, PlayerColor.GREEN);
        HistoryRecorder recorder = recorderFor(game, history);

        clock.set(FIRST_ROLL);
        game.roll();
        clock.set(END); // every later roll and the end of the game happen at END
        playToTheEnd(game);

        List<GameRecord> saved = history.read().records();
        assertEquals(1, saved.size());
        GameRecord record = saved.get(0);
        assertEquals(1, record.gameId());
        assertEquals(Difficulty.EASY, record.difficulty());
        assertEquals(END, record.finishedAt());
        assertEquals(Duration.ofMinutes(42).plusSeconds(5), record.duration(), "from the first roll");
        assertEquals(game.getRanking().getStandings().stream().map(s -> s.player().getName()).toList(),
                record.placeNames());
        assertEquals(record, recorder.getSavedRecord().orElseThrow());
        assertTrue(failures.isEmpty());
    }

    @Test
    void threePlayerGameLeavesTheFourthPlaceEmpty() throws IOException {
        Path file = folder.resolve("history.csv");
        Game game = game(PlayerColor.RED, PlayerColor.YELLOW, PlayerColor.BLUE);
        recorderFor(game, new GameHistory(file));
        clock.set(END);

        playToTheEnd(game);

        String row = Files.readAllLines(file, StandardCharsets.UTF_8).get(1);
        assertTrue(row.matches("1,easy,01/12/2026;10:42:05,\\w+,\\w+,\\w+,,00:00:00"), row);
    }

    @Test
    void gameThatIsLeftBeforeTheEndIsNotSaved() {
        Path file = folder.resolve("history.csv");
        Game game = game(PlayerColor.RED, PlayerColor.GREEN);
        HistoryRecorder recorder = recorderFor(game, new GameHistory(file));
        clock.set(FIRST_ROLL);

        for (int i = 0; i < 20; i++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            } else {
                game.move(game.getLegalMoves().get(0));
            }
        }
        game.removeListener(recorder); // the players went back to the menu

        assertFalse(game.isOver());
        assertFalse(Files.exists(file), "FR-H-05: an aborted game is not stored");
        assertTrue(recorder.getSavedRecord().isEmpty());
    }

    @Test
    void eachFinishedGameGetsTheNextGameId() throws IOException {
        GameHistory history = new GameHistory(folder.resolve("history.csv"));
        clock.set(END);
        for (int i = 0; i < 2; i++) {
            Game game = game(PlayerColor.RED, PlayerColor.GREEN);
            recorderFor(game, history);
            playToTheEnd(game);
        }

        assertEquals(List.of(1, 2), history.read().records().stream().map(GameRecord::gameId).toList());
    }

    @Test
    void failedSaveIsReportedAndTheOtherListenersAreStillTold() throws IOException {
        Path file = folder.resolve("history.csv");
        Files.writeString(file, "not the course header\r\n", StandardCharsets.UTF_8);
        Game game = game(PlayerColor.RED, PlayerColor.GREEN);
        HistoryRecorder recorder = recorderFor(game, new GameHistory(file));
        List<String> laterListener = new ArrayList<>();
        game.addListener(new GameListener() {
            @Override
            public void gameOver(Game finished) {
                laterListener.add("over");
            }
        });
        clock.set(END);

        playToTheEnd(game);

        assertEquals(1, failures.size());
        assertInstanceOf(InvalidHistoryFileException.class, failures.get(0));
        assertEquals(List.of("over"), laterListener, "the results screen still opens");
        assertTrue(recorder.getSavedRecord().isEmpty());
        assertEquals("not the course header\r\n", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void missingArgumentsAreRejected() {
        GameHistory history = new GameHistory(folder.resolve("history.csv"));

        assertThrows(IllegalArgumentException.class, () -> new HistoryRecorder(null, clock, e -> { }));
        assertThrows(IllegalArgumentException.class, () -> new HistoryRecorder(history, null, e -> { }));
        assertThrows(IllegalArgumentException.class, () -> new HistoryRecorder(history, clock, null));
    }
}
