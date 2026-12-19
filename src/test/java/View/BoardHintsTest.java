package View;

import Model.Board;
import Model.DiceFactory;
import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.PlayerColor;
import Model.QuestionLoader;
import Model.SquareType;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the explanations shown when the mouse rests on the board (FR-UI-10, proposed). */
class BoardHintsTest {

    private static Game newGame(Difficulty difficulty, long seed) {
        GameConfig config = new GameConfig(difficulty, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN));
        return new Game(config, DiceFactory.forDifficulty(difficulty).createDice(new Random(seed)),
                new Random(seed), QuestionLoader.loadDefault(new Random(seed)));
    }

    private static BoardHints hints(Game game) {
        return new BoardHints(game, BoardLayout.forDifficulty(game.getBoard().getDifficulty()));
    }

    @Test
    void aCastleSaysWhoseItIsAndHowManyPiecesWait() {
        Game game = newGame(Difficulty.EASY, 1);
        BoardLayout layout = BoardLayout.forDifficulty(Difficulty.EASY);
        Point corner = layout.castleCorner(PlayerColor.RED);

        String text = hints(game).describe(new Point(corner.x, corner.y), List.of());

        assertTrue(text.contains("Dana's castle") && text.contains("4 pieces wait"), text);
    }

    @Test
    void aCastleOfAColourNobodyPlaysSaysSo() {
        Game game = newGame(Difficulty.EASY, 1);
        Point corner = BoardLayout.forDifficulty(Difficulty.EASY).castleCorner(PlayerColor.BLUE);

        String text = hints(game).describe(corner, List.of());

        assertTrue(text.contains("nobody plays Blue"), text);
    }

    @Test
    void aStartSquareSaysItIsSafe() {
        Game game = newGame(Difficulty.EASY, 1);
        Board board = game.getBoard();
        Point start = BoardLayout.forDifficulty(Difficulty.EASY).routeCell(board.getStartIndex(PlayerColor.GREEN));

        String text = hints(game).describe(start, List.of());

        assertTrue(text.contains("Start") && text.contains("Green") && text.contains("Safe"), text);
    }

    @Test
    void aQuestionSquareSaysHowFarAnAnswerMovesThePiece() {
        Game game = newGame(Difficulty.HARD, 1);
        int index = game.getBoard().getRouteIndexesOfType(SquareType.QUESTION).get(0);
        Point cell = BoardLayout.forDifficulty(Difficulty.HARD).routeCell(index);

        String text = hints(game).describe(cell, List.of());

        assertTrue(text.contains("question") && text.contains("Right answer")
                && text.contains("Wrong answer"), text);
    }

    @Test
    void aCellOutsideTheBoardHasNoExplanation() {
        Game game = newGame(Difficulty.EASY, 1);

        assertNull(hints(game).describe(new Point(-1, 3), List.of()));
        assertNull(hints(game).describe(new Point(99, 3), List.of()));
    }

    @Test
    void aPieceThatMayMoveSaysToClickIt() {
        for (long seed = 0; seed < 200; seed++) {
            Game game = newGame(Difficulty.EASY, seed);
            while (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            }
            if (game.getPhase() == Game.Phase.WAITING_FOR_MOVE) {
                Piece piece = game.getLegalMoves().get(0);
                String text = hints(game).describe(piece);
                assertTrue(text.contains("click it"), text);
                return;
            }
        }
    }

    @Test
    void aPieceThatWouldPassTheFinishSaysWhatItNeeds() {
        int found = 0;
        for (long seed = 0; seed < 60 && found == 0; seed++) {
            Game game = newGame(Difficulty.EASY, seed);
            Random choices = new Random(seed);
            for (int step = 0; step < 20_000 && !game.isOver() && found == 0; step++) {
                switch (game.getPhase()) {
                    case WAITING_FOR_ROLL -> game.roll();
                    case WAITING_FOR_MOVE -> {
                        BoardHints hints = hints(game);
                        Board board = game.getBoard();
                        for (Piece piece : game.getCurrentPlayer().getPieces()) {
                            if (!piece.isInCastle() && !piece.isFinished(board)
                                    && !game.getLegalMoves().contains(piece)
                                    && game.stepsFor(piece) > board.getFinishProgress(piece.getColor())
                                            - piece.getProgress()) {
                                String text = hints.describe(piece);
                                assertTrue(text.contains("would pass the finish")
                                        && text.contains("needs exactly"), text);
                                found++;
                            }
                        }
                        List<Piece> legal = game.getLegalMoves();
                        game.move(legal.get(choices.nextInt(legal.size())));
                    }
                    case WAITING_FOR_ANSWER -> game.answerQuestion(0);
                    case WAITING_FOR_SURPRISE_TARGET -> game.chooseSurpriseTarget(game.getSurpriseTargets().get(0));
                    default -> { }
                }
            }
        }
        assertTrue(found > 0, "no game had a piece that would pass the finish");
    }

    @Test
    void theLegendExplainsTheDoubleBlockAndTheQuestionSteps() {
        assertTrue(BoardHints.describeKind(null).contains("Double Block"));
        assertTrue(BoardHints.describeKind(new SquareInfo(SquareKind.QUESTION, null,
                Model.QuestionLevel.HARD, "?")).contains("3 steps"));
    }
}
