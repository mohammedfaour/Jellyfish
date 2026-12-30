package Model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Time Travel (bonus, FR-TT-01..04 proposed): a recorded game played again from its seed
 * must go through exactly the same states. Whole games are played by computer players on
 * every level, with questions and Surprise events, and every step of the replay is compared
 * with the real game.
 */
class GameTapeTest {

    private static final List<String> NAMES = List.of("Dana", "Omar", "Lior", "Noa");
    private static final QuestionBank QUESTIONS = QuestionLoader.loadDefault(new Random(1));
    private static final int MAX_ACTIONS = 20_000;

    /** A whole game played by computer players, recorded. */
    static RecordedGame playWholeGame(Difficulty level, int players, long seed) {
        RecordedGame game = newGame(level, players, seed);
        playUntilOver(game, new Random(seed * 31 + 7));
        return game;
    }

    static RecordedGame newGame(Difficulty level, int players, long seed) {
        GameConfig config = new GameConfig(level, NAMES.subList(0, players),
                List.of(PlayerColor.values()).subList(0, players));
        return new RecordedGame(GameStart.of(config, QUESTIONS, new Random(seed)));
    }

    /** Plays with an easy computer for even seats and a smart one for odd seats. */
    static void playUntilOver(Game game, Random choices) {
        ComputerStrategy easy = new EasyComputer(choices);
        ComputerStrategy smart = new SmartComputer(choices);
        for (int i = 0; i < MAX_ACTIONS && !game.isOver(); i++) {
            playOneAction(game, game.getPlayers().indexOf(game.getCurrentPlayer()) % 2 == 0 ? easy : smart);
        }
        assertTrue(game.isOver(), "the game did not end in " + MAX_ACTIONS + " actions");
    }

