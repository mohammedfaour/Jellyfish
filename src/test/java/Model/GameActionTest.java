package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The recorded inputs of a game (bonus, Time Travel, FR-TT-01 proposed). */
class GameActionTest {

    private static Game twoPlayerGame() {
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE));
        return new Game(config, new ScriptedDie(6, 3), new Random(1));
    }

    @Test
    void aMoveNamesThePieceByColourAndNumber() {
        Game game = twoPlayerGame();
        Piece piece = game.getPlayers().get(1).getPieces().get(2);
        GameAction action = GameAction.move(piece);
        assertEquals(GameAction.Kind.MOVE, action.kind());
        assertEquals(PlayerColor.BLUE, action.color());
        assertEquals(2, action.number());
    }

    @Test
    void theNamedPieceIsFoundInAnotherCopyOfTheGame() {
        Game one = twoPlayerGame();
        Game two = twoPlayerGame();
        GameAction action = GameAction.target(one.getPlayers().get(0).getPieces().get(3));
        assertSame(two.getPlayers().get(0).getPieces().get(3), action.pieceIn(two));
    }

    @Test
    void aColourThatDoesNotPlayIsRefused() {
        GameAction green = new GameAction(GameAction.Kind.MOVE, PlayerColor.GREEN, 0, null, false);
        assertThrows(IllegalArgumentException.class, () -> green.pieceIn(twoPlayerGame()));
    }

    @Test
    void applyingARollRollsTheDice() {
        Game game = twoPlayerGame();
        GameAction.roll().applyTo(game);
        assertEquals(6, game.getLastRoll());
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
    }

    @Test
    void applyingAMoveMovesTheSamePiece() {
        Game game = twoPlayerGame();
        game.roll();
        Piece piece = game.getLegalMoves().get(0);
        GameAction.move(piece).applyTo(game);
        assertEquals(0, piece.getProgress()); // a 6 brings it to its Start square
    }

    @Test
    void anActionInTheWrongPhaseIsRefusedByTheRules() {
        Game game = twoPlayerGame();
        assertThrows(IllegalStateException.class, () -> GameAction.answer(0).applyTo(game));
        assertThrows(IllegalStateException.class,
                () -> GameAction.move(game.getPlayers().get(0).getPieces().get(0)).applyTo(game));
        assertThrows(IllegalArgumentException.class, () -> GameAction.roll().applyTo(null));
    }

    @Test
    void anAnswerIsOneOfTheFourOptions() {
        assertEquals(3, GameAction.answer(3).number());
        assertThrows(IllegalArgumentException.class, () -> GameAction.answer(4));
        assertThrows(IllegalArgumentException.class, () -> GameAction.answer(-1));
    }

    @Test
    void anActionMustBeComplete() {
        assertThrows(IllegalArgumentException.class, () -> new GameAction(null, null, 0, null, false));
        assertThrows(IllegalArgumentException.class, () -> GameAction.move(null));
        assertThrows(IllegalArgumentException.class, () -> GameAction.target(null));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.MOVE, null, 0, null, false));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.ROLL, PlayerColor.RED, 0, null, false));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.ROLL, null, 2, null, false));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.MOVE, PlayerColor.RED, 4, null, false));
    }

    @Test
    void onlyAQuestionEffectHasALevelAndARightOrWrongAnswer() {
        Piece piece = twoPlayerGame().getPlayers().get(0).getPieces().get(1);
        GameAction effect = GameAction.effect(piece, QuestionLevel.MEDIUM, true);
        assertEquals(QuestionLevel.MEDIUM, effect.level());
        assertEquals(true, effect.correct());
        assertThrows(IllegalArgumentException.class, () -> GameAction.effect(piece, null, true));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.MOVE, PlayerColor.RED, 1, QuestionLevel.EASY, false));
        assertThrows(IllegalArgumentException.class,
                () -> new GameAction(GameAction.Kind.ANSWER, null, 1, null, true));
    }

    @Test
    void anActionReadsLikeWhatThePlayerDid() {
        Piece piece = twoPlayerGame().getPlayers().get(1).getPieces().get(0);
        assertEquals("roll", GameAction.roll().toString());
        assertEquals("answer C", GameAction.answer(2).toString());
        assertEquals("move Blue 1", GameAction.move(piece).toString());
        assertEquals("target Blue 1", GameAction.target(piece).toString());
        assertEquals("effect HARD wrong on Blue 1",
                GameAction.effect(piece, QuestionLevel.HARD, false).toString());
    }

    @Test
    void twoActionsWithTheSameInputAreEqual() {
        Piece piece = twoPlayerGame().getPlayers().get(0).getPieces().get(0);
        assertEquals(GameAction.move(piece), GameAction.move(twoPlayerGame().getPlayers().get(0).getPieces().get(0)));
        assertEquals(GameAction.roll(), GameAction.roll());
    }
}
