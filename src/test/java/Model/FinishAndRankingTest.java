package Model;

import Model.TurnManager.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for finishing and ranking through {@link Game} (SRS FR-M-09..13, user story US-5):
 * exact finish, finished pieces and players, the ranking and the end of the game.
 * Every turn is played with a scripted die, so the tests are deterministic.
 */
class FinishAndRankingTest {

    private static final GameConfig TWO_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar"), List.of(PlayerColor.RED, PlayerColor.GREEN));
    private static final GameConfig THREE_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar", "Lior"),
            List.of(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW));
    private static final GameConfig FOUR_PLAYERS = new GameConfig(Difficulty.EASY,
            List.of("Dana", "Omar", "Lior", "Noa"),
            List.of(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE));

    private static Game game(GameConfig config, int... rolls) {
        return new Game(config, new ScriptedDie(rolls), new Random(2026));
    }

    private static Player player(Game game, int index) {
        return game.getPlayers().get(index);
    }

    private static Piece piece(Game game, int player, int number) {
        return player(game, player).getPieces().get(number);
    }

    /** Puts three of the player's pieces on the finish and the fourth {@code stepsLeft} before it. */
    private static Piece almostFinish(Game game, int playerIndex, int stepsLeft) {
        Player p = player(game, playerIndex);
        int finish = game.getBoard().getFinishProgress(p.getColor());
        for (int i = 0; i < 3; i++) {
            p.getPieces().get(i).moveTo(finish);
        }
        Piece last = p.getPieces().get(3);
        last.moveTo(finish - stepsLeft);
        return last;
    }

    // ---- FR-M-09: exact finish; FR-M-10: an overshooting piece cannot be chosen ----

    @Test
    void rollLargerThanTheStepsLeftMustBeUsedByAnotherPiece() {
        Game game = game(TWO_PLAYERS, 5);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        Piece nearFinish = piece(game, 0, 0);
        Piece onRoute = piece(game, 0, 1);
        nearFinish.moveTo(finish - 3);
        onRoute.moveTo(10);

        RollResult roll = game.roll();

        assertEquals(Outcome.CHOOSE_PIECE, roll.outcome());
        assertEquals(List.of(onRoute), roll.legalMoves(), "a 5 would pass the finish");
        assertThrows(IllegalArgumentException.class, () -> game.move(nearFinish));
    }

    @Test
    void rollLargerThanTheStepsLeftWithNoOtherPiecePassesTheTurn() {
        Game game = game(TWO_PLAYERS, 4);
        piece(game, 0, 0).moveTo(game.getBoard().getFinishProgress(PlayerColor.RED) - 2);

        RollResult roll = game.roll();

        assertEquals(Outcome.TURN_PASSED, roll.outcome());
        assertSame(player(game, 1), game.getCurrentPlayer());
    }

    @Test
    void exactRollPutsThePieceOnTheFinishSquare() {
        Game game = game(TWO_PLAYERS, 2);
        Piece p = piece(game, 0, 0);
        p.moveTo(game.getBoard().getFinishProgress(PlayerColor.RED) - 2);

        MoveResult result = game.move(rollAndExpect(game, p));

        assertTrue(result.finished());
        HomeSquare square = (HomeSquare) p.getSquare(game.getBoard());
        assertTrue(square.isFinish());
        assertFalse(game.isOver(), "one finished piece does not finish the player");
        assertNull(game.getWinner());
    }

    // ---- FR-M-11: finished pieces ----

    @Test
    void finishedPiecesAreNeverOfferedAsLegalMoves() {
        Game game = game(TWO_PLAYERS, 6);
        Piece done = piece(game, 0, 0);
        done.moveTo(game.getBoard().getFinishProgress(PlayerColor.RED));

        RollResult roll = game.roll();

        assertFalse(roll.legalMoves().contains(done));
        assertEquals(3, roll.legalMoves().size(), "the other three may leave the castle");
        assertEquals(1, player(game, 0).getFinishedPieceCount(game.getBoard()));
    }

    // ---- FR-M-12: finished players and ranking; FR-M-13: end of game ----

    @Test
    void twoPlayerGameEndsWhenTheFirstPlayerFinishes() {
        Game game = game(TWO_PLAYERS, 3);
        Piece last = almostFinish(game, 0, 3);

        game.roll();
        game.move(last);

        assertTrue(game.isOver());
        assertEquals(Game.Phase.GAME_OVER, game.getPhase());
        assertSame(player(game, 0), game.getWinner());
        assertEquals(List.of(new Standing(1, player(game, 0)), new Standing(2, player(game, 1))),
                game.getRanking().getStandings());
        assertTrue(game.getRanking().isComplete());
        assertThrows(IllegalStateException.class, game::roll);
    }

    @Test
    void withThreePlayersTheGameGoesOnAfterTheFirstPlayerFinishes() {
        Game game = game(THREE_PLAYERS, 3);
        Piece last = almostFinish(game, 0, 3);

        game.roll();
        game.move(last);

        assertFalse(game.isOver());
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertSame(player(game, 0), game.getWinner(), "first place is known already");
        assertEquals(1, game.getRanking().getRank(player(game, 0)));
        assertSame(player(game, 1), game.getCurrentPlayer());
    }

    @Test
    void finishingWithASixDoesNotGiveAnotherRoll() {
        Game game = game(THREE_PLAYERS, 6);
        Piece last = almostFinish(game, 0, 6);

        game.roll();
        game.move(last);

        assertTrue(game.getRanking().isRanked(player(game, 0)));
        assertSame(player(game, 1), game.getCurrentPlayer(), "the turn passes even after a six");
    }

    @Test
    void finishedPlayerIsSkippedInTheTurnOrder() {
        // Dana finishes; then Omar and Lior roll a 1 with every piece in the castle.
        Game game = game(THREE_PLAYERS, 3, 1, 1, 1);
        Piece last = almostFinish(game, 0, 3);
        game.roll();
        game.move(last);

        assertSame(player(game, 1), game.getCurrentPlayer());
        game.roll();
        assertSame(player(game, 2), game.getCurrentPlayer());
        game.roll();
        assertSame(player(game, 1), game.getCurrentPlayer(), "Dana is skipped");
        game.roll();
        assertSame(player(game, 2), game.getCurrentPlayer());
    }

    @Test
    void threePlayerGameEndsWhenTheSecondPlayerFinishesAndTheLastPlayerIsThird() {
        Game game = game(THREE_PLAYERS, 3, 2);
        Piece danasLast = almostFinish(game, 0, 3);
        Piece omarsLast = almostFinish(game, 1, 2);

        game.roll();
        game.move(danasLast);
        game.roll();
        game.move(omarsLast);

        assertTrue(game.isOver());
        assertEquals(List.of(new Standing(1, player(game, 0)), new Standing(2, player(game, 1)),
                new Standing(3, player(game, 2))), game.getRanking().getStandings());
    }

    @Test
    void fourPlayerRankingFollowsTheFinishingOrderNotTheTurnOrder() {
        // Turn order Dana, Omar, Lior, Noa; finishing order Lior, Noa, Omar; Dana is last.
        Game game = game(FOUR_PLAYERS, 1, 1, 1, 1, 1, 1);
        Piece liorsLast = almostFinish(game, 2, 1);
        Piece noasLast = almostFinish(game, 3, 1);

        game.roll();                       // Dana: 1, every piece in the castle, turn passes
        game.roll();                       // Omar: 1, every piece in the castle, turn passes
        game.roll();
        game.move(liorsLast);              // Lior is 1st
        game.roll();
        game.move(noasLast);               // Noa is 2nd
        assertFalse(game.isOver());
        game.roll();                       // Dana: 1, no move
        Piece omarsLast = almostFinish(game, 1, 1);
        game.roll();
        game.move(omarsLast);              // Omar is 3rd, only Dana is left

        assertTrue(game.isOver());
        assertEquals(List.of(new Standing(1, player(game, 2)), new Standing(2, player(game, 3)),
                new Standing(3, player(game, 1)), new Standing(4, player(game, 0))),
                game.getRanking().getStandings());
    }

    @Test
    void lastPlayerTakesTheLastPlaceInAFourPlayerGame() {
        Game game = game(FOUR_PLAYERS, 1, 2, 1, 1);
        Piece danasLast = almostFinish(game, 0, 1);
        Piece omarsLast = almostFinish(game, 1, 2);
        Piece liorsLast = almostFinish(game, 2, 1);

        game.roll();
        game.move(danasLast);
        game.roll();
        game.move(omarsLast);
        assertFalse(game.isOver());
        game.roll();
        game.move(liorsLast);

        assertTrue(game.isOver());
        assertEquals(4, game.getRanking().getRank(player(game, 3)));
        assertEquals(4, game.getRanking().getStandings().size());
    }

    @Test
    void rejectedMoveLeavesPiecesTurnAndRankingUnchanged() {
        // QUAL-01: an illegal choice (overshooting piece, FR-M-10) changes nothing.
        Game game = game(THREE_PLAYERS, 3, 5);
        Piece danasLast = almostFinish(game, 0, 3);
        game.roll();
        game.move(danasLast);                         // Dana is 1st
        Piece omarsNear = almostFinish(game, 1, 3);
        Piece omarsOther = piece(game, 1, 2);
        omarsOther.moveTo(10);

        game.roll();                                  // Omar rolls 5: only piece 2 may move
        int before = omarsNear.getProgress();
        assertThrows(IllegalArgumentException.class, () -> game.move(omarsNear));

        assertEquals(before, omarsNear.getProgress());
        assertEquals(10, omarsOther.getProgress());
        assertSame(player(game, 1), game.getCurrentPlayer());
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
        assertEquals(List.of(player(game, 0)), game.getRanking().getFinishOrder());
    }

    /** Rolls and checks that the given piece is among the legal moves. */
    private static Piece rollAndExpect(Game game, Piece piece) {
        RollResult roll = game.roll();
        assertTrue(roll.legalMoves().contains(piece), piece + " should be able to move");
        return piece;
    }
}