    static void playOneAction(Game game, ComputerStrategy computer) {
        switch (game.getPhase()) {
            case WAITING_FOR_ROLL -> game.roll();
            case WAITING_FOR_MOVE -> game.move(computer.choosePiece(game));
            case WAITING_FOR_ANSWER -> game.answerQuestion(computer.chooseAnswer(game.getAskedQuestion().question()));
            case WAITING_FOR_SURPRISE_TARGET -> game.chooseSurpriseTarget(computer.chooseSurpriseTarget(game));
            default -> throw new IllegalStateException("game over");
        }
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void everyStepOfManyWholeGamesIsTheSameWhenPlayedAgain(Difficulty level) {
        Set<GameAction.Kind> kindsSeen = EnumSet.noneOf(GameAction.Kind.class);
        for (int players = 2; players <= 4; players++) {
            for (long seed = 1; seed <= 25; seed++) {
                RecordedGame real = playWholeGame(level, players, seed);
                GameTape tape = real.tape();
                assertEquals(0, tape.verify(), level + ", " + players + " players, seed " + seed);
                assertEquals(GameFingerprint.of(real), GameFingerprint.of(tape.replay(tape.size())));
                tape.getActions().forEach(action -> kindsSeen.add(action.kind()));
            }
        }
        // the games really used every kind of input a player can give on this level: the
        // Easy board has no Question or Surprise squares
        assertEquals(level == Difficulty.EASY
                        ? EnumSet.of(GameAction.Kind.ROLL, GameAction.Kind.MOVE)
                        : EnumSet.of(GameAction.Kind.ROLL, GameAction.Kind.MOVE, GameAction.Kind.ANSWER,
                                GameAction.Kind.TARGET),
                kindsSeen);
    }

    @Test
    void theFinishedReplayHasTheSameRankingAsTheRealGame() {
        RecordedGame real = playWholeGame(Difficulty.HARD, 4, 42);
        RecordedGame again = real.tape().replay(real.tape().size());
        assertTrue(again.isOver());
        assertEquals(names(real.getRanking().getFinishOrder()), names(again.getRanking().getFinishOrder()));
    }

    @Test
    void replayingToAnyStepGivesTheStateTheRealGameHadThen() {
        RecordedGame real = newGame(Difficulty.MEDIUM, 3, 9);
        List<String> seen = new ArrayList<>();
        seen.add(GameFingerprint.of(real));
        Random choices = new Random(5);
        ComputerStrategy computer = new SmartComputer(choices);
        while (!real.isOver()) {
            playOneAction(real, computer);
            seen.add(GameFingerprint.of(real));
        }
        GameTape tape = real.tape();
        assertEquals(seen.size() - 1, tape.size());
        for (int step = 0; step <= tape.size(); step += 7) {
            assertEquals(seen.get(step), GameFingerprint.of(tape.replay(step)), "step " + step);
        }
    }

    @Test
    void stepZeroIsTheNewGameWithTheSameBoard() {
        RecordedGame real = playWholeGame(Difficulty.HARD, 2, 3);
        RecordedGame start = real.tape().replay(0);
        assertEquals(0, start.getActionCount());
        assertEquals(Game.Phase.WAITING_FOR_ROLL, start.getPhase());
        for (int i = 0; i < real.getBoard().getRouteLength(); i++) {
            assertEquals(real.getBoard().getRouteSquare(i).getType(), start.getBoard().getRouteSquare(i).getType(),
                    "square " + i);
        }
    }

    @Test
    void playNextMovesOneStepLikeAFullReplay() {
        GameTape tape = playWholeGame(Difficulty.EASY, 4, 11).tape();
        RecordedGame walker = tape.replay(0);
        for (int step = 0; step < tape.size(); step++) {
            tape.playNext(walker, step);
            assertEquals(tape.fingerprintAfter(step + 1), GameFingerprint.of(walker));
        }
        assertThrows(IllegalArgumentException.class, () -> tape.playNext(walker, tape.size()));
        assertThrows(IllegalArgumentException.class, () -> tape.playNext(walker, 0));
    }

    @Test
    void aReplayIsANewGameAndDoesNotChangeTheRealOne() {
        RecordedGame real = playWholeGame(Difficulty.EASY, 2, 8);
        String before = GameFingerprint.of(real);
        int actions = real.getActionCount();
        RecordedGame copy = real.tape().replay(10);
        assertNotSame(real, copy);
        assertEquals(before, GameFingerprint.of(real));
        assertEquals(actions, real.getActionCount());
        assertNotSame(real.getPlayers().get(0).getPieces().get(0), copy.getPlayers().get(0).getPieces().get(0));
    }

    @Test
    void theTapeOfAGameDoesNotChangeWhenTheGameGoesOn() {
        RecordedGame game = newGame(Difficulty.EASY, 2, 4);
        game.roll();
        GameTape early = game.tape();
        playUntilOver(game, new Random(2));
        assertEquals(1, early.size());
        assertTrue(game.tape().size() > 1);
        assertThrows(UnsupportedOperationException.class, () -> early.getActions().add(GameAction.roll()));
    }

    @Test
    void aRefusedInputIsNotRecorded() {
        RecordedGame game = newGame(Difficulty.EASY, 2, 4);
        Piece piece = game.getPlayers().get(0).getPieces().get(0);
        assertThrows(IllegalStateException.class, () -> game.move(piece));         // not rolled yet
        assertThrows(IllegalStateException.class, () -> game.answerQuestion(0));  // nothing asked
        assertThrows(IllegalStateException.class, () -> game.answerQuestion(9));  // not even an option
        assertThrows(IllegalStateException.class, () -> game.chooseSurpriseTarget(piece));
        assertThrows(IllegalStateException.class, () -> game.move(null));
        assertEquals(0, game.getActionCount());
        assertEquals(0, game.tape().size());
        game.roll();
        assertEquals(1, game.getActionCount());
        assertEquals(0, game.tape().verify());
    }

    @Test
    void aWrongPieceAfterARollIsNotRecorded() {
        RecordedGame game = newGame(Difficulty.EASY, 2, 4);
        while (game.getPhase() != Game.Phase.WAITING_FOR_MOVE) {
            game.roll();
        }
        int before = game.getActionCount();
        assertThrows(IllegalArgumentException.class, () -> game.move(null));
        Piece opponents = game.getPlayers().get(1 - game.getPlayers().indexOf(game.getCurrentPlayer()))
                .getPieces().get(0);
        assertThrows(IllegalArgumentException.class, () -> game.move(opponents));
        assertEquals(before, game.getActionCount());
        assertEquals(0, game.tape().verify());
    }

    @Test
    void verifyFindsTheFirstStepThatIsDifferent() {
        GameTape tape = playWholeGame(Difficulty.EASY, 2, 6).tape();
        List<String> changed = new ArrayList<>();
        for (int i = 0; i < tape.size(); i++) {
            changed.add(i == 4 ? "something else" : tape.fingerprintAfter(i + 1));
        }
        GameTape wrong = new GameTape(tape.getStart(), tape.getActions(), changed, null);
        assertEquals(5, wrong.verify());
    }

    @Test
    void verifyFindsAnActionThatCannotBePlayed() {
        GameTape tape = playWholeGame(Difficulty.EASY, 2, 6).tape();
        List<GameAction> actions = new ArrayList<>(tape.getActions());
        actions.set(0, GameAction.answer(1)); // nobody was asked anything at the start
        List<String> prints = new ArrayList<>();
        for (int i = 1; i <= tape.size(); i++) {
            prints.add(tape.fingerprintAfter(i));
        }
        GameTape wrong = new GameTape(tape.getStart(), actions, prints, null);
        assertEquals(1, wrong.verify());
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> wrong.replay(1));
        assertTrue(error.getMessage().contains("action 1"), error.getMessage());
    }

