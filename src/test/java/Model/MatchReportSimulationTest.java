package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Seeded complete matches on all three levels with 2, 3 and 4 players: the Match Report must
 * agree with numbers counted independently by the test (bonus, Exercise 7).
 * <p>
 * The oracle does <b>not</b> use {@link GameListener}. It counts from what the game's methods
 * return ({@link Game#roll()}, {@link Game#answerQuestion(int)}), from the piece positions
 * before and after every action (a capture is an opponent piece that went back to its castle),
 * from its own Surprise deck (every event drawn and for whom), and from its own reading of the
 * turn rules (who rolls, a 6, three sixes, the special roll, Surprise event 5).
 */
class MatchReportSimulationTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");

    /** The independent counts of one match. */
    static final class Oracle {
        final int[] captures;
        final int[] captured;
        final int[] right;
        final int[] wrong;
        final int[] turns;
        final int[] sixes;
        final int[] skipped;
        final int[][] surprises;
        final boolean[] marked;

        Oracle(int players) {
            captures = new int[players];
            captured = new int[players];
            right = new int[players];
            wrong = new int[players];
            turns = new int[players];
            sixes = new int[players];
            skipped = new int[players];
            surprises = new int[players][SurpriseEvent.values().length];
            marked = new boolean[players];
        }
    }

    @Test
    @DisplayName("MS-01 In 18 complete seeded matches every number of the report equals the independent count")
    void theReportAgreesWithAnIndependentCount() {
        int matches = 0;
        int answers = 0;
        int captures = 0;
        int skips = 0;
        int[] events = new int[SurpriseEvent.values().length];
        for (Difficulty level : Difficulty.values()) {
            for (int players = 2; players <= 4; players++) {
                for (long seed = 1; seed <= 2; seed++) {
                    Oracle oracle = play(level, players, seed * 31 + players);
                    matches++;
                    for (int p = 0; p < players; p++) {
                        answers += oracle.right[p] + oracle.wrong[p];
                        captures += oracle.captures[p];
                        skips += oracle.skipped[p];
                        for (SurpriseEvent event : SurpriseEvent.values()) {
                            events[event.ordinal()] += oracle.surprises[p][event.ordinal()];
                        }
                    }
                }
            }
        }
        assertEquals(18, matches);
        // the matches really contain what is checked
        assertTrue(answers > 50, "answers " + answers);
        assertTrue(captures > 50, "captures " + captures);
        assertTrue(skips > 3, "skipped turns " + skips);
        for (SurpriseEvent event : SurpriseEvent.values()) {
            assertTrue(events[event.ordinal()] > 0, "no " + event + " in the matches");
        }
    }

    /** Plays one complete match and checks the report; returns the oracle's counts. */
    static Oracle play(Difficulty level, int players, long seed) {
        List<PlayerType> types = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            types.add(i % 2 == 0 ? PlayerType.HUMAN : PlayerType.COMPUTER_SMART);
        }
        GameConfig config = new GameConfig(level, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players), types);
        Random random = new Random(seed);
        Game game = new Game(config, DiceFactory.forDifficulty(level).createDice(random), random,
                QuestionLoader.loadDefault(random));
        Oracle oracle = new Oracle(players);
        Random deck = new Random(seed + 7);
        int[] drawer = {-1};
        game.setSurpriseDeck(new SurpriseDeck(() -> {
            int percent = deck.nextInt(SurpriseEvent.PERCENT_RANGE);
            oracle.surprises[drawer[0]][SurpriseEvent.fromPercent(percent).ordinal()]++;
            return percent;
        }));
        MatchRecorder recorder = MatchRecorder.observe(game);
        ComputerStrategy mover = seed % 2 == 0 ? new SmartComputer(new Random(seed + 5)) : new EasyComputer(new Random(seed + 9));
        String where = level + " " + players + " players, seed " + seed;

        int prevRoller = -1;
        int prevValue = 0;
        TurnManager.Outcome prevOutcome = null;
        boolean prevSpecial = false;
        int lastNormalValue = 0;
        for (int steps = 0; !game.isOver(); steps++) {
            assertTrue(steps < 60_000, "the match does not end: " + where);
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> {
                    boolean special = game.isSpecialRollPending();
                    int r = index(game, game.getCurrentPlayer());
                    RollResult roll = game.roll();
                    boolean continues = r == prevRoller && (special || (prevSpecial ? lastNormalValue == 6
                            : prevValue == 6 && prevOutcome != TurnManager.Outcome.TURN_FORFEITED));
                    if (!continues) {
                        // the players passed over since the last turn: a marked one lost a turn
                        for (int q = (prevRoller + 1) % players; prevRoller >= 0 && q != r; q = (q + 1) % players) {
                            if (oracle.marked[q] && !game.getRanking().isRanked(game.getPlayers().get(q))) {
                                oracle.skipped[q]++;
                                oracle.marked[q] = false;
                            }
                        }
                        oracle.turns[r]++;
                    }
                    if (roll.value() == 6) {
                        oracle.sixes[r]++;
                    }
                    prevRoller = r;
                    prevValue = roll.value();
                    prevOutcome = roll.outcome();
                    prevSpecial = special;
                    if (!special) {
                        lastNormalValue = roll.value();
                    }
                }
                case WAITING_FOR_MOVE -> {
                    int m = index(game, game.getCurrentPlayer());
                    int[][] before = positions(game);
                    int loseBefore = oracle.surprises[m][SurpriseEvent.LOSE_NEXT_TURN.ordinal()];
                    drawer[0] = m;
                    game.move(mover.choosePiece(game));
                    if (oracle.surprises[m][SurpriseEvent.LOSE_NEXT_TURN.ordinal()] > loseBefore) {
                        if (prevValue == 6) {
                            oracle.skipped[m]++;            // the extra roll is lost now (A7)
                        } else {
                            oracle.marked[m] = true;        // the next turn will be skipped
                        }
                    }
                    countCaptures(game, oracle, m, before);
                }
                case WAITING_FOR_ANSWER -> {
                    int a = index(game, game.getAskedQuestion().player());
                    int[][] before = positions(game);
                    QuestionAnswer answer = game.answerQuestion(mover.chooseAnswer(game.getAskedQuestion().question()));
                    if (answer.correct()) {
                        oracle.right[a]++;
                    } else {
                        oracle.wrong[a]++;
                    }
                    countCaptures(game, oracle, a, before);
                }
                case WAITING_FOR_SURPRISE_TARGET -> {
                    Piece target = mover.chooseSurpriseTarget(game);
                    int t = colourIndex(game, target.getColor());
                    int[][] before = positions(game);
                    game.chooseSurpriseTarget(target);
                    countCaptures(game, oracle, t, before);
                }
                default -> throw new AssertionError(game.getPhase());
            }
        }

        assertTrue(recorder.isOver(), where);
        MatchReport report = recorder.report(77);
        assertTrue(report.complete(), where);
        assertEquals(level, report.difficulty(), where);
        assertEquals(players, report.players().size(), where);
        for (Standing standing : game.getRanking().getStandings()) {
            PlayerMatchStats stats = report.players().get(standing.rank() - 1);
            int p = index(game, standing.player());
            String who = where + ", " + stats.name();
            assertEquals(standing.player().getName(), stats.name(), who);
            assertEquals(standing.rank(), stats.place(), who);
            assertEquals(types.get(p), stats.type(), who);
            assertEquals(oracle.captures[p], stats.captures(), "captures " + who);
            assertEquals(oracle.captured[p], stats.timesCaptured(), "captured " + who);
            assertEquals(oracle.right[p], stats.rightAnswers(), "right " + who);
            assertEquals(oracle.wrong[p], stats.wrongAnswers(), "wrong " + who);
            assertEquals(oracle.turns[p], stats.turnsPlayed(), "turns " + who);
            assertEquals(oracle.sixes[p], stats.sixesRolled(), "sixes " + who);
            assertEquals(oracle.skipped[p], stats.skippedTurns(), "skipped " + who);
            for (SurpriseEvent event : SurpriseEvent.values()) {
                assertEquals(oracle.surprises[p][event.ordinal()], stats.surprises(event), event + " " + who);
            }
        }
        int captures = 0;
        int captured = 0;
        for (PlayerMatchStats stats : report.players()) {
            captures += stats.captures();
            captured += stats.timesCaptured();
        }
        assertEquals(captures, captured, "every capture has a capturer and a victim: " + where);
        return oracle;
    }

    /** Opponent pieces of {@code capturer} that were on the board before and are in their castle now. */
    private static void countCaptures(Game game, Oracle oracle, int capturer, int[][] before) {
        int[][] after = positions(game);
        for (int p = 0; p < before.length; p++) {
            for (int k = 0; k < before[p].length; k++) {
                if (p != capturer && before[p][k] >= 0 && after[p][k] == Piece.IN_CASTLE) {
                    oracle.captures[capturer]++;
                    oracle.captured[p]++;
                }
            }
        }
    }

    private static int[][] positions(Game game) {
        int[][] result = new int[game.getPlayers().size()][Player.PIECES_PER_PLAYER];
        for (int p = 0; p < result.length; p++) {
            for (int k = 0; k < Player.PIECES_PER_PLAYER; k++) {
                result[p][k] = game.getPlayers().get(p).getPieces().get(k).getProgress();
            }
        }
        return result;
    }

    private static int index(Game game, Player player) {
        return game.getPlayers().indexOf(player);
    }

    private static int colourIndex(Game game, PlayerColor color) {
        for (int p = 0; p < game.getPlayers().size(); p++) {
            if (game.getPlayers().get(p).getColor() == color) {
                return p;
            }
        }
        throw new AssertionError(color);
    }
}
