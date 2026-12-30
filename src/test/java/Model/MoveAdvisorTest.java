package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static Model.SmartComputerDecisionTest.behind;
import static Model.SmartComputerDecisionTest.easy;
import static Model.SmartComputerDecisionTest.green;
import static Model.SmartComputerDecisionTest.greenProgressAt;
import static Model.SmartComputerDecisionTest.medium;
import static Model.SmartComputerDecisionTest.open;
import static Model.SmartComputerDecisionTest.place;
import static Model.SmartComputerDecisionTest.red;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the Smart Move Advisor (bonus, Exercise 7): it recommends the smart computer's
 * move, explains it, warns about pieces in danger, respects the level and never changes the
 * game. Red (Dana) asks for the hint; Green (Omar) is the opponent.
 */
class MoveAdvisorTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");
    private final MoveAdvisor advisor = new MoveAdvisor();

    private MoveAdvice hint(Game game) {
        return advisor.advise(game).orElseThrow(() -> new AssertionError("no hint in phase " + game.getPhase()));
    }

    /**
     * Finds a route square for a red piece that stands still, with a green piece {@code behind}
     * squares behind it on green's own path (not one that turns off at green's Arrow first).
     */
    private static int redBesideGreen(Game game, int behindBy, int avoid) {
        return redBesideGreen(game, behindBy, avoid, 1, 1);
    }

    /** As above, for red piece {@code redNumber} and green piece {@code greenNumber}. */
    private static int redBesideGreen(Game game, int behindBy, int avoid, int redNumber, int greenNumber) {
        Board board = game.getBoard();
        for (int p = 1; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            Square at = board.getSquareAtProgress(PlayerColor.RED, p);
            int from = behind(board, at.getIndex(), behindBy);
            int g = from < 0 ? -1 : greenProgressAt(board, from);
            if (Math.abs(p - avoid) > 14 && open(board, at) && g >= 0
                    && g + behindBy <= board.getFinishProgress(PlayerColor.GREEN)
                    && board.getSquareAtProgress(PlayerColor.GREEN, g + behindBy) == at) {
                red(game, redNumber).moveTo(p);
                green(game, greenNumber).moveTo(g);
                return p;
            }
        }
        throw new AssertionError("no square found " + behindBy + " in front of a green piece");
    }

    @Test
    @DisplayName("MA-14 Leaving a threatened square is explained as an escape")
    void anEscapeIsExplained() {
        Game game = easy(5);
        place(game, 5, 7);            // green 2 behind the start, out of reach of the landing
        MoveAdvice advice = hint(game);
        assertSame(green(game, 0), advice.evaluation().reason(MoveEvaluation.Kind.ESCAPE).orElseThrow().other());
        assertEquals("Hint: move piece 1 - it escapes Omar.", MoveAdvisor.describe(game, advice));
        assertTrue(MoveAdvisor.details(game, advice).contains("Gets away from Omar's piece: +120"),
                MoveAdvisor.details(game, advice).toString());
    }

    @Test
    @DisplayName("MA-15 Two pieces in danger are named together in one warning")
    void twoPiecesInDangerAreNamedTogether() {
        Game game = easy(6);
        int first = redBesideGreen(game, 3, -100, 1, 1);
        redBesideGreen(game, 2, first, 2, 2);      // another square, another green piece
        game.roll();
        MoveAdvice advice = hint(game);
        assertTrue(advice.evaluation().has(MoveEvaluation.Kind.LEAVE_CASTLE), "a safe move out of the castle");
        assertEquals(2, advice.warnings().size(), advice.warnings().toString());
        String text = MoveAdvisor.describe(game, advice);
        int a = advice.warnings().get(0).piece().getNumber() + 1;
        int b = advice.warnings().get(1).piece().getNumber() + 1;
        assertTrue(text.endsWith(" Careful: pieces " + a + " and " + b + " are in danger."), text);
    }

    @Test
    @DisplayName("MA-01 There is no hint before the roll, and none for a missing game")
    void noHintBeforeTheRoll() {
        Game game = easy(4);
        assertEquals(Optional.empty(), advisor.advise(game));
        assertThrows(IllegalArgumentException.class, () -> advisor.advise(null));
    }

    @Test
    @DisplayName("MA-02 There is no hint when no piece may move (all in the castle and no 6)")
    void noHintWhenNoPieceMayMove() {
        Game game = easy(3);
        game.roll();
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase(), "the turn passed");
        assertEquals(Optional.empty(), advisor.advise(game));
    }

    @Test
    @DisplayName("MA-03 In thousands of game positions the hint is a legal move, the smart computer's"
            + " choice with its points, and asking for it changes nothing in the game")
    void theHintIsTheSmartMoveAndChangesNothing() {
        int hints = 0;
        for (Difficulty level : Difficulty.values()) {
            for (int seed = 0; seed < 3; seed++) {
                hints += playAndCheckEveryHint(level, 3, seed);
            }
        }
        assertTrue(hints > 1000, "only " + hints + " hints were checked");
    }

    private int playAndCheckEveryHint(Difficulty level, int players, long seed) {
        GameConfig config = new GameConfig(level, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players),
                Collections.nCopies(players, PlayerType.COMPUTER_EASY));
        Random random = new Random(seed);
        Game game = new Game(config, DiceFactory.forDifficulty(level).createDice(random), random,
                QuestionLoader.loadDefault(random));
        EasyComputer mover = new EasyComputer(new Random(seed + 99));   // varied, not always the smart move
        SmartComputer smart = new SmartComputer(new Random(1));
        int hints = 0;
        for (int steps = 0; !game.isOver() && steps < 40_000; steps++) {
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> {
                    String where = level + ", seed " + seed + ", step " + steps;
                    String before = snapshot(game);
                    MoveAdvice advice = hint(game);
                    assertEquals(before, snapshot(game), "the hint changed the game: " + where);
                    assertTrue(game.getLegalMoves().contains(advice.piece()), where);
                    assertSame(smart.choosePiece(game), advice.piece(), where);
                    assertEquals(smart.score(game, advice.piece()), advice.evaluation().total(), where);
                    assertEquals(game.getLegalMoves().size(), advice.choices(), where);
                    assertSame(game.getCurrentPlayer(), advice.player(), where);
                    String text = MoveAdvisor.describe(game, advice);
                    assertTrue(text.startsWith("Hint: move piece " + (advice.piece().getNumber() + 1) + " - "), text);
                    assertTrue(text.length() <= 110, "too long for the message line (" + text.length() + "): " + text);
                    hints++;
                    game.move(mover.choosePiece(game));
                }
                case WAITING_FOR_ANSWER -> game.answerQuestion(mover.chooseAnswer(game.getAskedQuestion().question()));
                case WAITING_FOR_SURPRISE_TARGET -> game.chooseSurpriseTarget(mover.chooseSurpriseTarget(game));
                default -> throw new AssertionError("unexpected phase " + game.getPhase());
            }
        }
        return hints;
    }

    /** @return everything in the game that a hint must not change */
    private static String snapshot(Game game) {
        StringBuilder s = new StringBuilder(game.getPhase() + " " + game.getCurrentPlayer().getName()
                + " roll " + game.getLastRoll() + " legal " + game.getLegalMoves() + " blocks "
                + game.getDoubleBlocks().size() + " ranked " + game.getRanking().getFinishOrder());
        for (Player player : game.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                s.append(' ').append(piece.getProgress());
            }
        }
        return s.toString();
    }

    @Test
    @DisplayName("MA-04 A capture is recommended and explained with the captured player's name")
    void aCaptureIsExplained() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        Piece victim = green(game, 0);
        victim.moveTo(greenProgressAt(board, board.getSquareAtProgress(PlayerColor.RED, p + 4).getIndex()));
        red(game, 1).moveTo(p + 20 <= 45 ? p + 20 : 2);   // a second piece that may move, without a capture

        MoveAdvice advice = hint(game);
        assertSame(red(game, 0), advice.piece());
        assertSame(victim, advice.evaluation().reason(MoveEvaluation.Kind.CAPTURE).orElseThrow().other());
        assertTrue(MoveAdvisor.describe(game, advice).contains("it captures Omar's piece"),
                MoveAdvisor.describe(game, advice));
    }

    @Test
    @DisplayName("MA-05 Another piece within an opponent's reach is named in a warning")
    void aPieceInDangerIsWarnedAbout() {
        Game game = easy(4);
        int p = place(game, 4, 0);
        redBesideGreen(game, 3, p);

        MoveAdvice advice = hint(game);
        Piece warned = advice.piece() == red(game, 0) ? red(game, 1) : red(game, 0);
        assertEquals(1, advice.warnings().size(), advice.warnings().toString());
        assertSame(warned, advice.warnings().get(0).piece());
        assertSame(green(game, 1), advice.warnings().get(0).threat());
        assertFalse(advice.warnings().stream().anyMatch(w -> w.piece() == advice.piece()),
                "the recommended piece is not warned about: its danger is in the reasons");
        assertTrue(MoveAdvisor.describe(game, advice).contains("Careful: Omar can capture piece "
                + (warned.getNumber() + 1) + "."), MoveAdvisor.describe(game, advice));
    }

    @Test
    @DisplayName("MA-06 A piece on a protected square or in the castle is never in danger")
    void protectedPiecesAreNotWarnedAbout() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        for (int q = 1; q <= board.getStepsToArrow(PlayerColor.RED); q++) {
            Square square = board.getSquareAtProgress(PlayerColor.RED, q);
            int from = behind(board, square.getIndex(), 2);
            int g = from < 0 ? -1 : greenProgressAt(board, from);
            if (square.isProtected() && Math.abs(q - p) > 10 && g >= 0) {
                red(game, 1).moveTo(q);
                green(game, 1).moveTo(g);          // 2 behind, but the square is protected
                assertTrue(hint(game).warnings().isEmpty(), hint(game).warnings().toString());
                return;
            }
        }
        throw new AssertionError("no protected square found");
    }

    @Test
    @DisplayName("MA-07 The warning follows the level: 10 squares is out of reach on Easy, within reach on Medium")
    void theWarningFollowsTheLevel() {
        Game easyGame = easy(4);
        int p = place(easyGame, 4, 0);
        redBesideGreen(easyGame, 10, p);
        assertTrue(hint(easyGame).warnings().isEmpty(), "on Easy one roll moves at most 6 squares");

        Game mediumGame = medium(2, 3);       // 2 x (3 - 1) = 4 steps
        int q = place(mediumGame, 4, 0);
        redBesideGreen(mediumGame, 10, q);
        assertEquals(1, hint(mediumGame).warnings().size(), "on Medium one roll moves up to 12 squares");
    }

    @Test
    @DisplayName("MA-08 A threat that the recommended move captures is no warning")
    void aCapturedThreatIsNoWarning() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        int land = board.getSquareAtProgress(PlayerColor.RED, p + 4).getIndex();
        Piece threat = green(game, 0);
        threat.moveTo(greenProgressAt(board, land));   // the move captures it
        int at = -1;
        for (int q = p + 5; q <= p + 9 && q <= board.getStepsToArrow(PlayerColor.RED); q++) {
            if (open(board, board.getSquareAtProgress(PlayerColor.RED, q))) {
                at = q;                                // 1 to 5 squares in front of the threat
                break;
            }
        }
        assertTrue(at > 0, "no open square in front of the green piece");
        red(game, 1).moveTo(at);

        MoveAdvice advice = hint(game);
        assertSame(red(game, 0), advice.piece(), "capturing is worth the most");
        assertTrue(advice.warnings().isEmpty(), "the threat is captured: " + advice.warnings());
    }

    @Test
    @DisplayName("MA-09 With one piece that may move the hint says it is the only one")
    void theOnlyMoveIsSaidToBeTheOnlyOne() {
        Game game = easy(4);
        place(game, 4, 0);
        MoveAdvice advice = hint(game);
        assertEquals(1, advice.choices());
        assertEquals("Hint: move piece 1 - it is the only piece that can move.", MoveAdvisor.describe(game, advice));
    }

    @Test
    @DisplayName("MA-10 A recommended move into danger says who could reach it")
    void aDangerousBestMoveSaysWhoCouldReachIt() {
        Game game = easy(4);
        place(game, 4, 2);
        MoveAdvice advice = hint(game);
        assertTrue(advice.evaluation().has(MoveEvaluation.Kind.DANGER));
        assertTrue(MoveAdvisor.describe(game, advice).endsWith("Omar could reach it there."),
                MoveAdvisor.describe(game, advice));
    }

    @Test
    @DisplayName("MA-11 Finishing, leaving the castle and safe squares are explained")
    void theStrongReasonsAreExplained() {
        Game finish = easy(3);
        red(finish, 0).moveTo(finish.getBoard().getFinishProgress(PlayerColor.RED) - 3);
        finish.roll();
        assertTrue(MoveAdvisor.describe(finish, hint(finish)).contains("it reaches home"));

        Game out = easy(6);
        out.roll();
        String text = MoveAdvisor.describe(out, hint(out));
        assertEquals("Hint: move piece 1 - it comes out of the castle and lands on a safe square.", text);
        assertEquals(List.of("Comes out of the castle: +300", "Ends on a safe square: +150",
                "Total: 450 points, the best of 4 moves"), MoveAdvisor.details(out, hint(out)),
                "no line for the 0 steps of a piece on its Start square");
    }

    @Test
    @DisplayName("MA-12 The details list every part of the points, the total and the warnings")
    void theDetailsListEveryPart() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        green(game, 0).moveTo(greenProgressAt(board, board.getSquareAtProgress(PlayerColor.RED, p + 4).getIndex()));
        assertEquals(List.of(
                "Progress: " + (p + 4) + " steps from Start: +" + (p + 4),
                "Captures Omar's piece: +500",
                "Total: " + (p + 4 + 500) + " points, the best of 1 move"),
                MoveAdvisor.details(game, hint(game)));

        Game warned = easy(4);
        int q = place(warned, 4, 0);
        redBesideGreen(warned, 3, q);
        MoveAdvice advice = hint(warned);
        List<String> lines = MoveAdvisor.details(warned, advice);
        assertEquals(advice.evaluation().reasons().size() + 1 + advice.warnings().size(), lines.size(), lines.toString());
        assertEquals("Careful: piece " + (advice.warnings().get(0).piece().getNumber() + 1)
                + " can be captured by Omar's piece", lines.get(lines.size() - 1));
    }

    @Test
    @DisplayName("MA-13 A hint needs a player, a move and at least one piece that may move")
    void aHintIsComplete() {
        Game game = easy(6);
        game.roll();
        MoveAdvice advice = hint(game);
        assertThrows(IllegalArgumentException.class, () -> new MoveAdvice(null, advice.evaluation(), List.of(), 1));
        assertThrows(IllegalArgumentException.class, () -> new MoveAdvice(advice.player(), null, List.of(), 1));
        assertThrows(IllegalArgumentException.class, () -> new MoveAdvice(advice.player(), advice.evaluation(), List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> new MoveAdvice.Warning(red(game, 0), null));
        assertThrows(IllegalArgumentException.class,
                () -> new MoveAdvice(advice.player(), advice.evaluation(), List.of(), 1, null, Optional.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new MoveAdvice(advice.player(), advice.evaluation(), List.of(), 1, Optional.empty(), null));
        assertThrows(IllegalArgumentException.class, () -> new MoveEvaluation(null, 0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new MoveEvaluation.Reason(null, 0, null));
    }
}
