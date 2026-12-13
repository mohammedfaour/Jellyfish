package Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
 * Product Owner acceptance test for Iteration 1 (SDP 5.2.1, last two task rows), extended in
 * Iteration 2: whole games from setup to the final ranking, for 2, 3 and 4 players, with the
 * dice of each level. The dice and the players' piece choices are seeded, so every run is
 * the same. Medium and Hard dice are played on the Easy board until those boards exist.
 * <p>
 * After every roll and move, the rules are checked: turn order and finished players
 * (FR-G-14..16, FR-M-12), leaving the castle on a regular 6 (FR-G-12), exact finish
 * (FR-M-09..11), captures (FR-M-03..05), Double Blocks never landed on or passed by an
 * opponent (FR-M-06..08) and the end of the game with a complete ranking (FR-M-12, FR-M-13).
 */
class FullGameAcceptanceTest {

    /** A game that has not ended after this many rolls is treated as stuck. */
    private static final int MAX_ROLLS = 20_000;
    private static final int GAMES_PER_SIZE = 40;

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");

    /** Totals over the games of one test, to show that the rules were really exercised. */
    private static final class Totals {
        int captures;
        int blocksSeen;
    }

    @ParameterizedTest(name = "{0} players")
    @ValueSource(ints = {2, 3, 4})
    void everyGameEndsWithACompleteAndValidRanking(int playerCount) {
        Totals totals = new Totals();
        for (int seed = 0; seed < GAMES_PER_SIZE; seed++) {
            playWholeGame(playerCount, seed, Difficulty.EASY, totals);
        }
        assertTrue(totals.captures > 0, "the simulated games include captures");
        assertTrue(totals.blocksSeen > 0, "the simulated games include Double Blocks");
    }

    @ParameterizedTest(name = "{0} dice")
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void gamesWithMultiplierDiceAlsoEndWithAValidRanking(Difficulty diceLevel) {
        Totals totals = new Totals();
        for (int playerCount = 2; playerCount <= 4; playerCount++) {
            for (int seed = 0; seed < GAMES_PER_SIZE; seed++) {
                playWholeGame(playerCount, seed, diceLevel, totals);
            }
        }
        assertTrue(totals.captures > 0, "the simulated games include captures");
        assertTrue(totals.blocksSeen > 0, "the simulated games include Double Blocks");
    }

    /**
     * Iteration 3 (FR-S-01..09): whole games on the real Medium and Hard boards, with their
     * Surprise squares and dice. Every game must end with a complete ranking, event 2 may only
     * offer opponent pieces on the board, and every one of the six events must happen.
     */
    @ParameterizedTest(name = "{0} board")
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void gamesOnTheRealBoardsMeetEverySurpriseEvent(Difficulty level) {
        java.util.Map<SurpriseEvent, Integer> seen = new java.util.EnumMap<>(SurpriseEvent.class);
        for (int playerCount = 2; playerCount <= 4; playerCount++) {
            for (int seed = 0; seed < GAMES_PER_SIZE; seed++) {
                GameConfig config = new GameConfig(level, NAMES.subList(0, playerCount),
                        List.of(PlayerColor.values()).subList(0, playerCount));
                Game game = new Game(config,
                        DiceFactory.forDifficulty(level).createDice(new Random(seed)),
                        new Random(seed));
                game.addListener(new GameListener() {
                    @Override
                    public void surpriseEventApplied(Game changed, SurpriseResult result) {
                        seen.merge(result.event(), 1, Integer::sum);
                    }
                });
                Random choices = new Random(seed * 31 + 7);
                String context = level + ", " + playerCount + " players, seed " + seed;
                int steps = 0;
                while (!game.isOver()) {
                    if (++steps > MAX_ROLLS * 2) {
                        fail("game did not end: " + context);
                    }
                    switch (game.getPhase()) {
                        case WAITING_FOR_ROLL -> game.roll();
                        case WAITING_FOR_MOVE -> {
                            List<Piece> legal = game.getLegalMoves();
                            game.move(legal.get(choices.nextInt(legal.size())));
                        }
                        case WAITING_FOR_SURPRISE_TARGET -> {
                            List<Piece> targets = game.getSurpriseTargets();
                            for (Piece target : targets) {
                                assertNotEquals(game.getCurrentPlayer().getColor(), target.getColor());
                                assertFalse(target.isInCastle() || target.isFinished(game.getBoard()));
                            }
                            game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                        }
                        default -> fail("unexpected phase " + game.getPhase() + ": " + context);
                    }
                }
                assertTrue(game.getRanking().isComplete(), context);
                assertEquals(playerCount, game.getRanking().getStandings().size(), context);
            }
        }
        for (SurpriseEvent event : SurpriseEvent.values()) {
            assertTrue(seen.getOrDefault(event, 0) > 0, event + " never happened on " + level);
        }
    }

    /** Plays one game to the end, adding its captures and blocks to the totals. */
    private static void playWholeGame(int playerCount, long seed, Difficulty diceLevel,
                                      Totals totals) {
        List<PlayerColor> colors = new ArrayList<>(List.of(PlayerColor.values()));
        Collections.shuffle(colors, new Random(seed));
        GameConfig config = new GameConfig(Difficulty.EASY,
                NAMES.subList(0, playerCount), colors.subList(0, playerCount));
        DiceSet dice = DiceFactory.forDifficulty(diceLevel).createDice(new Random(seed));
        Game game = new Game(config, dice, new Random(seed));
        Random choices = new Random(seed * 31 + 7);
        Board board = game.getBoard();
        String context = playerCount + " players, " + diceLevel + " dice, seed " + seed;

        int rolls = 0;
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
                    assertEquals(MoveService.ENTRY_ROLL, roll.value(), "castle needs a regular 6");
                } else {
                    int steps = game.stepsFor(piece);
                    assertTrue(steps > 0, "a piece never moves 0 steps");
                    assertTrue(piece.getProgress() + steps
                            <= board.getFinishProgress(piece.getColor()), "exact finish");
                }
            }
            if (game.getPhase() != Game.Phase.WAITING_FOR_MOVE) {
                continue;
            }
            Piece chosen = roll.legalMoves().get(choices.nextInt(roll.legalMoves().size()));
            List<DoubleBlock> blocksBefore = game.getDoubleBlocks();
            totals.blocksSeen += blocksBefore.size();
            int from = chosen.getProgress();
            MoveResult move = game.move(chosen);
            checkMove(board, move, context);
            checkNoOpponentBlockOnPath(board, move, from, blocksBefore, context);
            totals.captures += move.captured().size();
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

    /** FR-M-07: the squares the piece crossed or landed on held no opponent block. */
    private static void checkNoOpponentBlockOnPath(Board board, MoveResult move, int from,
                                                   List<DoubleBlock> blocksBefore,
                                                   String context) {
        PlayerColor color = move.piece().getColor();
        int first = from == Piece.IN_CASTLE ? 0 : from + 1;
        for (int progress = first; progress <= move.toProgress(); progress++) {
            Square square = board.getSquareAtProgress(color, progress);
            for (DoubleBlock block : blocksBefore) {
                if (block.owner() != color) {
                    assertNotEquals(block.square(), square, "passed an opponent block: " + context);
                }
            }
        }
    }
}
