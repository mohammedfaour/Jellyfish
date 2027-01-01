package Controller;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.GameHistory;
import Model.GameRecord;
import Model.Piece;
import Model.PlayerColor;
import Model.QuestionRepository;
import Model.QuestionSource;
import Model.RecordedGame;
import Model.Timeline;
import View.GameView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The game screen's controller with recorded games and What-if games (bonus, FR-TT-01 and
 * FR-TT-03 proposed). The Easy board has no Question or Surprise squares, so no window opens.
 */
class WhatIfGameTest {

    @TempDir
    Path folder;

    private final List<Game> watched = new ArrayList<>();
    private GameHistory history;
    private GameController controller;

    @BeforeEach
    void createController() {
        GameView view = new GameView() {
            private static final long serialVersionUID = 1L;

            @Override
            public void watch(Game game) {
                super.watch(game);
                watched.add(game);
            }
        };
        history = new GameHistory(folder.resolve("history.csv"));
        controller = new GameController(view, history,
                new QuestionSource(new QuestionRepository(folder.resolve("questions.db"))),
                () -> { }, (game, seconds) -> { });
    }

    private static GameConfig twoPeople() {
        return new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.YELLOW));
    }

    /** A finished game and the first step where a person chose a piece. */
    private record Choice(Timeline timeline, int step, Timeline.Decision decision) {
    }

    private static Choice pieceChoice(long seed) {
        RecordedGame real = TimeTravelControllerTest.wholeGame(Difficulty.EASY, seed);
        Timeline timeline = Timeline.of(real).orElseThrow();
        for (int step = 0; step < timeline.size(); step++) {
            Optional<Timeline.Decision> decision = timeline.decisionAt(step);
            if (decision.isPresent() && decision.get().choice() == Timeline.Choice.PIECE) {
                return new Choice(timeline, step, decision.get());
            }
        }
        throw new AssertionError("no choice of piece");
    }

    private static Piece otherPiece(RecordedGame whatIf, Timeline.Decision decision) {
        Piece real = decision.real().pieceIn(whatIf);
        return whatIf.getLegalMoves().stream().filter(piece -> piece != real).findFirst().orElseThrow();
    }

    @Test
    void everyNewGameIsRecordedAndARealGameIsStillSaved() throws Exception {
        assertTrue(controller.startGame(twoPeople()));
        RecordedGame game = assertInstanceOf(RecordedGame.class, watched.get(0));
        TimeTravelControllerTest.playUntilOver(game, new Random(2));
        List<GameRecord> saved = history.read().records();
        assertEquals(1, saved.size(), "the real game is saved, as before");
        assertTrue(controller.getSavedGameId().isPresent());
        assertEquals(0, game.tape().verify());
    }

    @Test
    void aWhatIfGameGoesOnWithTheNewChoiceAndIsNeverSaved() throws Exception {
        Choice choice = pieceChoice(21);
        RecordedGame whatIf = choice.timeline().branch(choice.step());
        Piece other = otherPiece(whatIf, choice.decision());

        controller.continueWhatIf(whatIf, other);

        assertSame(whatIf, watched.get(0), "the game screen shows the What-if game");
        assertEquals(choice.step() + 1, whatIf.getActionCount(), "the new choice was played at once");
        assertEquals(Model.GameAction.move(other), whatIf.tape().getActions().get(choice.step()),
                "the piece chosen again is what the What-if game recorded");
        TimeTravelControllerTest.playUntilOver(whatIf, new Random(5));
        assertTrue(history.read().records().isEmpty(), "a What-if game did not really happen");
        assertTrue(controller.getSavedGameId().isEmpty());
    }

    @Test
    void aRealGameCannotBeContinuedAsAWhatIfGame() {
        RecordedGame real = TimeTravelControllerTest.wholeGame(Difficulty.EASY, 22);
        assertThrows(IllegalArgumentException.class, () -> controller.continueWhatIf(real, null));
        assertThrows(IllegalArgumentException.class, () -> controller.continueWhatIf(null, null));
        assertTrue(watched.isEmpty(), "nothing was shown");
    }

    @Test
    void aChoiceOfPieceNeedsAPieceThatCanMove() {
        Choice choice = pieceChoice(23);
        RecordedGame whatIf = choice.timeline().branch(choice.step());
        assertThrows(IllegalArgumentException.class, () -> controller.continueWhatIf(whatIf, null));
        Piece stuck = whatIf.getPlayers().stream().flatMap(p -> p.getPieces().stream())
                .filter(piece -> !whatIf.getLegalMoves().contains(piece)).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> controller.continueWhatIf(whatIf, stuck));
        assertTrue(watched.isEmpty(), "a refused What-if does not change the game screen");
        assertEquals(choice.step(), whatIf.getActionCount());
    }

    @Test
    void aFinishedWhatIfGameCannotGoOnAgain() {
        Choice choice = pieceChoice(24);
        RecordedGame whatIf = choice.timeline().branch(choice.step());
        whatIf.move(otherPiece(whatIf, choice.decision()));
        TimeTravelControllerTest.playUntilOver(whatIf, new Random(6));
        assertThrows(IllegalArgumentException.class, () -> controller.continueWhatIf(whatIf, null));
    }

    @Test
    void aNewRealGameAfterAWhatIfGameIsSavedAgain() throws Exception {
        Choice choice = pieceChoice(25);
        RecordedGame whatIf = choice.timeline().branch(choice.step());
        controller.continueWhatIf(whatIf, otherPiece(whatIf, choice.decision()));
        assertTrue(controller.startGame(twoPeople()));
        TimeTravelControllerTest.playUntilOver(watched.get(1), new Random(7));
        assertEquals(1, history.read().records().size());
    }
}
