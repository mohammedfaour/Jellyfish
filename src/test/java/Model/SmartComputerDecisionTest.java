package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The rules of the smart computer, one at a time (bonus, Exercise 7). Each test builds a
 * small position and checks the exact points of a move, so a rule that gives the wrong
 * points, or none, is found. The Smart Move Advisor explains its hints with these rules.
 * <p>
 * Red moves; Green is the opponent. The squares are looked up on the seeded board, so the
 * tests do not depend on where the random special squares are.
 */
class SmartComputerDecisionTest {

    private static final List<String> NAMES = List.of("Dana", "Omar");
    private final SmartComputer smart = new SmartComputer(new Random(1));

    private static Game easy(int roll) {
        GameConfig config = new GameConfig(Difficulty.EASY, NAMES, List.of(PlayerColor.RED, PlayerColor.GREEN));
        return new Game(config, new DiceSet(new ScriptedDie(roll), null), new Random(2026));
    }

    /** A Medium game: the piece moves roll x (boost - 1) steps (FR-G-11). */
    private static Game medium(int roll, int boost) {
        GameConfig config = new GameConfig(Difficulty.MEDIUM, NAMES, List.of(PlayerColor.RED, PlayerColor.GREEN));
        return new Game(config, new DiceSet(new ScriptedDie(roll), new ScriptedDie(boost)), new Random(2026));
    }

    private static Piece red(Game game, int number) {
        return game.getPlayers().get(0).getPieces().get(number);
    }

    private static Piece green(Game game, int number) {
        return game.getPlayers().get(1).getPieces().get(number);
    }

    private static boolean onRoute(Board board, Square square) {
        int i = square.getIndex();
        return i >= 0 && i < board.getRouteLength() && board.getRouteSquare(i) == square;
    }

    /** @return true for a route square where a piece can be captured */
    private static boolean open(Board board, Square square) {
        return onRoute(board, square) && !square.isProtected();
    }

    /** @return the route index from which {@code steps} steps lead to {@code index}, or -1 */
    private static int behind(Board board, int index, int steps) {
        for (int from = 0; from < board.getRouteLength(); from++) {
            int at = from;
            for (int s = 0; s < steps; s++) {
                at = board.nextRouteIndex(at);
            }
            if (at == index) {
                return from;
            }
        }
        return -1;
    }

    /** @return the progress at which a green piece stands on this route square, or -1 */
    private static int greenProgressAt(Board board, int index) {
        for (int p = 0; p <= board.getStepsToArrow(PlayerColor.GREEN); p++) {
            if (board.getSquareAtProgress(PlayerColor.GREEN, p) == board.getRouteSquare(index)) {
                return p;
            }
        }
        return -1;
    }

    /**
     * Finds a red start progress for a move of {@code steps} that begins and ends on open
     * squares and, if {@code greenBehind > 0}, puts a green piece that many steps behind the
     * landing square. Then rolls.
     *
     * @return the red progress before the move
     */
    private static int place(Game game, int steps, int greenBehind) {
        Board board = game.getBoard();
        for (int p = 1; p + steps <= board.getStepsToArrow(PlayerColor.RED); p++) {
            Square from = board.getSquareAtProgress(PlayerColor.RED, p);
            Square land = board.getSquareAtProgress(PlayerColor.RED, p + steps);
            if (!open(board, from) || !open(board, land)) {
                continue;
            }
            if (greenBehind > 0) {
                int at = behind(board, land.getIndex(), greenBehind);
                int g = at < 0 ? -1 : greenProgressAt(board, at);
                if (g < 0 || board.getRouteSquare(at) == from) {
                    continue;
                }
                green(game, 0).moveTo(g);
            }
            red(game, 0).moveTo(p);
            game.roll();
            return p;
        }
        throw new AssertionError("no position found for " + steps + " steps, green " + greenBehind + " behind");
    }

