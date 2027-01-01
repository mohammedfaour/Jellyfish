package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Supplier;

/**
 * A game that remembers everything the players did, so it can be watched again turn by turn
 * and tried again with a different choice (bonus, Time Travel and What-if, FR-TT-01..03
 * proposed).
 * <p>
 * It plays exactly like a {@link Game}: every input still goes through the same rules. Before
 * each input it notes a {@link GameAction}; after it, a {@link GameFingerprint} of the new
 * state. An input the rules refuse (wrong phase, piece that cannot move) changes nothing and
 * is not noted. {@link #tape()} gives the record; {@link GameTape#replay(int)} builds the
 * game as it was after any number of actions.
 * <p>
 * <b>How the same game is built again.</b> All random parts (board, dice, Surprise deck,
 * question order) come from one {@code Random} made from the {@link GameStart}'s seed, in a
 * fixed order: question bank, dice, then the game. The game itself never reads the clock.
 * The computer players choose with their own random source, but their choices are noted as
 * actions like everybody else's, so the replay does not need it.
 */
public class RecordedGame extends Game {

    private final GameStart start;
    private final List<GameAction> actions = new ArrayList<>();
    /** fingerprints.get(i) is the state after actions 0..i; one shorter while an action runs. */
    private final List<String> fingerprints = new ArrayList<>();
    /** Set when this game is a What-if branch of an earlier game; null for a real game. */
    private WhatIf whatIf;

    /**
     * Where a What-if game came from (FR-TT-03 proposed).
     *
     * @param branchStep      how many actions of the real game were kept
     * @param realWinnerName  who won the real game
     * @param realWinnerColor the colour of the real winner
     */
    public record WhatIf(int branchStep, String realWinnerName, PlayerColor realWinnerColor) {
        public WhatIf {
            if (branchStep < 0) {
                throw new IllegalArgumentException("branchStep must not be negative: " + branchStep);
            }
            if (realWinnerName == null || realWinnerName.isBlank() || realWinnerColor == null) {
                throw new IllegalArgumentException("the real winner must be named");
            }
        }
    }

    /**
     * Creates a new game from its start: the board, the dice and the order of the questions
     * all come from the start's seed.
     *
     * @param start the setup, the seed and the questions
     * @throws UnsupportedOperationException if the board for the difficulty is not built yet
     */
    public RecordedGame(GameStart start) {
        this(Parts.of(start));
    }

    private RecordedGame(Parts parts) {
        super(parts.start().config(), parts.dice(), parts.random(), parts.bank());
        this.start = parts.start();
    }

    /** The pieces of a new game, made from one random source in a fixed order. */
    private record Parts(GameStart start, Random random, QuestionBank bank, DiceSet dice) {
        static Parts of(GameStart start) {
            if (start == null) {
                throw new IllegalArgumentException("start must not be null");
            }
            Random random = new Random(start.seed());
            QuestionBank bank = start.hasQuestions() ? new QuestionBank(start.questions(), random) : null;
            DiceSet dice = DiceFactory.forDifficulty(start.config().getDifficulty()).createDice(random);
            return new Parts(start, random, bank, dice);
        }
    }

    @Override
    public RollResult roll() {
        return record(GameAction.roll(), super::roll);
    }

    @Override
    public MoveResult move(Piece piece) {
        return record(piece == null ? null : GameAction.move(piece), () -> super.move(piece));
    }

    @Override
    public QuestionAnswer answerQuestion(int chosenIndex) {
        boolean valid = chosenIndex >= 0 && chosenIndex < Question.OPTION_COUNT;
        return record(valid ? GameAction.answer(chosenIndex) : null,
                () -> super.answerQuestion(chosenIndex));
    }

    @Override
    public SurpriseResult chooseSurpriseTarget(Piece target) {
        return record(target == null ? null : GameAction.target(target),
                () -> super.chooseSurpriseTarget(target));
    }

    @Override
    public QuestionEffectResult applyQuestionEffect(Piece piece, QuestionLevel level,
                                                    boolean correct) {
        GameAction action = piece == null || level == null ? null
                : GameAction.effect(piece, level, correct);
        return record(action, () -> super.applyQuestionEffect(piece, level, correct));
    }

    /**
     * Notes the action, performs it, then notes the new state. If the rules refuse the input
     * (an exception and no change), the action is taken back. An input that cannot even be
     * written as an action (null piece, option out of range) is passed on to the rules,
     * which refuse it.
     */
    private <T> T record(GameAction action, Supplier<T> call) {
        if (action == null) {
            return call.get(); // the rules throw; nothing is noted
        }
        String before = GameFingerprint.of(this);
        actions.add(action);
        T result;
        try {
            result = call.get();
        } catch (RuntimeException e) {
            String after = GameFingerprint.of(this);
            if (after.equals(before)) {
                actions.remove(actions.size() - 1); // refused: nothing happened
            } else {
                fingerprints.add(after);            // changed anyway: keep the record true
            }
            throw e;
        }
        fingerprints.add(GameFingerprint.of(this));
        return result;
    }

    /** @return how this game was created */
    public GameStart getStart() {
        return start;
    }

    /** @return how many actions have been played so far */
    public int getActionCount() {
        return fingerprints.size();
    }

    /**
     * @return the record of the game so far: its start and every finished action. An action
     *         that is still running (when this is called from inside a listener) is left out.
     */
    public GameTape tape() {
        int finished = fingerprints.size();
        return new GameTape(start, actions.subList(0, finished), fingerprints, whatIf);
    }

    /** @return where this What-if game came from; empty for a real game */
    public Optional<WhatIf> getWhatIf() {
        return Optional.ofNullable(whatIf);
    }

    /** Marks this game as a What-if branch; used by {@link GameTape#branch}. */
    void setWhatIf(WhatIf whatIf) {
        this.whatIf = whatIf;
    }
}
