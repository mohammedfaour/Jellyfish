package Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Product Owner acceptance test for Iteration 1 (SDP 5.2.1, last two task rows):
 * whole Easy games with the regular die, from setup to the final ranking, for 2, 3 and 4
 * players. The die and the players' piece choices are seeded, so every run is the same.
 * <p>
 * After every roll and move, the rules of user stories US-2 to US-5 are checked:
 * turn order and finished players (FR-G-14..16, FR-M-12), leaving the castle on a 6
 * (FR-G-12), exact finish (FR-M-09..11), captures (FR-M-03..05) and the end of the game with a
 * complete ranking (FR-M-12, FR-M-13).
 */
class FullGameAcceptanceTest {

    /** A game that has not ended after this many rolls is treated as stuck. */
    private static final int MAX_ROLLS = 20_000;
    private static final int GAMES_PER_SIZE = 40;

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");

    @ParameterizedTest(name = "{0} players")
    @ValueSource(ints = {2, 3, 4})
    void everyGameEndsWithACompleteAndValidRanking(int playerCount) {
        int captures = 0;
        for (int seed = 0; seed < GAMES_PER_SIZE; seed++) {
            captures += playWholeGame(playerCount, seed);
        }
        assertTrue(captures > 0, "the simulated games include captures");
    }

    /** Plays one game to the end and returns how many pieces were captured. */
    private static int playWholeGame(int playerCount, long seed) {
        List<PlayerColor> colors = new ArrayList<>(List.of(PlayerColor.values()));
        Collections.shuffle(colors, new Random(seed));
        GameConfig config = new GameConfig(Difficulty.EASY,
                NAMES.subList(0, playerCount), colors.subList(0, playerCount));
        Game game = new Game(config, new RegularDie(new Random(seed)), new Random(seed));
        Random choices = new Random(seed * 31 + 7);
        Board board = game.getBoard();
        String context = playerCount + " players, seed " + seed;

        int rolls = 0;
        int captures = 0;
        while (!game.isOver()) {
            if (++rolls > MAX_ROLLS) {
                fail("game did not end: " + context);
            }
            Player roller = game.getCurrentPlayer();
            assertFalse(game.getRanking().isRanked(roller),
                    "a finished player never gets a turn: " + context);

            RollResult roll = game.roll();
            for (Piece piece : roll.legalMoves()) {
                assertEquals(roller.getColor(), piece.getColor());
                assertFalse(piece.isFinished(board), "finished pieces never move");
                if (piece.isInCastle()) {
                    assertEquals(MoveService.ENTRY_ROLL, roll.value(), "castle needs a 6");
                } else {
                    assertTrue(piece.getProgress() + roll.value()
                            <= board.getFinishProgress(piece.getColor()), "exact finish");
                }
            }
            if (game.getPhase() != Game.Phase.WAITING_FOR_MOVE) {
                continue;
            }
            Piece chosen = roll.legalMoves().get(choices.nextInt(roll.legalMoves().size()));
            MoveResult move = game.move(chosen);
            checkMove(board, move, context);
            captures += move.captured().size();
        }

        Ranking ranking = game.getRanking();
        assertTrue(ranking.isComplete(), context);
        assertEquals(playerCount, ranking.getStandings().size(), context);
        Set<Player> distinct = new HashSet<>(ranking.getFinishOrder());
        assertEquals(playerCount, distinct.size(), "every player has one place: " + context);
        for (int i = 0; i < playerCount; i++) {
            Standing standing = ranking.getStandings().get(i);
            assertEquals(i + 1, standing.rank());
            if (i < playerCount - 1) {
                assertTrue(standing.player().hasWon(board),
                        "places 1..n-1 finished all pieces: " + context);
            }
        }
        Player last = ranking.getStandings().get(playerCount - 1).player();
        assertFalse(last.hasWon(board), "the last player did not finish: " + context);
        return captures;
    }

    private static void checkMove(Board board, MoveResult move, String context) {
        Piece piece = move.piece();
        Square landed = piece.getSquare(board);
        if (move.leftCastle()) {
            assertEquals(0, move.toProgress(), "a piece enters on its Start square");
        }
        if (move.capturedAny()) {
            assertFalse(landed.isProtected(), "no capture on a protected square: " + context);
        }
        for (Piece captured : move.captured()) {
            assertNotEquals(piece.getColor(), captured.getColor(), "own pieces are never captured");
            assertTrue(captured.isInCastle(), "captured pieces go back to the castle");
        }
        assertEquals(move.finished(), piece.isFinished(board));
    }
}
