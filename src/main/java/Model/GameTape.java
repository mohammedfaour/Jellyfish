package Model;

import java.util.List;
import java.util.Optional;

/**
 * The record of a game: how it started and every action, with the fingerprint of the state
 * after each one (bonus, Time Travel, FR-TT-01 proposed). A tape never changes; it is taken
 * from a {@link RecordedGame} with {@link RecordedGame#tape()}.
 * <p>
 * <b>Memento pattern.</b> The tape is the memento of a game: {@link #replay(int)} gives back
 * the game exactly as it was after any number of actions, without the game having to show
 * its private fields. It keeps the inputs instead of copies of the state; the state is
 * rebuilt by playing the inputs again with the same seed.
 */
public final class GameTape {

    private final GameStart start;
    private final List<GameAction> actions;
    private final List<String> fingerprints;
    private final RecordedGame.WhatIf whatIf;

    /**
     * @param start        how the game was created
     * @param actions      the actions played, in order
     * @param fingerprints the state after each action; one per action
     * @param whatIf       where the game came from if it is a What-if branch, else null
     */
    GameTape(GameStart start, List<GameAction> actions, List<String> fingerprints,
             RecordedGame.WhatIf whatIf) {
        if (start == null || actions == null || fingerprints == null) {
            throw new IllegalArgumentException("start, actions and fingerprints must not be null");
        }
        if (fingerprints.size() != actions.size()) {
            throw new IllegalArgumentException(actions.size() + " actions but "
                    + fingerprints.size() + " fingerprints");
        }
        this.start = start;
        this.actions = List.copyOf(actions);
        this.fingerprints = List.copyOf(fingerprints);
        this.whatIf = whatIf;
    }

    /** @return how the game was created */
    public GameStart getStart() {
        return start;
    }

    /** @return every action, in order (read-only) */
    public List<GameAction> getActions() {
        return actions;
    }

    /** @return the number of actions; the steps of the game are 0 to this number */
    public int size() {
        return actions.size();
    }

    /**
     * @param step 1 to {@link #size()}
     * @return the fingerprint of the state after that many actions
     */
    public String fingerprintAfter(int step) {
        checkStep(step);
        if (step == 0) {
            throw new IllegalArgumentException("step 0 is the start; no action was played");
        }
        return fingerprints.get(step - 1);
    }

    /** @return where the game came from if it was a What-if branch; empty for a real game */
    public Optional<RecordedGame.WhatIf> getWhatIf() {
        return Optional.ofNullable(whatIf);
    }

    /**
     * Builds the game again and plays its first actions.
     *
     * @param step how many actions to play, 0 (the start) to {@link #size()}
     * @return a new game in the state after that many actions; it has no listeners and
     *         records its own actions, so it can be played on
     * @throws IllegalArgumentException if the step is out of range
     * @throws IllegalStateException    if an action cannot be played again (see {@link #verify})
     */
    public RecordedGame replay(int step) {
        checkStep(step);
        RecordedGame game = new RecordedGame(start);
        for (int i = 0; i < step; i++) {
            play(game, i);
        }
        return game;
    }

    /**
     * Plays the next action on a game that was replayed from this tape and is at the given
     * step. Used to move forward one step at a time without starting again.
     *
     * @param game a game built by {@link #replay} that has played {@code step} actions
     * @param step the number of actions it has played
     */
    void playNext(RecordedGame game, int step) {
        if (game.getActionCount() != step) {
            throw new IllegalArgumentException("the game is at step " + game.getActionCount()
                    + ", not " + step);
        }
        checkStep(step + 1);
        play(game, step);
    }

    private void play(RecordedGame game, int index) {
        try {
            actions.get(index).applyTo(game);
        } catch (RuntimeException e) {
            throw new IllegalStateException("action " + (index + 1) + " (" + actions.get(index)
                    + ") cannot be played again: " + e.getMessage(), e);
        }
    }

    /**
     * Plays the whole game again and compares the state after every action with the state
     * the real game had. Time Travel is only offered for a tape that passes (FR-TT-04
     * proposed), so the screen never shows a board that did not happen.
     *
     * @return 0 if every step matches, else the first step (1 or more) that does not
     */
    public int verify() {
        RecordedGame game;
        try {
            game = new RecordedGame(start);
        } catch (RuntimeException e) {
            return 1;
        }
        for (int i = 0; i < actions.size(); i++) {
            try {
                actions.get(i).applyTo(game);
            } catch (RuntimeException e) {
                return i + 1;
            }
            if (!GameFingerprint.of(game).equals(fingerprints.get(i))) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * Starts a What-if game: the real game up to a step, from where the players choose again
     * (FR-TT-03 proposed). The new game records its own actions and keeps the real winner
     * for the results screen.
     *
     * @param step            how many actions of this game to keep
     * @param realWinnerName  who won the real game (the first real game, for a What-if of a
     *                        What-if)
     * @param realWinnerColor the colour of that winner
     * @return a new game at that step
     * @throws IllegalArgumentException if the step is out of range or the winner is not named
     */
    public RecordedGame branch(int step, String realWinnerName, PlayerColor realWinnerColor) {
        RecordedGame.WhatIf origin = new RecordedGame.WhatIf(step, realWinnerName, realWinnerColor);
        RecordedGame game = replay(step);
        game.setWhatIf(origin);
        return game;
    }

    private void checkStep(int step) {
        if (step < 0 || step > actions.size()) {
            throw new IllegalArgumentException("step must be 0 to " + actions.size() + ": " + step);
        }
    }
}
