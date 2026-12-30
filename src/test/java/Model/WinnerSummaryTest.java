package Model;

import Model.WinnerSummary.Medal;
import Model.WinnerSummary.Place;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The data and rules of the winner screen (FR-UI-05, FR-M-12, FR-M-13, FR-H-02).
 * Developer: Muhammad Daher.
 */
class WinnerSummaryTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");

    @TempDir
    Path folder;

    /** A seeded game that has not started yet. */
    private static Game newGame(Difficulty difficulty, int players, long seed) {
        GameConfig config = new GameConfig(difficulty, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players));
        return new Game(config,
                DiceFactory.forDifficulty(difficulty).createDice(new Random(seed)),
                new Random(seed), QuestionLoader.loadDefault(new Random(seed)));
    }

    /** Plays a seeded game to the end with random legal choices. */
    private static Game finishedGame(Difficulty difficulty, int players, long seed) {
        return playToTheEnd(newGame(difficulty, players, seed), seed);
    }

    private static Game playToTheEnd(Game game, long seed) {
        Random choices = new Random(seed * 31 + 7);
        for (int step = 0; !game.isOver(); step++) {
            if (step > 100_000) {
                fail("game did not end: seed " + seed);
            }
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> {
                    List<Piece> legal = game.getLegalMoves();
                    game.move(legal.get(choices.nextInt(legal.size())));
                }
                case WAITING_FOR_ANSWER -> game.answerQuestion(choices.nextInt(4));
                case WAITING_FOR_SURPRISE_TARGET -> {
                    List<Piece> targets = game.getSurpriseTargets();
                    game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                }
                default -> fail("unexpected phase " + game.getPhase());
            }
        }
        return game;
    }

    private static Place place(int rank, String name, PlayerColor color, int home) {
        return new Place(rank, name, color, home, Medal.NONE);
    }

    // UT-W-01
    @Test
    void theWinnerIsTheFirstPlaceOfTheGameRanking() {
        Game game = finishedGame(Difficulty.EASY, 4, 3);

        WinnerSummary summary = WinnerSummary.of(game, 600, OptionalInt.of(5));

        Player first = game.getRanking().getStandings().get(0).player();
        assertEquals(first.getName(), summary.getWinner().name());
        assertEquals(first.getColor(), summary.getWinner().color());
        assertEquals(first.getName() + " wins!", summary.getHeadline());
    }

    // UT-W-02
    @Test
    void everyPlayerGetsOnePlaceInRankOrder() {
        for (int players = 2; players <= 4; players++) {
            Game game = finishedGame(Difficulty.EASY, players, 11);

            List<Place> places = WinnerSummary.of(game, 60, OptionalInt.empty()).getPlaces();

            assertEquals(players, places.size());
            for (int i = 0; i < players; i++) {
                assertEquals(i + 1, places.get(i).rank());
                assertEquals(game.getRanking().getStandings().get(i).player().getName(),
                        places.get(i).name());
            }
        }
    }

    // UT-W-03
    @Test
    void finishersHaveAllFourPiecesHomeAndTheLastPlayerHasFewer() {
        for (Difficulty difficulty : Difficulty.values()) {
            List<Place> places = WinnerSummary.of(finishedGame(difficulty, 3, 7), 0,
                    OptionalInt.empty()).getPlaces();

            assertEquals(4, places.get(0).piecesHome(), difficulty.name());
            assertEquals(4, places.get(1).piecesHome(), difficulty.name());
            assertTrue(places.get(2).piecesHome() < 4, difficulty.name()); // FR-M-13
        }
    }

    // UT-W-04
    @Test
    void aFourPlayerGameGivesGoldSilverAndBronzeAndNoMedalToTheLast() {
        assertEquals(Medal.GOLD, WinnerSummary.medalFor(1, 4));
        assertEquals(Medal.SILVER, WinnerSummary.medalFor(2, 4));
        assertEquals(Medal.BRONZE, WinnerSummary.medalFor(3, 4));
        assertEquals(Medal.NONE, WinnerSummary.medalFor(4, 4));
    }

    // UT-W-05
    @Test
    void theLastPlaceGetsNoMedalInSmallerGames() {
        assertEquals(Medal.GOLD, WinnerSummary.medalFor(1, 2));
        assertEquals(Medal.NONE, WinnerSummary.medalFor(2, 2));
        assertEquals(Medal.SILVER, WinnerSummary.medalFor(2, 3));
        assertEquals(Medal.NONE, WinnerSummary.medalFor(3, 3));
    }

    // UT-W-06
    @Test
    void aPlaceOutsideTheGameHasNoMedal() {
        assertThrows(IllegalArgumentException.class, () -> WinnerSummary.medalFor(0, 4));
        assertThrows(IllegalArgumentException.class, () -> WinnerSummary.medalFor(5, 4));
        assertThrows(IllegalArgumentException.class, () -> WinnerSummary.medalFor(3, 2));
    }

    // UT-W-07
    @Test
    void theSummaryOfARealGameUsesTheMedalRules() {
        List<Place> places = WinnerSummary.of(finishedGame(Difficulty.MEDIUM, 4, 2), 0,
                OptionalInt.empty()).getPlaces();

        assertEquals(List.of(Medal.GOLD, Medal.SILVER, Medal.BRONZE, Medal.NONE),
                places.stream().map(Place::medal).toList());
    }

    // UT-W-08
    @Test
    void aGameTimeUnderAnHourIsShownAsMinutesAndSeconds() {
        assertEquals("00:00", WinnerSummary.formatDuration(0));
        assertEquals("00:59", WinnerSummary.formatDuration(59));
        assertEquals("01:00", WinnerSummary.formatDuration(60));
        assertEquals("12:34", WinnerSummary.formatDuration(754));
        assertEquals("59:59", WinnerSummary.formatDuration(3599));
    }

    // UT-W-09
    @Test
    void aGameTimeOfAnHourOrMoreAlsoShowsTheHours() {
        assertEquals("1:00:00", WinnerSummary.formatDuration(3600));
        assertEquals("1:02:05", WinnerSummary.formatDuration(3725));
        assertEquals("10:00:00", WinnerSummary.formatDuration(36000));
    }

    // UT-W-10
    @Test
    void aNegativeGameTimeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> WinnerSummary.formatDuration(-1));
        Game game = finishedGame(Difficulty.EASY, 2, 1);
        assertThrows(IllegalArgumentException.class,
                () -> WinnerSummary.of(game, -1, OptionalInt.empty()));
    }

    // UT-W-11
    @Test
    void aSavedGameShowsItsGameHistoryNumber() {
        WinnerSummary summary = WinnerSummary.of(finishedGame(Difficulty.EASY, 2, 4), 95,
                OptionalInt.of(7));

        assertEquals(OptionalInt.of(7), summary.getSavedGameId());
        assertEquals("Saved to Game History (game #7)", summary.getSavedText());
        assertEquals("01:35", summary.getDurationText());
    }

    // UT-W-12
    @Test
    void aGameThatWasNotSavedShowsNoGameNumber() {
        WinnerSummary summary = WinnerSummary.of(finishedGame(Difficulty.EASY, 2, 4), 95,
                OptionalInt.empty());

        assertTrue(summary.getSavedGameId().isEmpty());
        assertEquals("", summary.getSavedText());
    }

    // UT-W-13
    @Test
    void aSavedGameNumberMustBePositive() {
        List<Place> places = List.of(place(1, "Dana", PlayerColor.RED, 4),
                place(2, "Omar", PlayerColor.GREEN, 1));

        assertThrows(IllegalArgumentException.class,
                () -> new WinnerSummary(places, Difficulty.EASY, 10, OptionalInt.of(0)));
    }

    // UT-W-14
    @Test
    void aGameThatIsNotOverHasNoWinnerScreen() {
        GameConfig config = new GameConfig(Difficulty.EASY, NAMES.subList(0, 2),
                List.of(PlayerColor.RED, PlayerColor.GREEN));
        Game game = new Game(config);

        assertThrows(IllegalStateException.class,
                () -> WinnerSummary.of(game, 10, OptionalInt.empty()));
    }

    // UT-W-15
    @Test
    void placesMustBeInRankOrderAndAtLeastTwo() {
        assertThrows(IllegalArgumentException.class, () -> new WinnerSummary(
                List.of(place(1, "Dana", PlayerColor.RED, 4)), Difficulty.EASY, 10,
                OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class, () -> new WinnerSummary(
                List.of(place(2, "Omar", PlayerColor.GREEN, 4), place(1, "Dana", PlayerColor.RED, 4)),
                Difficulty.EASY, 10, OptionalInt.empty()));
    }

    // UT-W-16
    @Test
    void aPlaceCannotHaveMoreThanFourPiecesHome() {
        assertThrows(IllegalArgumentException.class, () -> place(1, "Dana", PlayerColor.RED, 5));
        assertThrows(IllegalArgumentException.class, () -> place(1, "Dana", PlayerColor.RED, -1));
    }

    // UT-W-17
    @Test
    void theDifficultyIsWrittenWithACapitalFirstLetter() {
        List<Place> places = List.of(place(1, "Dana", PlayerColor.RED, 4),
                place(2, "Omar", PlayerColor.GREEN, 0));

        assertEquals("Easy", new WinnerSummary(places, Difficulty.EASY, 0, OptionalInt.empty())
                .getDifficultyText());
        assertEquals("Hard", new WinnerSummary(places, Difficulty.HARD, 0, OptionalInt.empty())
                .getDifficultyText());
    }

    // UT-W-18
    @Test
    void thePlacesCannotBeChangedFromOutside() {
        List<Place> places = WinnerSummary.of(finishedGame(Difficulty.EASY, 2, 9), 0,
                OptionalInt.empty()).getPlaces();

        assertThrows(UnsupportedOperationException.class,
                () -> places.add(place(3, "Lior", PlayerColor.YELLOW, 0)));
    }

    // UT-W-19 (black-box test BB-3, FR-UI-05)
    @Test
    void aThreePlayerMediumGameShowsThreeRanksTheDifficultyAndTheGameTime() {
        Game game = finishedGame(Difficulty.MEDIUM, 3, 5);

        WinnerSummary summary = WinnerSummary.of(game, 754, OptionalInt.empty());

        assertEquals(List.of(1, 2, 3), summary.getPlaces().stream().map(Place::rank).toList());
        assertEquals(game.getRanking().getStandings().stream().map(s -> s.player().getName()).toList(),
                summary.getPlaces().stream().map(Place::name).toList());
        assertEquals(Difficulty.MEDIUM, summary.getDifficulty());
        assertEquals("Medium", summary.getDifficultyText());
        assertEquals(754, summary.getSeconds());
        assertEquals("12:34", summary.getDurationText());
    }

    // UT-W-21
    @Test
    void missingOrInvalidValuesAreRejected() {
        List<Place> places = List.of(place(1, "Dana", PlayerColor.RED, 4),
                place(2, "Omar", PlayerColor.GREEN, 0));

        assertThrows(IllegalArgumentException.class,
                () -> WinnerSummary.of(null, 0, OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new WinnerSummary(null, Difficulty.EASY, 0, OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new WinnerSummary(places, null, 0, OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new WinnerSummary(places, Difficulty.EASY, 0, null));
        assertThrows(IllegalArgumentException.class, () -> place(0, "Dana", PlayerColor.RED, 4));
        assertThrows(IllegalArgumentException.class, () -> place(1, null, PlayerColor.RED, 4));
        assertThrows(IllegalArgumentException.class, () -> place(1, " ", PlayerColor.RED, 4));
        assertThrows(IllegalArgumentException.class, () -> place(1, "Dana", null, 4));
        assertThrows(IllegalArgumentException.class,
                () -> new Place(1, "Dana", PlayerColor.RED, 4, null));
    }

    // UT-W-20 (black-box test BB-4, FR-H-02)
    @Test
    void theWinnerScreenShowsTheNumberEachGameWasSavedUnder() throws IOException {
        GameHistory history = new GameHistory(folder.resolve("history.csv"));
        List<String> savedTexts = new ArrayList<>();
        for (long seed = 1; seed <= 2; seed++) {
            Game game = newGame(Difficulty.EASY, 2, seed);
            HistoryRecorder recorder = new HistoryRecorder(history, Clock.systemUTC(),
                    error -> fail("the game should be saved: " + error));
            game.addListener(recorder);
            playToTheEnd(game, seed);

            OptionalInt savedId = recorder.getSavedRecord()
                    .map(record -> OptionalInt.of(record.gameId())).orElse(OptionalInt.empty());
            savedTexts.add(WinnerSummary.of(game, 0, savedId).getSavedText());
        }

        assertEquals(List.of("Saved to Game History (game #1)", "Saved to Game History (game #2)"),
                savedTexts);
        assertEquals(2, history.read().records().size(), "one record per game, none rewritten");

        // A history file with a wrong header is not overwritten (DATA-02): no number is shown.
        Path broken = folder.resolve("broken.csv");
        Files.writeString(broken, "not the course header\r\n", StandardCharsets.UTF_8);
        Game game = newGame(Difficulty.EASY, 2, 3);
        List<Exception> failures = new ArrayList<>();
        HistoryRecorder recorder = new HistoryRecorder(new GameHistory(broken), Clock.systemUTC(),
                failures::add);
        game.addListener(recorder);
        playToTheEnd(game, 3);

        assertEquals(1, failures.size());
        assertTrue(recorder.getSavedRecord().isEmpty());
        assertEquals("", WinnerSummary.of(game, 0, OptionalInt.empty()).getSavedText());
    }

    // UT-W-22 (bonus, What-if, FR-TT-03 proposed)
    @Test
    void aWhatIfGameIsNeverSavedAndSaysWhoWonTheRealGame() {
        RecordedGame real = GameTapeTest.playWholeGame(Difficulty.EASY, 2, 12);
        Timeline timeline = Timeline.of(real).orElseThrow();
        RecordedGame whatIf = timeline.branch(timeline.nextDecision(0).orElseThrow());
        GameTapeTest.playUntilOver(whatIf, new java.util.Random(99));
        // even if a number is given, a What-if game is not shown as saved
        WinnerSummary summary = WinnerSummary.of(whatIf, 30, OptionalInt.of(5));
        assertTrue(summary.getSavedGameId().isEmpty());
        assertTrue(summary.getWhatIf().isPresent());
        String winner = whatIf.getWinner().getName();
        String expected = winner.equals(real.getWinner().getName())
                ? "What-if game, not saved: " + winner + " won the real game too."
                : "What-if game, not saved: in the real game " + real.getWinner().getName()
                        + " won - this time " + winner + " wins!";
        assertEquals(expected, summary.getWhatIfText());
        assertEquals(expected, summary.getSavedText());
    }

    // UT-W-23 (bonus, What-if, FR-TT-03 proposed)
    @Test
    void theWhatIfTextComparesTheWinnerWithTheRealWinner() {
        List<Place> places = List.of(
                new Place(1, "Dana", PlayerColor.RED, 4, Medal.GOLD),
                new Place(2, "Omar", PlayerColor.BLUE, 1, Medal.NONE));
        WinnerSummary sameWinner = new WinnerSummary(places, Difficulty.EASY, 10, OptionalInt.empty(),
                new RecordedGame.WhatIf(40, "Dana", PlayerColor.RED));
        WinnerSummary otherWinner = new WinnerSummary(places, Difficulty.EASY, 10, OptionalInt.empty(),
                new RecordedGame.WhatIf(40, "Omar", PlayerColor.BLUE));
        WinnerSummary realGame = new WinnerSummary(places, Difficulty.EASY, 10, OptionalInt.of(3));
        assertEquals("What-if game, not saved: Dana won the real game too.", sameWinner.getWhatIfText());
        assertEquals("What-if game, not saved: in the real game Omar won - this time Dana wins!",
                otherWinner.getWhatIfText());
        assertEquals("", realGame.getWhatIfText());
        assertEquals("Saved to Game History (game #3)", realGame.getSavedText());
        assertThrows(IllegalArgumentException.class, () -> new WinnerSummary(places, Difficulty.EASY, 10,
                OptionalInt.of(3), new RecordedGame.WhatIf(40, "Dana", PlayerColor.RED)));
    }
}
