package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the order of the players in the statistics (bonus, FR-H-08 proposed). */
class LeaderboardTest {

    private static final LocalDateTime ENDED = LocalDateTime.of(2026, 12, 29, 20, 0, 0);

    private final List<GameRecord> games = new ArrayList<>();

    private void game(Difficulty level, String... placeNames) {
        games.add(new GameRecord(games.size() + 1, level, ENDED, List.of(placeNames), Duration.ofMinutes(20)));
    }

    private static List<String> names(Leaderboard board) {
        return board.getPlayers().stream().map(PlayerStatistics::name).toList();
    }

    @Test
    void thePlayerWithMostWinsIsFirst() {
        game(Difficulty.EASY, "Noy", "Dana");
        game(Difficulty.EASY, "Dana", "Noy");
        game(Difficulty.EASY, "Dana", "Noy");

        Leaderboard board = Leaderboard.of(games);

        assertEquals(List.of("Dana", "Noy"), names(board));
        assertEquals(3, board.getGames());
        assertEquals(2, board.getPlayers().get(0).wins());
        assertEquals(1, board.getPlayers().get(1).wins());
    }

    @Test
    void withEqualWinsTheHigherWinRateIsFirst() {
        game(Difficulty.EASY, "Adam", "Omar");
        game(Difficulty.EASY, "Omar", "Adam", "Zoe");
        game(Difficulty.EASY, "Zoe", "Adam");   // Zoe: 1 of 2, Omar: 1 of 2, Adam: 1 of 3
        game(Difficulty.EASY, "Bar", "Adam");   // Bar: 1 of 1, Adam: 1 of 4

        assertEquals("Bar", names(Leaderboard.of(games)).get(0));
        assertEquals("Adam", names(Leaderboard.of(games)).get(3), "one win, but in four games");
    }

    @Test
    void withEqualWinRateTheBetterAveragePlaceIsFirst() {
        game(Difficulty.EASY, "Win", "Zoe", "Adam");

        assertEquals(List.of("Win", "Zoe", "Adam"), names(Leaderboard.of(games)));
    }

    @Test
    void equalPlayersAreInTheOrderOfTheirNames() {
        game(Difficulty.EASY, "noy", "Dana");
        game(Difficulty.EASY, "Dana", "noy");

        assertEquals(List.of("Dana", "noy"), names(Leaderboard.of(games)));
    }

    @Test
    void theSameNameInOtherLettersIsOnePlayerWithTheLastSpelling() {
        game(Difficulty.EASY, "amjad", "Dana");
        game(Difficulty.EASY, "Amjad", "Dana");

        Leaderboard board = Leaderboard.of(games);

        assertEquals(List.of("Amjad", "Dana"), names(board));
        assertEquals(2, board.getPlayers().get(0).games());
    }

    @Test
    void aLevelCountsOnlyItsOwnGames() {
        game(Difficulty.EASY, "Dana", "Noy");
        game(Difficulty.HARD, "Noy", "Omar");

        Leaderboard hard = Leaderboard.of(games, Difficulty.HARD);

        assertEquals(1, hard.getGames());
        assertEquals(List.of("Noy", "Omar"), names(hard));
        assertTrue(Leaderboard.of(games, Difficulty.MEDIUM).isEmpty());
        assertEquals(0, Leaderboard.of(games, Difficulty.MEDIUM).getGames());
    }

    @Test
    void computerPlayersAreLeftOutButTheirGamesCountForThePeople() {
        game(Difficulty.EASY, "Computer 2", "Dana");

        Leaderboard board = Leaderboard.of(games);

        assertEquals(List.of("Dana"), names(board));
        assertEquals(1, board.getPlayers().get(0).games());
        assertEquals(0, board.getPlayers().get(0).wins(), "the computer won, not Dana");
    }

    @Test
    void onlyTheNamesTheSetupScreenGivesAreComputerNames() {
        assertTrue(Leaderboard.isComputerName("Computer 1"));
        assertTrue(Leaderboard.isComputerName(" computer 4 "));
        assertFalse(Leaderboard.isComputerName("Computer 5"), "a game has four players at most");
        assertFalse(Leaderboard.isComputerName("Computer"));
        assertFalse(Leaderboard.isComputerName("My Computer 1"));
        assertFalse(Leaderboard.isComputerName(null));
    }

    @Test
    void aPlayerNamedTwiceInARowOfTheFileGetsOnlyTheBetterPlace() {
        game(Difficulty.EASY, "Dana", "dana", "Noy");

        PlayerStatistics dana = Leaderboard.of(games).getPlayers().get(0);

        assertEquals(1, dana.games());
        assertEquals(1.0, dana.averagePlace(), 1e-9);
    }

    @Test
    void aPlayerIsFoundInCapitalOrSmallLetters() {
        game(Difficulty.EASY, "Dana", "Noy");

        assertEquals("Dana", Leaderboard.of(games).find("DANA").orElseThrow().name());
        assertTrue(Leaderboard.of(games).find("Omar").isEmpty());
        assertTrue(Leaderboard.of(games).find(null).isEmpty());
    }

    @Test
    void noSavedGamesGiveAnEmptyBoard() {
        Leaderboard board = Leaderboard.of(List.of());

        assertTrue(board.isEmpty());
        assertEquals(0, board.getGames());
        assertThrows(UnsupportedOperationException.class, () -> board.getPlayers().clear());
    }

    @Test
    void itReadsWhatTheGameHistorySaved(@TempDir Path folder) throws IOException {
        GameHistory history = new GameHistory(folder.resolve(GameHistory.FILE_NAME));
        history.save(Difficulty.HARD, List.of("Amjad", "Daher", "Faour", "Modafar"), ENDED, Duration.ofMinutes(33));
        history.save(Difficulty.EASY, List.of("Faour", "Amjad"), ENDED, Duration.ofMinutes(9));
        history.save(Difficulty.EASY, List.of("Amjad", "Faour"), ENDED, Duration.ofMinutes(8));

        Leaderboard board = Leaderboard.of(history.read().records());

        assertEquals(List.of("Amjad", "Faour", "Daher", "Modafar"), names(board));
        assertEquals(Duration.ofMinutes(8), board.getPlayers().get(0).fastestWin().orElseThrow());
    }
}