    @Test
    @DisplayName("SD-01 A plain move gets one point per step of progress and nothing else")
    void aPlainMoveGetsItsProgressOnly() {
        Game game = easy(4);
        int p = place(game, 4, 0);
        assertEquals(p + 4, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-02 Ending on a protected square gives the safe bonus")
    void aProtectedLandingIsSafe() {
        Game game = easy(3);
        Board board = game.getBoard();
        for (int p = 1; p + 3 <= board.getStepsToArrow(PlayerColor.RED); p++) {
            Square land = board.getSquareAtProgress(PlayerColor.RED, p + 3);
            if (open(board, board.getSquareAtProgress(PlayerColor.RED, p)) && land.isProtected()
                    && onRoute(board, land)) {
                red(game, 0).moveTo(p);
                game.roll();
                assertEquals(p + 3 + SmartComputer.SAFE, smart.score(game, red(game, 0)));
                return;
            }
        }
        throw new AssertionError("the board has no protected square after an open one");
    }

    @Test
    @DisplayName("SD-03 Entering the home path is safe")
    void theHomePathIsSafe() {
        Game game = easy(3);
        int arrow = game.getBoard().getStepsToArrow(PlayerColor.RED);
        red(game, 0).moveTo(arrow - 1);
        game.roll();
        assertEquals(arrow + 2 + SmartComputer.SAFE, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-04 Ending where an opponent can reach the piece next turn is a penalty")
    void aThreatenedLandingIsDangerous() {
        Game game = easy(4);
        int p = place(game, 4, 2);   // the green piece is between the two squares, 2 behind the landing
        assertEquals(p + 4 + SmartComputer.DANGER, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-05 On Easy an opponent 6 squares behind is a danger, 7 squares behind is not")
    void theEasyThreatReachesSixSquares() {
        Game six = easy(5);
        int p = place(six, 5, 6);    // green is also 1 square behind the start: leaving it is an escape
        assertEquals(p + 5 + SmartComputer.DANGER + SmartComputer.ESCAPE, smart.score(six, red(six, 0)));

        Game seven = easy(5);
        int q = place(seven, 5, 7);  // 2 behind the start, 7 behind the landing
        assertEquals(q + 5 + SmartComputer.ESCAPE, smart.score(seven, red(seven, 0)));
    }

    @Test
    @DisplayName("SD-06 On Medium the threat reaches 12 squares (regular 6 x Boost 3 - 1)")
    void theMediumThreatReachesTwelveSquares() {
        Game twelve = medium(1, 3);
        int p = place(twelve, 2, 12);
        assertEquals(p + 2 + SmartComputer.DANGER + SmartComputer.ESCAPE, smart.score(twelve, red(twelve, 0)));

        Game thirteen = medium(1, 3);
        int q = place(thirteen, 2, 13);
        assertEquals(q + 2 + SmartComputer.ESCAPE, smart.score(thirteen, red(thirteen, 0)));
    }

    @Test
    @DisplayName("SD-07 The reach of one roll is 6, 12 and 30 squares on Easy, Medium and Hard")
    void theReachFollowsTheDiceOfTheLevel() {
        assertEquals(6, SmartComputer.reach(Difficulty.EASY));
        assertEquals(12, SmartComputer.reach(Difficulty.MEDIUM));
        assertEquals(30, SmartComputer.reach(Difficulty.HARD));
    }

    @Test
    @DisplayName("SD-08 Leaving a threatened square for a square out of reach is an escape")
    void leavingAThreatIsAnEscape() {
        Game game = easy(5);
        int p = place(game, 5, 7);   // green 2 behind the start, out of reach of the landing
        assertEquals(p + 5 + SmartComputer.ESCAPE, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-09 The player's own piece behind is no danger")
    void anOwnPieceIsNoThreat() {
        Game game = easy(4);
        int p = place(game, 4, 0);
        red(game, 1).moveTo(p + 2);  // between the start and the landing, 2 behind it
        assertEquals(p + 4, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-10 Landing on a lone opponent captures it and gives the capture bonus")
    void aLoneOpponentIsCaptured() {
        Game game = easy(4);
        Board board = game.getBoard();
        int p = place(game, 4, 0);
        int land = board.getSquareAtProgress(PlayerColor.RED, p + 4).getIndex();
        int g = greenProgressAt(board, land);
        green(game, 0).moveTo(g);
        assertEquals(p + 4 + SmartComputer.CAPTURE, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-11 Bringing a piece home gives the finish bonus and nothing else")
    void finishingBeatsEverything() {
        Game game = easy(3);
        int finish = game.getBoard().getFinishProgress(PlayerColor.RED);
        red(game, 0).moveTo(finish - 3);
        game.roll();
        assertEquals(finish + SmartComputer.FINISH, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-12 A 6 that brings a piece out gets the castle bonus and the safe Start square")
    void leavingTheCastleIsRewarded() {
        Game game = easy(6);
        game.roll();
        assertEquals(SmartComputer.LEAVE_CASTLE + SmartComputer.SAFE, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-16 A piece that cannot move gets the lowest points, so it is never chosen")
    void aPieceThatCannotMoveIsNeverChosen() {
        Game game = easy(3);
        int p = place(game, 3, 0);
        Piece inCastle = red(game, 1);
        assertEquals(Integer.MIN_VALUE / 2, smart.score(game, inCastle), "a 3 cannot bring a piece out");
        assertSame(red(game, 0), smart.choosePiece(game));
        assertEquals(p + 3, smart.score(game, red(game, 0)));
    }

    @Test
    @DisplayName("SD-13 Between moves with the same points, the first legal piece is chosen")
    void aTieGoesToTheFirstLegalPiece() {
        Game game = easy(6);
        game.roll();
        List<Piece> legal = game.getLegalMoves();
        assertEquals(4, legal.size(), "all four pieces can come out");
        assertSame(legal.get(0), smart.choosePiece(game));
    }

    @Test
    @DisplayName("SD-14 An opponent on its home path cannot reach the route: no danger")
    void anOpponentOnItsHomePathIsNoThreat() {
        Game game = easy(1);
        Board board = game.getBoard();
        int arrow = board.getStepsToArrow(PlayerColor.GREEN);
        green(game, 0).moveTo(arrow + 1);          // the first square of the green home path
        int home = green(game, 0).getSquare(board).getIndex();
        // a red move that ends just after the index the home square has, as if it were a route square
        for (int roll = 1; roll <= 5; roll++) {
            Game g = easy(roll);
            green(g, 0).moveTo(arrow + 1);
            int land = home + 3;
            int p = land - roll;
            Board b = g.getBoard();
            if (p >= 1 && open(b, b.getSquareAtProgress(PlayerColor.RED, p))
                    && open(b, b.getSquareAtProgress(PlayerColor.RED, land))) {
                red(g, 0).moveTo(p);
                g.roll();
                assertEquals(land, smart.score(g, red(g, 0)));
                return;
            }
        }
        throw new AssertionError("no open squares found after index " + home);
    }

    @Test
    @DisplayName("SD-15 An opponent on route square 0 is on the route and threatens")
    void anOpponentOnTheFirstRouteSquareThreatens() {
        for (int roll = 2; roll <= 5; roll++) {
            Game game = easy(roll);
            Board board = game.getBoard();
            int g = greenProgressAt(board, 0);
            int land = 3;
            int p = land - roll;
            if (g < 0 || p < 1 || !open(board, board.getSquareAtProgress(PlayerColor.RED, p))
                    || !open(board, board.getSquareAtProgress(PlayerColor.RED, land))) {
                continue;
            }
            green(game, 0).moveTo(g);
            red(game, 0).moveTo(p);
            game.roll();
            assertEquals(land + SmartComputer.DANGER + SmartComputer.ESCAPE, smart.score(game, red(game, 0)));
            return;
        }
        throw new AssertionError("no open squares found after route square 0");
    }
}
