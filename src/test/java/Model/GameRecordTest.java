package Model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link GameRecord}, one row of the game history (FR-H-01, FR-H-04). */
class GameRecordTest {

    private static final LocalDateTime END = LocalDateTime.of(2026, 10, 19, 12, 1, 0);
    private static final Duration TIME = Duration.ofMinutes(65).plusSeconds(4);

    private static GameRecord record(int id, List<String> names, Duration duration) {
        return new GameRecord(id, Difficulty.HARD, END, names, duration);
    }

    @Test
    void placeNamesAreGivenInPlaceOrder() {
        GameRecord game = record(1, List.of("Mor", "Noy", "Safa"), TIME);

        assertEquals(Optional.of("Mor"), game.placeName(1));
        assertEquals(Optional.of("Safa"), game.placeName(3));
        assertEquals(Optional.empty(), game.placeName(4), "three players: no fourth place");
    }

    @Test
    void placeOutsideOneToFourIsRejected() {
        GameRecord game = record(1, List.of("Mor", "Noy"), TIME);

        assertThrows(IllegalArgumentException.class, () -> game.placeName(0));
        assertThrows(IllegalArgumentException.class, () -> game.placeName(5));
    }

    @Test
    void gameIdMustBePositive() {
        // Boundary values: 0 is rejected, 1 is the smallest valid id (FR-H-02).
        assertThrows(IllegalArgumentException.class, () -> record(0, List.of("A", "B"), TIME));
        assertEquals(1, record(1, List.of("A", "B"), TIME).gameId());
    }

    @Test
    void aGameHasTwoToFourPlaces() {
        assertThrows(IllegalArgumentException.class, () -> record(1, List.of("A"), TIME));
        assertThrows(IllegalArgumentException.class,
                () -> record(1, List.of("A", "B", "C", "D", "E"), TIME));
        assertEquals(4, record(1, List.of("A", "B", "C", "D"), TIME).placeNames().size());
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> record(1, List.of("A", " "), TIME));
    }

    @Test
    void negativeDurationIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> record(1, List.of("A", "B"), Duration.ofSeconds(-1)));
        assertEquals(Duration.ZERO, record(1, List.of("A", "B"), Duration.ZERO).duration());
    }

    @Test
    void timesAreKeptToTheSecondLikeTheCsv() {
        GameRecord game = new GameRecord(1, Difficulty.EASY, END.plusNanos(900_000_000),
                List.of("A", "B"), Duration.ofMillis(5_999));

        assertEquals(END, game.finishedAt());
        assertEquals(Duration.ofSeconds(5), game.duration());
    }

    @Test
    void namesCannotBeChangedAfterwards() {
        List<String> names = new ArrayList<>(List.of("A", "B"));
        GameRecord game = record(1, names, TIME);
        names.add("C");

        assertEquals(List.of("A", "B"), game.placeNames());
        assertThrows(UnsupportedOperationException.class, () -> game.placeNames().add("D"));
    }
}