    @Test
    void aDifferentSeedGivesADifferentGame() {
        GameTape one = playWholeGame(Difficulty.MEDIUM, 4, 1).tape();
        GameTape two = playWholeGame(Difficulty.MEDIUM, 4, 2).tape();
        assertNotEquals(one.getStart().seed(), two.getStart().seed());
        assertNotEquals(GameFingerprint.of(one.replay(one.size())), GameFingerprint.of(two.replay(two.size())));
    }

    @Test
    void aGameWithoutQuestionsCanBeReplayedToo() {
        GameConfig config = new GameConfig(Difficulty.EASY, NAMES.subList(0, 2),
                List.of(PlayerColor.RED, PlayerColor.BLUE));
        RecordedGame game = new RecordedGame(new GameStart(77, config, null));
        playUntilOver(game, new Random(3));
        assertFalse(game.getStart().hasQuestions());
        assertEquals(0, game.tape().verify());
    }

    @Test
    void aQuestionEffectAppliedByHandIsRecordedAndReplayed() {
        RecordedGame game = newGame(Difficulty.EASY, 2, 4);
        while (game.getPhase() != Game.Phase.WAITING_FOR_MOVE) {
            game.roll();
        }
        Piece piece = game.getLegalMoves().get(0);
        game.move(piece);
        if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.applyQuestionEffect(piece, QuestionLevel.HARD, true);
            GameTape tape = game.tape();
            assertEquals(GameAction.Kind.EFFECT, tape.getActions().get(tape.size() - 1).kind());
            assertEquals(0, tape.verify());
            assertEquals(GameFingerprint.of(game), GameFingerprint.of(tape.replay(tape.size())));
        }
    }

    @Test
    void stepsOutOfRangeAreRefused() {
        GameTape tape = playWholeGame(Difficulty.EASY, 2, 6).tape();
        assertThrows(IllegalArgumentException.class, () -> tape.replay(-1));
        assertThrows(IllegalArgumentException.class, () -> tape.replay(tape.size() + 1));
        assertThrows(IllegalArgumentException.class, () -> tape.fingerprintAfter(0));
        assertThrows(IllegalArgumentException.class, () -> tape.fingerprintAfter(tape.size() + 1));
    }

    @Test
    void aTapeNeedsOneFingerprintPerAction() {
        GameStart start = newGame(Difficulty.EASY, 2, 1).getStart();
        assertThrows(IllegalArgumentException.class,
                () -> new GameTape(start, List.of(GameAction.roll()), List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new GameTape(null, List.of(), List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new RecordedGame(null));
    }

    private static List<String> names(List<Player> players) {
        return players.stream().map(Player::getName).toList();
    }
}
