package Model;

import Model.TurnManager.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** End-to-end tests for {@link Game}: whole turns played with a scripted die. */
class GameTest {

    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

    private static Game gameWithRolls(int... rolls) {
        return new Game(TWO_PLAYERS, new ScriptedDie(rolls), new Random(2026));
    }

    private static Piece piece(Game game, int player, int number) {
        return game.getPlayers().get(player).getPieces().get(number);
    }

    @Test
    void newGameCreatesPlayersInSetupOrderAndWaitsForTheFirstRoll() {
        Game game = gameWithRolls();

        assertEquals(Difficulty.EASY, game.getBoard().getDifficulty());
        assertEquals(2, game.getPlayers().size());
        assertEquals("Dana", game.getPlayers().get(0).getName());
        assertEquals(PlayerColor.GREEN, game.getPlayers().get(1).getColor());
        assertSame(game.getPlayers().get(0), game.getCurrentPlayer());
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertEquals(0, game.getLastRoll());
        assertTrue(game.getLegalMoves().isEmpty());
        assertNull(game.getWinner());
    }

    @Test
    void rollWithoutASixWhileAllPiecesAreInTheCastlePassesTheTurn() {
        Game game = gameWithRolls(3);

        RollResult roll = game.roll();

        assertEquals(3, roll.value());
        assertEquals(Outcome.TURN_PASSED, roll.outcome());
        assertTrue(roll.legalMoves().isEmpty());
        assertEquals("Omar", game.getCurrentPlayer().getName());
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
    }

    @Test
    void sixLetsAPieceLeaveTheCastleAndRollAgain() {
        Game game = gameWithRolls(6, 4);
        Piece first = piece(game, 0, 0);

        RollResult six = game.roll();
        assertEquals(Outcome.CHOOSE_PIECE, six.outcome());
        assertEquals(game.getPlayers().get(0).getPieces(), six.legalMoves());
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());

        assertTrue(game.move(first).leftCastle());
        assertEquals("Dana", game.getCurrentPlayer().getName(), "a six gives another roll");
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());

        RollResult four = game.roll();
        assertEquals(List.of(first), four.legalMoves(), "only the piece on the board can use a 4");
        game.move(first);
        assertEquals(4, first.getProgress());
        assertEquals("Omar", game.getCurrentPlayer().getName());
    }

    @Test
    void threeSixesInARowForfeitTheTurn() {
        Game game = gameWithRolls(6, 6, 6);
        Piece first = piece(game, 0, 0);

        game.roll();
        game.move(first);
        game.roll();
        game.move(first);
        RollResult third = game.roll();

        assertEquals(Outcome.TURN_FORFEITED, third.outcome());
        assertTrue(third.legalMoves().isEmpty());
        assertEquals(6, first.getProgress(), "the third six does not move anything");
        assertEquals("Omar", game.getCurrentPlayer().getName());
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
    }

    @Test
    void movingOntoAnOpponentCapturesIt() {
        Game game = gameWithRolls(3);
        Board board = game.getBoard();
        int square = board.getRouteIndexesOfType(SquareType.REGULAR).stream()
                .filter(i -> i >= 20 && i <= 35).findFirst()
                .orElseGet(() -> fail("no regular square between 20 and 35"));
        Piece danas = piece(game, 0, 0);
        Piece omars = piece(game, 1, 0);
        danas.moveTo(square - 3);                                     // Red starts at index 0
        omars.moveTo(square - board.getStartIndex(PlayerColor.GREEN)); // Green starts at index 13

        game.roll();
        MoveResult result = game.move(danas);

        assertEquals(List.of(omars), result.captured());
        assertTrue(omars.isInCastle());
        assertEquals("Omar", game.getCurrentPlayer().getName());
    }

    @Test
    void gameEndsWhenAPlayerFinishesAllFourPieces() {
        Game game = gameWithRolls(2);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        for (int i = 0; i < 3; i++) {
            piece(game, 0, i).moveTo(finish);
        }
        Piece last = piece(game, 0, 3);
        last.moveTo(finish - 2);

        game.roll();
        MoveResult result = game.move(last);

        assertTrue(result.finished());
        assertTrue(game.isOver());
        assertEquals(Game.Phase.GAME_OVER, game.getPhase());
        assertSame(game.getPlayers().get(0), game.getWinner());
        assertSame(game.getWinner(), game.getCurrentPlayer());
        assertThrows(IllegalStateException.class, game::roll);
    }

    @Test
    void sixThatNoPieceCanUseStillGivesAnotherRoll() {
        Game game = gameWithRolls(6, 3);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        for (int i = 0; i < 3; i++) {
            piece(game, 0, i).moveTo(finish);
        }
        Piece last = piece(game, 0, 3);
        last.moveTo(finish - 3);

        RollResult six = game.roll();
        assertEquals(Outcome.ROLL_AGAIN, six.outcome(), "a 6 would pass the finish");
        assertEquals("Dana", game.getCurrentPlayer().getName());

        game.roll();
        game.move(last);
        assertSame(game.getPlayers().get(0), game.getWinner());
    }

    @Test
    void actionsInTheWrongPhaseAreRejected() {
        Game game = gameWithRolls(6);
        assertThrows(IllegalStateException.class, () -> game.move(piece(game, 0, 0)),
                "move before roll");

        game.roll();
        assertThrows(IllegalStateException.class, game::roll, "roll before moving");
        assertThrows(IllegalArgumentException.class, () -> game.move(piece(game, 1, 0)),
                "the opponent's piece");
        assertThrows(IllegalArgumentException.class, () -> game.move(null));
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase(), "rejected moves change nothing");
    }

    @Test
    void defaultGameUsesARegularDie() {
        Game game = new Game(TWO_PLAYERS);

        int value = game.roll().value();
        assertTrue(value >= 1 && value <= 6);
    }

    @Test
    void easyGameGetsTheDiceOfItsLevelFromTheFactory() {
        Game game = new Game(TWO_PLAYERS);

        assertInstanceOf(RegularDie.class, game.getDice().getStepDie());
        assertFalse(game.getDice().hasMultiplierDie(), "Easy rolls the regular die only");
    }

    @Test
    void everyRollUsesTheStepDie() {
        DiceSet dice = new DiceSet(new ScriptedDie(4, 2), new ScriptedDie(3, 3));
        Game game = new Game(TWO_PLAYERS, dice, new Random(2026));

        assertEquals(4, game.roll().value());
        assertEquals(2, game.roll().value());
        assertSame(dice, game.getDice());
    }

    @Test
    void missingArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Game(null));
        assertThrows(IllegalArgumentException.class,
                () -> new Game(TWO_PLAYERS, (Dice) null, new Random(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new Game(TWO_PLAYERS, (DiceSet) null, new Random(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new Game(TWO_PLAYERS, new RegularDie(), null));
    }

    @Test
    void mediumAndHardGamesUseTheirOwnBoard() {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            GameConfig config = new GameConfig(difficulty,
                    List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));

            Game game = new Game(config);

            assertEquals(difficulty, game.getBoard().getDifficulty());
        }
    }
}
