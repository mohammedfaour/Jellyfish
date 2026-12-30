package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression test of the smart computer (bonus, Exercise 7). It plays seeded games in which
 * the smart computer plays for every player and folds every decision into one fingerprint:
 * the points of every legal move, the piece that was chosen, and the piece chosen for
 * Surprise event 2.
 * <p>
 * The expected fingerprints were recorded with the smart computer as it was before the
 * Smart Move Advisor was added (main 5374e62). If a change to {@link SmartComputer} changes
 * a single point or choice in these games, the fingerprint changes and this test fails.
 */
class SmartComputerRegressionTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");
    private static final int SEEDS = 4;

    /** Fingerprints of the smart computer of main 5374e62, one per level. */
    private static final Map<Difficulty, Long> EXPECTED = Map.of(
            Difficulty.EASY, 2439164595719297390L,
            Difficulty.MEDIUM, 183201020141430040L,
            Difficulty.HARD, -5293681050688537995L);

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("SR-01 Every decision of the smart computer in seeded games is the same as before")
    void theSmartComputerDecidesExactlyAsBefore(Difficulty level) {
        long fingerprint = 17;
        int decisions = 0;
        for (int players = 2; players <= 4; players++) {
            for (int seed = 0; seed < SEEDS; seed++) {
                long[] game = play(level, players, seed);
                fingerprint = fingerprint * 1_000_003L + game[0];
                decisions += (int) game[1];
            }
        }
        assertTrue(decisions > 1000, "the games made only " + decisions + " decisions");
        assertEquals(EXPECTED.get(level), fingerprint, level + ": the smart computer decided differently ("
                + decisions + " decisions)");
    }

    /** @return {fingerprint, number of decisions} of one whole game */
    private static long[] play(Difficulty level, int players, long seed) {
        List<PlayerType> types = java.util.Collections.nCopies(players, PlayerType.COMPUTER_SMART);
        GameConfig config = new GameConfig(level, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players), types);
        Random random = new Random(seed);
        Game game = new Game(config, DiceFactory.forDifficulty(level).createDice(random), random,
                QuestionLoader.loadDefault(random));
        Map<Player, SmartComputer> computers = new HashMap<>();
        Random answers = new Random(seed * 31 + 7);
        for (Player player : game.getPlayers()) {
            computers.put(player, new SmartComputer(answers));
        }
        long hash = 1;
        long decisions = 0;
        for (int steps = 0; !game.isOver(); steps++) {
            if (steps > 40_000) {
                throw new AssertionError("game did not end: " + level + ", seed " + seed);
            }
            SmartComputer computer = computers.get(game.getCurrentPlayer());
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> {
                    for (Piece piece : game.getLegalMoves()) {
                        hash = hash * 31 + id(piece);
                        hash = hash * 31 + computer.score(game, piece);
                    }
                    Piece chosen = computer.choosePiece(game);
                    hash = hash * 31 + id(chosen);
                    decisions++;
                    game.move(chosen);
                }
                case WAITING_FOR_ANSWER -> game.answerQuestion(computers.get(game.getAskedQuestion().player())
                        .chooseAnswer(game.getAskedQuestion().question()));
                case WAITING_FOR_SURPRISE_TARGET -> {
                    Piece target = computer.chooseSurpriseTarget(game);
                    hash = hash * 31 + 1000 + id(target);
                    decisions++;
                    game.chooseSurpriseTarget(target);
                }
                default -> throw new AssertionError("unexpected phase " + game.getPhase());
            }
        }
        for (Standing standing : game.getRanking().getStandings()) {
            hash = hash * 31 + standing.player().getColor().ordinal();
        }
        return new long[] {hash, decisions};
    }

    private static int id(Piece piece) {
        return piece.getColor().ordinal() * 4 + piece.getNumber();
    }
}
