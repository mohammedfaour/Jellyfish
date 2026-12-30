package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static Model.SmartComputerDecisionTest.easy;
import static Model.SmartComputerDecisionTest.green;
import static Model.SmartComputerDecisionTest.medium;
import static Model.SmartComputerDecisionTest.open;
import static Model.SmartComputerDecisionTest.place;
import static Model.SmartComputerDecisionTest.red;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Smart Move Advisor's danger warnings follow the real capture rules (review of PR #51 by
 * M. Faour): an opponent piece must be able to capture the piece with one possible roll of the
 * level's dice, in the position after the recommended move. Double Blocks, the values the dice
 * can show and Arrow squares all count. The smart computer's own points stay as they were.
 * Red (Dana) asks for the hint; Green (Omar) is the opponent.
 */
class MoveAdvisorThreatTest {

    private final MoveAdvisor advisor = new MoveAdvisor();

    private MoveAdvice hint(Game game) {
        return advisor.advise(game).orElseThrow(() -> new AssertionError("no hint in phase " + game.getPhase()));
    }

    /**
     * Finds a red progress (from {@code from} on) on an open ring square, with a green
     * progress {@code distance} steps behind it on green's own path. Moves nothing.
     *
     * @return {red progress, green progress}
     */
    private static int[] spot(Board board, int distance, int from) {
        int ring = Math.min(board.getStepsToArrow(PlayerColor.RED), 50);
        for (int p = from; p <= ring; p++) {
            Square at = board.getSquareAtProgress(PlayerColor.RED, p);
            if (!open(board, at)) {
                continue;
            }
            for (int g = 1; g + distance <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
                if (board.getSquareAtProgress(PlayerColor.GREEN, g + distance) == at
                        && board.getSquareAtProgress(PlayerColor.GREEN, g).getIndex() != 0) {   // not on red's Start
                    return new int[] {p, g};
                }
            }
        }
        throw new AssertionError("no red square " + distance + " steps in front of green from " + from);
    }

    /** @return the red progress of a square on red's path, or -1 */
    private static int redProgressAt(Board board, Square square) {
        for (int p = 0; p <= board.getStepsToArrow(PlayerColor.RED); p++) {
            if (board.getSquareAtProgress(PlayerColor.RED, p) == square) {
                return p;
            }
        }
        return -1;
    }

    /** Rolls a 6 for red: piece 1 comes out of the castle, which is the recommended move. */
    private MoveAdvice castleExit(Game game) {
        game.roll();
        MoveAdvice advice = hint(game);
        assertSame(red(game, 0), advice.piece(), "coming out of the castle is worth the most");
        return advice;
    }

    @Test
    @DisplayName("MA-16 Pieces in a Double Block are not in danger: Omar may not land on the block")
    void aDoubleBlockIsNotInDanger() {
        Game game = easy(6);
        int[] s = spot(game.getBoard(), 3, 8);
        red(game, 1).moveTo(s[0]);
        red(game, 2).moveTo(s[0]);                       // a Double Block
        green(game, 1).moveTo(s[1]);                     // 3 behind, a roll of 3 would land there
        MoveAdvice advice = castleExit(game);
        assertEquals(List.of(), advice.warnings());
        assertFalse(MoveAdvisor.describe(game, advice).contains("Careful"), MoveAdvisor.describe(game, advice));

        Game single = easy(6);                           // the same place without the block: in danger
        red(single, 1).moveTo(s[0]);
        green(single, 1).moveTo(s[1]);
        assertEquals(List.of(new MoveAdvice.Warning(red(single, 1), green(single, 1))), castleExit(single).warnings());
    }

