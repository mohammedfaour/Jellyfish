package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the computer players (bonus): the two strategies choose only legal moves, the
 * smart one follows its rules, whole games between computers always end, and the smart
 * computer wins clearly more often than the easy one.
 */
class ComputerPlayerTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");
    private static final List<String> ANSWERS = List.of("A", "B", "C", "D");

    /** A 2-player Easy game (Red, then Green) whose regular die gives the scripted rolls. */
    private static Game easyGame(int... rolls) {
        GameConfig config = new GameConfig(Difficulty.EASY, NAMES.subList(0, 2),
                List.of(PlayerColor.RED, PlayerColor.GREEN));
        return new Game(config, new DiceSet(new ScriptedDie(rolls), null), new Random(2026));
    }

    private static Piece piece(Game game, int player, int number) {
        return game.getPlayers().get(player).getPieces().get(number);
    }

    @Test
    @DisplayName("CP-01 Each computer level gets its own strategy; a person gets none")
    void eachLevelHasItsStrategy() {
        assertTrue(ComputerStrategy.forType(PlayerType.COMPUTER_EASY, new Random(1)) instanceof EasyComputer);
        assertTrue(ComputerStrategy.forType(PlayerType.COMPUTER_SMART, new Random(1)) instanceof SmartComputer);
        assertThrows(IllegalArgumentException.class,
                () -> ComputerStrategy.forType(PlayerType.HUMAN, new Random(1)));
        assertThrows(IllegalArgumentException.class, () -> ComputerStrategy.forType(null, new Random(1)));
    }

    @Test
    @DisplayName("CP-02 The chance of a right answer is kept, and a wrong answer is never the right one")
    void answersFollowTheirChance() {
        Question question = new Question("Q?", ANSWERS, 2, QuestionLevel.MEDIUM);
        Random random = new Random(7);
        for (int i = 0; i < 200; i++) {
            assertEquals(2, ComputerStrategy.answerWithChance(question, 1.0, random));
            int wrong = ComputerStrategy.answerWithChance(question, 0.0, random);
            assertNotEquals(2, wrong);
            assertTrue(wrong >= 0 && wrong <= 3, "an option of the question: " + wrong);
        }
        int right = 0;
        SmartComputer smart = new SmartComputer(new Random(3));
        for (int i = 0; i < 1000; i++) {
            if (smart.chooseAnswer(question) == 2) {
                right++;
            }
        }
        assertTrue(right > 740 && right < 860, "about 80% right, was " + right / 10.0 + "%");
    }

    @Test
    @DisplayName("CP-03 The easy computer always chooses one of the legal moves")
    void theEasyComputerChoosesALegalMove() {
        Game game = easyGame(6);
        piece(game, 0, 1).moveTo(12);
        game.roll();
        EasyComputer easy = new EasyComputer(new Random(5));
        for (int i = 0; i < 50; i++) {
            assertTrue(game.getLegalMoves().contains(easy.choosePiece(game)));
        }
    }

    @Test
    @DisplayName("CP-04 The smart computer brings a piece home when it can")
    void theSmartComputerFinishes() {
        Game game = easyGame(3);
        Piece nearHome = piece(game, 0, 0);
        nearHome.moveTo(game.getBoard().getFinishProgress(PlayerColor.RED) - 3);
        piece(game, 0, 1).moveTo(10);
        game.roll();

        assertSame(nearHome, new SmartComputer(new Random(1)).choosePiece(game));
    }

    @Test
    @DisplayName("CP-05 The smart computer brings a piece out of the castle on a 6")
    void theSmartComputerLeavesTheCastle() {
        Game game = easyGame(6);
        piece(game, 0, 1).moveTo(30);
        game.roll();

        assertTrue(new SmartComputer(new Random(1)).choosePiece(game).isInCastle());
    }

    @Test
    @DisplayName("CP-06 The smart computer captures a lone opponent's piece when it can")
    void theSmartComputerCaptures() {
        for (int start = 1; start <= 8; start++) {
            Game game = easyGame(4);
            Board board = game.getBoard();
            Square target = board.getSquareAtProgress(PlayerColor.RED, start + 4);
            if (target.isProtected()) {
                continue; // no capture on a protected square: try the next position
            }
            Piece attacker = piece(game, 0, 0);
            attacker.moveTo(start);
            piece(game, 0, 1).moveTo(20);
            Piece victim = piece(game, 1, 0);
            victim.moveTo(greenProgressOf(board, target));
            game.roll();

            assertSame(attacker, new SmartComputer(new Random(1)).choosePiece(game));
            MoveResult move = game.move(attacker);
            assertTrue(move.captured().contains(victim), "the move captured the green piece");
            return;
        }
        throw new AssertionError("no unprotected square found for the test");
    }

    @Test
    @DisplayName("CP-07 Whole games between computers always end with a complete ranking")
    void wholeComputerGamesEnd() {
        for (Difficulty level : Difficulty.values()) {
            for (int seed = 0; seed < 6; seed++) {
                List<PlayerType> types = List.of(PlayerType.COMPUTER_SMART, PlayerType.COMPUTER_EASY,
                        PlayerType.COMPUTER_SMART, PlayerType.COMPUTER_EASY);
                Game game = play(level, 4, types, seed);
                assertTrue(game.getRanking().isComplete(), level + ", seed " + seed);
                assertEquals(4, game.getRanking().getStandings().size());
            }
        }
    }

    @Test
    @DisplayName("CP-08 The smart computer wins clearly more often than the easy computer")
    void theSmartComputerWinsMoreOften() {
        int smartWins = 0;
        int games = 40;
        for (int seed = 0; seed < games; seed++) {
            // take turns starting, so the first move is not an advantage for one side
            boolean smartFirst = seed % 2 == 0;
            List<PlayerType> types = smartFirst
                    ? List.of(PlayerType.COMPUTER_SMART, PlayerType.COMPUTER_EASY)
                    : List.of(PlayerType.COMPUTER_EASY, PlayerType.COMPUTER_SMART);
            Game game = play(Difficulty.EASY, 2, types, seed);
            int smartIndex = smartFirst ? 0 : 1;
            if (game.getWinner() == game.getPlayers().get(smartIndex)) {
                smartWins++;
            }
        }
        assertTrue(smartWins >= games * 0.65, "the smart computer won " + smartWins + " of " + games);
    }

    @Test
    @DisplayName("CP-09 A setup keeps who plays for each player; without types everyone is a person")
    void theSetupKeepsThePlayerTypes() {
        List<PlayerColor> colors = List.of(PlayerColor.BLUE, PlayerColor.RED);
        GameConfig mixed = new GameConfig(Difficulty.EASY, NAMES.subList(0, 2), colors,
                List.of(PlayerType.HUMAN, PlayerType.COMPUTER_SMART));
        assertEquals(PlayerType.COMPUTER_SMART, mixed.getPlayerType(PlayerColor.RED));
        assertEquals(PlayerType.HUMAN, mixed.getPlayerType(PlayerColor.BLUE));

        GameConfig people = new GameConfig(Difficulty.EASY, NAMES.subList(0, 2), colors);
        assertEquals(List.of(PlayerType.HUMAN, PlayerType.HUMAN), people.getPlayerTypes());

        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Difficulty.EASY,
                NAMES.subList(0, 2), colors, List.of(PlayerType.HUMAN)));
        assertThrows(IllegalArgumentException.class, () -> people.getPlayerType(PlayerColor.GREEN));
    }

    // ------------------------------------------------------------------ helpers

    /** Plays a whole game in which the computer plays for every player, as the controller does. */
    private static Game play(Difficulty level, int players, List<PlayerType> types, long seed) {
        GameConfig config = new GameConfig(level, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players), types);
        Random random = new Random(seed);
        Game game = new Game(config, DiceFactory.forDifficulty(level).createDice(random), random,
                QuestionLoader.loadDefault(random));
        java.util.Map<Player, ComputerStrategy> computers = new java.util.HashMap<>();
        Random choices = new Random(seed * 31 + 7);
        for (Player player : game.getPlayers()) {
            computers.put(player, ComputerStrategy.forType(config.getPlayerType(player.getColor()), choices));
        }
        int steps = 0;
        while (!game.isOver()) {
            if (++steps > 40_000) {
                throw new AssertionError("game did not end: " + level + ", seed " + seed);
            }
            ComputerStrategy computer = computers.get(game.getCurrentPlayer());
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> game.move(computer.choosePiece(game));
                case WAITING_FOR_ANSWER -> game.answerQuestion(
                        computers.get(game.getAskedQuestion().player())
                                .chooseAnswer(game.getAskedQuestion().question()));
                case WAITING_FOR_SURPRISE_TARGET -> game.chooseSurpriseTarget(computer.chooseSurpriseTarget(game));
                default -> throw new AssertionError("unexpected phase " + game.getPhase());
            }
        }
        return game;
    }

    /** @return the progress at which a green piece stands on the given route square */
    private static int greenProgressOf(Board board, Square square) {
        for (int progress = 0; progress <= board.getStepsToArrow(PlayerColor.GREEN); progress++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, progress) == square) {
                return progress;
            }
        }
        throw new AssertionError("green never passes " + square);
    }
}
