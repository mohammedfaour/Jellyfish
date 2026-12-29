package Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The question flow in {@link Game} (SRS FR-Q-03..06, FR-Q-09): a move that ends on a Question
 * square asks a question of the square's level; the answer applies the question effect.
 * Games are played on the real Medium and Hard boards with a scripted regular die.
 */
class QuestionTriggerTest {

    private static final long BOARD_SEED = 2026;

    private static GameConfig config(Difficulty difficulty) {
        return new GameConfig(difficulty, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN));
    }

    private static Game game(Difficulty difficulty, long boardSeed, QuestionBank bank, int... rolls) {
        return new Game(config(difficulty), new DiceSet(new ScriptedDie(rolls), null),
                new Random(boardSeed), bank);
    }

    private static QuestionBank bank() {
        return new QuestionBank(QuestionBankTest.questions(10), new Random(1));
    }

    private static Piece redPiece(Game game) {
        return game.getPlayers().get(0).getPieces().get(0);
    }

    /** @return the first progress of Red's path, at least 3, that is a Question square */
    private static int questionProgress(Board board) {
        for (int p = 3; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            if (board.getSquareAtProgress(PlayerColor.RED, p) instanceof QuestionSquare) {
                return p;
            }
        }
        return fail("no Question square on Red's path");
    }

    /** Puts Red's first piece 3 squares before a Question square and moves it there with a 3. */
    private static Game gameAfterMovingOntoAQuestionSquare(int... laterRolls) {
        int[] rolls = new int[laterRolls.length + 1];
        rolls[0] = 3;
        System.arraycopy(laterRolls, 0, rolls, 1, laterRolls.length);
        Game game = game(Difficulty.MEDIUM, BOARD_SEED, bank(), rolls);
        Piece piece = redPiece(game);
        piece.moveTo(questionProgress(game.getBoard()) - 3);
        game.roll();
        game.move(piece);
        return game;
    }

    @Test
    void landingOnAQuestionSquareAsksAQuestionOfItsLevel() {
        Game game = gameAfterMovingOntoAQuestionSquare();
        Piece piece = redPiece(game);
        QuestionSquare square = (QuestionSquare) piece.getSquare(game.getBoard());

        assertEquals(Game.Phase.WAITING_FOR_ANSWER, game.getPhase());
        AskedQuestion asked = game.getAskedQuestion();
        assertSame(game.getPlayers().get(0), asked.player(), "the player who moved answers");
        assertSame(piece, asked.piece());
        assertEquals(square.getLevel(), asked.level());
        assertEquals(square.getLevel(), asked.question().getLevel());
        assertThrows(IllegalStateException.class, game::roll, "no roll before the answer");
    }

    @Test
    void correctAnswerMovesThePieceForwardByTheLevelSteps() {
        Game game = gameAfterMovingOntoAQuestionSquare();
        AskedQuestion asked = game.getAskedQuestion();
        int from = redPiece(game).getProgress();

        QuestionAnswer answer = game.answerQuestion(asked.question().getCorrectIndex());

        assertTrue(answer.correct());
        assertEquals(from, answer.effect().fromProgress());
        assertEquals(from + QuestionEffect.stepsFor(asked.level()), redPiece(game).getProgress());
    }

    @Test
    void wrongAnswerMovesThePieceBackByTheLevelSteps() {
        Game game = gameAfterMovingOntoAQuestionSquare();
        AskedQuestion asked = game.getAskedQuestion();
        int from = redPiece(game).getProgress();
        int wrong = (asked.question().getCorrectIndex() + 1) % Question.OPTION_COUNT;

        QuestionAnswer answer = game.answerQuestion(wrong);

        assertFalse(answer.correct());
        assertEquals(wrong, answer.chosenIndex());
        assertEquals(from - QuestionEffect.stepsFor(asked.level()), redPiece(game).getProgress());
    }

    @Test
    void afterTheAnswerTheNextPlayerRolls() {
        Game game = gameAfterMovingOntoAQuestionSquare(4);
        game.answerQuestion(0);

        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertNull(game.getAskedQuestion());
        assertEquals("Omar", game.getCurrentPlayer().getName(), "the roll was 3, so the turn passed");
        assertEquals(4, game.roll().value());
    }

    @Test
    void afterASixOntoAQuestionSquareTheSamePlayerRollsAgainAfterAnswering() {
        Game game = game(Difficulty.MEDIUM, BOARD_SEED, bank(), 6, 2);
        Piece piece = redPiece(game);
        piece.moveTo(questionProgress(game.getBoard()) - 6);
        game.roll();
        game.move(piece);

        assertEquals(Game.Phase.WAITING_FOR_ANSWER, game.getPhase());
        game.answerQuestion(0);
        assertEquals("Dana", game.getCurrentPlayer().getName());
        assertEquals(2, game.roll().value());
    }

    @Test
    void landingOnAnotherSquareAsksNothing() {
        Game game = game(Difficulty.MEDIUM, BOARD_SEED, bank(), 1);
        Board board = game.getBoard();
        Piece piece = redPiece(game);
        int p = 3;
        while (board.getSquareAtProgress(PlayerColor.RED, p + 1) instanceof QuestionSquare) {
            p++;
        }
        piece.moveTo(p);

        game.roll();
        game.move(piece);

        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
        assertNull(game.getAskedQuestion());
    }

    @Test
    void aGameWithoutAQuestionBankAsksNothing() {
        Game game = game(Difficulty.MEDIUM, BOARD_SEED, null, 3);
        Piece piece = redPiece(game);
        piece.moveTo(questionProgress(game.getBoard()) - 3);

        game.roll();
        game.move(piece);

        assertTrue(piece.getSquare(game.getBoard()) instanceof QuestionSquare);
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
    }

    @Test
    void aGameStartedFromTheSetupScreenAsksQuestionsFromTheQuestionsFile() {
        // Game(GameConfig) is what the setup screen uses; it loads questions_Jellyfish.xlsx.
        Game game = new Game(config(Difficulty.MEDIUM));
        Random choices = new Random(5);
        for (int step = 0; step < 100_000 && !game.isOver(); step++) {
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> {
                    List<Piece> legal = game.getLegalMoves();
                    game.move(legal.get(choices.nextInt(legal.size())));
                }
                case WAITING_FOR_ANSWER -> {
                    Question question = game.getAskedQuestion().question();
                    assertEquals(game.getAskedQuestion().level(), question.getLevel());
                    return; // a question from the file was asked
                }
                // The game is not seeded, so Surprise event 2 (FR-S-04) may come before a question.
                case WAITING_FOR_SURPRISE_TARGET -> {
                    List<Piece> targets = game.getSurpriseTargets();
                    game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                }
                default -> fail("unexpected phase " + game.getPhase());
            }
        }
        fail("no question was asked in a whole Medium game");
    }

    @Test
    void anInvalidAnswerChangesNothing() {
        Game game = gameAfterMovingOntoAQuestionSquare();
        AskedQuestion asked = game.getAskedQuestion();
        int progress = redPiece(game).getProgress();

        assertThrows(IllegalArgumentException.class, () -> game.answerQuestion(4));
        assertThrows(IllegalArgumentException.class, () -> game.answerQuestion(-1));

        assertEquals(Game.Phase.WAITING_FOR_ANSWER, game.getPhase(), "QUAL-01");
        assertSame(asked, game.getAskedQuestion());
        assertEquals(progress, redPiece(game).getProgress());
    }

    @Test
    void answeringWithoutAQuestionIsRejected() {
        Game game = game(Difficulty.MEDIUM, BOARD_SEED, bank(), 3);

        assertThrows(IllegalStateException.class, () -> game.answerQuestion(0));
    }

    @Test
    void theEffectOfAnAnswerNeverAsksAnotherQuestion() {
        // Find a Hard board where a correct answer moves Red from one Question square onto
        // another one (FR-Q-09: the effect does not start a new event).
        for (long seed = 0; seed < 500; seed++) {
            Board board = BoardFactory.createBoard(Difficulty.HARD, new Random(seed));
            for (int p = 3; p + 3 <= board.getStepsToArrow(PlayerColor.RED); p++) {
                if (board.getSquareAtProgress(PlayerColor.RED, p) instanceof QuestionSquare q
                        && board.getSquareAtProgress(PlayerColor.RED,
                                p + QuestionEffect.stepsFor(q.getLevel())) instanceof QuestionSquare) {
                    Game game = game(Difficulty.HARD, seed, bank(), 3);
                    Piece piece = redPiece(game);
                    piece.moveTo(p - 3);
                    game.roll();
                    game.move(piece);
                    game.answerQuestion(game.getAskedQuestion().question().getCorrectIndex());

                    assertTrue(piece.getSquare(game.getBoard()) instanceof QuestionSquare,
                            "the effect ended on a second Question square");
                    assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());
                    assertNull(game.getAskedQuestion());
                    return;
                }
            }
        }
        fail("no board with two Question squares one effect apart");
    }

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void wholeGamesWithQuestionsEndWithACompleteRanking(Difficulty difficulty) {
        List<String> names = List.of("Dana", "Omar", "Lior", "Noa");
        List<PlayerColor> colors = List.of(PlayerColor.values());
        int questionsAsked = 0;
        for (int players = 2; players <= 4; players++) {
            for (long seed = 0; seed < 10; seed++) {
                GameConfig config = new GameConfig(difficulty,
                        names.subList(0, players), colors.subList(0, players));
                DiceSet dice = DiceFactory.forDifficulty(difficulty).createDice(new Random(seed));
                Game game = new Game(config, dice, new Random(seed), bank());
                Random choices = new Random(seed * 31 + 7);

                int steps = 0;
                while (!game.isOver()) {
                    if (++steps > 100_000) {
                        fail("game did not end: " + difficulty + ", " + players + " players, seed " + seed);
                    }
                    switch (game.getPhase()) {
                        case WAITING_FOR_ROLL -> game.roll();
                        case WAITING_FOR_MOVE -> {
                            List<Piece> legal = game.getLegalMoves();
                            game.move(legal.get(choices.nextInt(legal.size())));
                        }
                        case WAITING_FOR_ANSWER -> {
                            assertTrue(game.getAskedQuestion().piece().getSquare(game.getBoard())
                                    instanceof QuestionSquare);
                            game.answerQuestion(choices.nextInt(Question.OPTION_COUNT));
                            questionsAsked++;
                        }
                        case WAITING_FOR_SURPRISE_TARGET -> {                        // FR-S-04
                            List<Piece> targets = game.getSurpriseTargets();
                            game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                        }
                        default -> fail("unexpected phase " + game.getPhase());
                    }
                }
                assertTrue(game.getRanking().isComplete());
            }
        }
        assertTrue(questionsAsked > 0, "the simulated games asked questions");
    }

    @Test
    void listenersHearTheAnswerBeforeItsEffect() {
        Game game = gameAfterMovingOntoAQuestionSquare();
        AskedQuestion waiting = game.getAskedQuestion();
        int before = waiting.piece().getProgress();
        int wrong = (waiting.question().getCorrectIndex() + 1) % Question.OPTION_COUNT;
        List<String> heard = new java.util.ArrayList<>();
        game.addListener(new GameListener() {
            @Override
            public void questionAnswered(Game changed, AskedQuestion asked, int chosenIndex) {
                assertSame(waiting, asked);
                assertEquals(before, asked.piece().getProgress(), "the piece did not move yet");
                heard.add("answer " + chosenIndex);
            }

            @Override
            public void questionEffectApplied(Game changed, QuestionEffectResult result) {
                heard.add("effect");
            }
        });

        game.answerQuestion(wrong);

        assertEquals(List.of("answer " + wrong, "effect"), heard);
    }
}