    @Test
    @DisplayName("MA-17 On Medium a distance the dice cannot make (7, 9, 11) is no danger; 1-6, 8, 10 and 12 are")
    void onlyDistancesTheDiceCanMakeAreDangerous() {
        // Medium moves regular x (Boost - 1): 1-6 with Boost 2, 2-12 in steps of 2 with Boost 3.
        List<Integer> dangerous = new ArrayList<>();
        for (int distance = 1; distance <= SmartComputer.reach(Difficulty.MEDIUM); distance++) {
            Game game = medium(6, 1);                    // 6 x 0: only a castle exit is legal
            int[] s = spot(game.getBoard(), distance, 8);
            red(game, 1).moveTo(s[0]);
            green(game, 1).moveTo(s[1]);
            MoveAdvice advice = castleExit(game);
            if (!advice.warnings().isEmpty()) {
                assertSame(green(game, 1), advice.warnings().get(0).threat());
                dangerous.add(distance);
            }
        }
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 8, 10, 12), dangerous);
    }

    @Test
    @DisplayName("MA-18 Omar's piece on his Arrow square turns into his home path: a red piece just after it is safe")
    void anOpponentThatTurnsOffAtItsArrowIsNoDanger() {
        Game game = easy(6);
        Board board = game.getBoard();
        int arrow = board.getStepsToArrow(PlayerColor.GREEN);
        Square greenArrow = board.getSquareAtProgress(PlayerColor.GREEN, arrow);
        int index = greenArrow.getIndex();
        int found = 0;
        for (int d = 1; d <= 6; d++) {
            index = board.nextRouteIndex(index);         // within 6 squares along the ring
            Square square = board.getRouteSquare(index);
            if (!open(board, square)) {
                continue;
            }
            Game g = easy(6);
            red(g, 1).moveTo(redProgressAt(board, square));
            green(g, 1).moveTo(arrow);
            assertEquals(List.of(), castleExit(g).warnings(), d + " squares after the Arrow");
            found++;
        }
        assertTrue(found > 0, "no open square after green's Arrow");
    }

    @Test
    @DisplayName("MA-19 A Double Block between Omar's piece and the red piece stops the capture")
    void aBlockOnTheWayStopsTheCapture() {
        Game game = easy(6);
        Board board = game.getBoard();
        int[] s = spot(board, 4, 8);
        Square between = board.getSquareAtProgress(PlayerColor.GREEN, s[1] + 2);
        red(game, 1).moveTo(s[0]);
        green(game, 1).moveTo(s[1]);                     // 4 behind
        red(game, 2).moveTo(redProgressAt(board, between));
        red(game, 3).moveTo(redProgressAt(board, between));   // a red Double Block 2 squares in front of green
        assertEquals(List.of(), castleExit(game).warnings());
    }

    @Test
    @DisplayName("MA-20 A recommended move that breaks a Double Block warns about the piece left alone")
    void breakingADoubleBlockExposesThePieceLeftBehind() {
        Game game = easy(5);                             // lands 7 in front of Omar: out of his reach
        Board board = game.getBoard();
        int[] s = spot(board, 2, 8);
        while (!open(board, board.getSquareAtProgress(PlayerColor.RED, s[0] + 5))) {
            s = spot(board, 2, s[0] + 1);
        }
        Square land = board.getSquareAtProgress(PlayerColor.RED, s[0] + 5);
        int victim = -1;
        for (int g = 0; g <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, g) == land) {
                victim = g;
            }
        }
        red(game, 1).moveTo(s[0]);
        red(game, 2).moveTo(s[0]);                       // a Double Block: safe now
        green(game, 1).moveTo(s[1]);                     // 2 behind the block
        green(game, 0).moveTo(victim);                   // the block's pieces can capture it
        game.roll();
        assertTrue(CaptureThreats.now(game).threatTo(red(game, 2)).isEmpty(), "safe in the block");

        MoveAdvice advice = hint(game);
        assertSame(red(game, 1), advice.piece(), "the capture breaks the block");
        assertEquals(List.of(new MoveAdvice.Warning(red(game, 2), green(game, 1))), advice.warnings());
        assertTrue(MoveAdvisor.describe(game, advice).endsWith("Careful: Omar can capture piece 3."),
                MoveAdvisor.describe(game, advice));
    }

    @Test
    @DisplayName("MA-21 A real threat is warned about, with the player and the piece")
    void aRealThreatIsWarnedAbout() {
        Game game = easy(6);
        int[] s = spot(game.getBoard(), 5, 8);
        red(game, 1).moveTo(s[0]);
        green(game, 1).moveTo(s[1]);
        MoveAdvice advice = castleExit(game);
        assertEquals(List.of(new MoveAdvice.Warning(red(game, 1), green(game, 1))), advice.warnings());
        assertEquals("Hint: move piece 1 - it comes out of the castle. Careful: Omar can capture piece 2.",
                MoveAdvisor.describe(game, advice));
        assertEquals("Careful: piece 2 can be captured by Omar's piece",
                MoveAdvisor.details(game, advice).get(MoveAdvisor.details(game, advice).size() - 1));
    }

    @Test
    @DisplayName("MA-22 A landing square that Omar can really reach is named in the message and the details")
    void aRealDangerWhereThePieceLandsIsNamed() {
        Game game = easy(4);
        place(game, 4, 2);                               // Omar's piece 2 behind the landing square
        MoveAdvice advice = hint(game);
        assertEquals(Optional.of(green(game, 0)), advice.landingThreat());
        assertTrue(MoveAdvisor.describe(game, advice).endsWith(" Omar could reach it there."),
                MoveAdvisor.describe(game, advice));
        assertTrue(MoveAdvisor.details(game, advice).contains("Omar's piece could capture it there: -250"),
                MoveAdvisor.details(game, advice).toString());
    }

    @Test
    @DisplayName("MA-23 The smart computer's distance estimate keeps its points but is called an estimate"
            + " when Omar cannot really capture")
    void anEstimateWithoutARealThreatIsCalledAnEstimate() {
        Game game = medium(2, 3);                        // 2 x (3 - 1) = 4 steps
        place(game, 4, 11);                              // Omar 11 behind the landing, 7 behind the start
        MoveAdvice advice = hint(game);
        SmartComputer smart = new SmartComputer(new Random(1));
        assertEquals(smart.score(game, advice.piece()), advice.evaluation().total(), "the points are unchanged");
        assertEquals(-250, advice.evaluation().reason(MoveEvaluation.Kind.DANGER).orElseThrow().points());
        assertEquals(120, advice.evaluation().reason(MoveEvaluation.Kind.ESCAPE).orElseThrow().points());
        assertEquals(Optional.empty(), advice.landingThreat(), "11 steps: not 1-6 or an even number up to 12");
        assertEquals(Optional.empty(), advice.currentThreat(), "7 steps: not possible either");

        assertEquals("Hint: move piece 1 - it is the only piece that can move.", MoveAdvisor.describe(game, advice));
        List<String> lines = MoveAdvisor.details(game, advice);
        assertTrue(lines.contains("Estimate: ends near Omar's piece, which cannot capture it there: -250"), lines.toString());
        assertTrue(lines.contains("Estimate: moves away from Omar's piece, which could not capture it: +120"), lines.toString());
    }

    @Test
    @DisplayName("MA-24 On Medium Omar's piece follows his Arrow onto the inner ring: a red piece there is in danger")
    void anOpponentThatTurnsInwardsIsADanger() {
        Game game = medium(6, 1);
        Board board = game.getBoard();
        int arrow = 0;                                   // green's Arrow on the outer ring (52-115)
        while (board.getSquareAtProgress(PlayerColor.GREEN, arrow + 1).getIndex()
                == board.nextRouteIndex(board.getSquareAtProgress(PlayerColor.GREEN, arrow).getIndex())) {
            arrow++;
        }
        assertTrue(board.getSquareAtProgress(PlayerColor.GREEN, arrow).getIndex() >= 52
                && board.getSquareAtProgress(PlayerColor.GREEN, arrow + 1).getIndex() < 52, "green turns inwards here");
        for (int d = 1; d <= 6; d++) {
            Square square = board.getSquareAtProgress(PlayerColor.GREEN, arrow + d);
            int p = redProgressAt(board, square);
            if (open(board, square) && p > 0) {
                red(game, 1).moveTo(p);
                green(game, 1).moveTo(arrow);
                assertEquals(List.of(new MoveAdvice.Warning(red(game, 1), green(game, 1))), castleExit(game).warnings(),
                        d + " squares after green's Arrow, on the inner ring");
                return;
            }
        }
        throw new AssertionError("no open inner square after green's Arrow");
    }

    @Test
    @DisplayName("MA-25 The piece the recommended move captures is no longer a threat")
    void aCapturedPieceIsNoLongerAThreat() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        Square land = board.getSquareAtProgress(PlayerColor.RED, p + 4);
        int victim = -1;
        for (int g = 0; g <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, g) == land) {
                victim = g;
            }
        }
        green(game, 0).moveTo(victim);
        for (int q = p + 5; q <= p + 10; q++) {          // red piece 2 a few squares in front of it
            Square at = board.getSquareAtProgress(PlayerColor.RED, q);
            if (open(board, at) && board.getSquareAtProgress(PlayerColor.GREEN, victim + q - p - 4) == at) {
                red(game, 1).moveTo(q);
                break;
            }
        }
        assertEquals(Optional.of(green(game, 0)), CaptureThreats.now(game).threatTo(red(game, 1)), "in danger now");
        MoveAdvice advice = hint(game);
        assertSame(green(game, 0), advice.evaluation().reason(MoveEvaluation.Kind.CAPTURE).orElseThrow().other());
        assertEquals(List.of(), advice.warnings(), "after the capture Omar's piece is in its castle");
    }

    @Test
    @DisplayName("MA-26 Working out the threats changes nothing: pieces, turn, dice, strategy and listeners")
    void theThreatsChangeNothingInTheGame() {
        Game game = easy(3);                             // the die has one roll: another roll would fail
        Board board = game.getBoard();
        int[] s = spot(board, 2, 8);
        Square land = board.getSquareAtProgress(PlayerColor.RED, s[0] + 3);
        for (int g = 0; g <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, g) == land) {
                green(game, 0).moveTo(g);
            }
        }
        red(game, 1).moveTo(s[0]);
        red(game, 2).moveTo(s[0]);
        green(game, 1).moveTo(s[1]);
        game.roll();
        List<String> events = new ArrayList<>();
        game.addListener(new GameListener() {
            @Override
            public void diceRolled(Game g, RollResult roll) {
                events.add("roll");
            }

            @Override
            public void pieceMoved(Game g, Player mover, MoveResult result) {
                events.add("move");
            }
        });
        String before = state(game);
        MovementStrategy strategy = game.getMovementStrategy();
        for (int i = 0; i < 3; i++) {
            MoveAdvice advice = hint(game);
            MoveAdvisor.describe(game, advice);
            MoveAdvisor.details(game, advice);
        }
        assertEquals(before, state(game));
        assertSame(strategy, game.getMovementStrategy());
        assertEquals(List.of(), events, "no listener was told anything");
        game.move(red(game, 1));                         // the real move still works as before
        assertTrue(red(game, 1).getProgress() == s[0] + 3 && green(game, 0).isInCastle());
    }

    @Test
    @DisplayName("MA-27 During the special roll of Surprise event 6 the opponents still roll their normal dice")
    void theSpecialRollDoesNotChangeTheOpponentsDice() {
        // A Medium board with the regular die only (as in SurpriseGameTest): Omar moves 1-6 squares;
        // only the special roll moves with the multiplier.
        Game game = new Game(new GameConfig(Difficulty.MEDIUM, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN)), new DiceSet(new ScriptedDie(3, 2), null), new Random(2026));
        game.setSurpriseDeck(new SurpriseDeck(() -> 95));          // event 6, the special roll
        game.setSpecialRollDie(new ScriptedDie(4));                // 2 x (4 - 1) = 6 steps
        Board board = game.getBoard();
        int surprise = -1;
        for (int p = 8; p <= board.getStepsToArrow(PlayerColor.RED) && surprise < 0; p++) {
            if (board.getSquareAtProgress(PlayerColor.RED, p).getType() == SquareType.SURPRISE) {
                surprise = p;
            }
        }
        assertTrue(surprise > 0, "no Surprise square");
        red(game, 0).moveTo(surprise - 3);
        int[] s = spot(board, 8, surprise + 10);
        red(game, 1).moveTo(s[0]);
        green(game, 1).moveTo(s[1]);                               // 8 behind: only a multiplier makes 8
        game.roll();
        game.move(red(game, 0));                                    // onto the Surprise square
        assertTrue(game.isSpecialRollPending());
        game.roll();
        assertTrue(game.isSpecialMovePending(), "the special move is awaited");

        assertEquals(Optional.empty(), CaptureThreats.afterMove(game, red(game, 0)).threatTo(red(game, 1)));
        assertInstanceOf(MultiplierMovement.class, game.getMovementStrategy(), "the game's strategy is untouched");
    }

    @Test
    @DisplayName("MA-28 A piece of Omar's that could only enter onto his protected Start square is put back in its castle")
    void anOpponentThatOnlyEntersStaysInItsCastle() {
        Game game = easy(6);
        Board board = game.getBoard();
        Square greenStart = board.getSquareAtProgress(PlayerColor.GREEN, 0);
        int start = redProgressAt(board, greenStart);
        int ahead = start + 1;
        while (!open(board, board.getSquareAtProgress(PlayerColor.RED, ahead))) {
            ahead++;
        }
        red(game, 1).moveTo(start);                                 // on Omar's Start: protected
        red(game, 2).moveTo(ahead);                                 // a few squares after it
        MoveAdvice advice = castleExit(game);                       // all of Omar's pieces in the castle
        assertEquals(List.of(), advice.warnings(), "a piece in the castle only comes out onto its Start square");
    }

    @Test
    @DisplayName("MA-29 Omar's piece that lands on a protected square without capturing is put back where it stood")
    void anOpponentLandingOnAProtectedSquareIsPutBack() {
        Game game = easy(6);
        Board board = game.getBoard();
        for (int q = 8; q <= 45; q++) {
            Square shelter = board.getSquareAtProgress(PlayerColor.RED, q);
            Square before = board.getSquareAtProgress(PlayerColor.RED, q - 2);
            if (shelter.getType() != SquareType.PROTECTION || !open(board, before)) {
                continue;
            }
            for (int g = 1; g + 3 <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
                if (board.getSquareAtProgress(PlayerColor.GREEN, g + 3) == shelter
                        && board.getSquareAtProgress(PlayerColor.GREEN, g + 1) == before) {
                    red(game, 1).moveTo(q);                         // safe on the Protection square
                    red(game, 2).moveTo(q - 2);                     // 1 in front of Omar: in danger
                    green(game, 1).moveTo(g);
                    assertEquals(List.of(new MoveAdvice.Warning(red(game, 2), green(game, 1))),
                            castleExit(game).warnings());
                    return;
                }
            }
        }
        throw new AssertionError("no Protection square with an open square two before it");
    }

    @Test
    @DisplayName("MA-30 A real danger where the piece lands that the distance estimate does not see is named")
    void aRealDangerTheEstimateMissesIsNamed() {
        Game game = medium(2, 3);                                   // 4 steps
        Board board = game.getBoard();
        int arrow = 0;
        while (board.getSquareAtProgress(PlayerColor.GREEN, arrow + 1).getIndex()
                == board.nextRouteIndex(board.getSquareAtProgress(PlayerColor.GREEN, arrow).getIndex())) {
            arrow++;
        }
        for (int d = 1; d <= 6; d++) {
            Square land = board.getSquareAtProgress(PlayerColor.GREEN, arrow + d);   // on the inner ring
            int p = redProgressAt(board, land) - 4;
            if (!open(board, land) || p < 1 || !open(board, board.getSquareAtProgress(PlayerColor.RED, p))) {
                continue;
            }
            red(game, 0).moveTo(p);
            green(game, 1).moveTo(arrow);                           // turns inwards on its next move
            game.roll();
            MoveAdvice advice = hint(game);
            assertFalse(advice.evaluation().has(MoveEvaluation.Kind.DANGER), "the estimate misses it");
            assertEquals(Optional.of(green(game, 1)), advice.landingThreat());
            assertTrue(MoveAdvisor.describe(game, advice).endsWith(" Omar could reach it there."),
                    MoveAdvisor.describe(game, advice));
            List<String> lines = MoveAdvisor.details(game, advice);
            assertEquals("Careful: piece 1 can be captured there by Omar's piece", lines.get(lines.size() - 1));
            return;
        }
        throw new AssertionError("no red move onto the inner ring after green's Arrow");
    }

    @Test
    @DisplayName("MA-31 A move chosen for an escape the estimate sees, but with no real threat, only 'moves away'")
    void anEstimatedEscapeIsNotCalledAnEscape() {
        Game game = medium(5, 3);                                   // 5 x 2 = 10 steps, no 6
        Board board = game.getBoard();
        for (int p = 20; p + 10 <= 50; p++) {
            Square at = board.getSquareAtProgress(PlayerColor.RED, p);
            if (!open(board, at) || !open(board, board.getSquareAtProgress(PlayerColor.RED, p + 10))) {
                continue;
            }
            for (int g = 1; g + 7 <= board.getStepsToArrow(PlayerColor.GREEN); g++) {
                if (board.getSquareAtProgress(PlayerColor.GREEN, g + 7) == at) {
                    red(game, 0).moveTo(p);
                    green(game, 1).moveTo(g);                       // 7 behind: no Medium roll makes 7
                    red(game, 1).moveTo(1);                         // a second piece that may move
                    game.roll();
                    MoveAdvice advice = hint(game);
                    assertSame(red(game, 0), advice.piece());
                    assertTrue(advice.evaluation().has(MoveEvaluation.Kind.ESCAPE));
                    assertEquals(Optional.empty(), advice.currentThreat());
                    assertEquals("Hint: move piece 1 - it moves away from Omar's piece.", MoveAdvisor.describe(game, advice));
                    return;
                }
            }
        }
        throw new AssertionError("no position found");
    }

    private static String state(Game game) {
        StringBuilder s = new StringBuilder(game.getPhase() + " " + game.getCurrentPlayer().getName() + " "
                + game.getLastDiceRoll() + " " + game.getLegalMoves() + " " + game.getDoubleBlocks().size());
        for (Player player : game.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                s.append(' ').append(piece.getProgress());
            }
        }
        return s.toString();
    }
}
