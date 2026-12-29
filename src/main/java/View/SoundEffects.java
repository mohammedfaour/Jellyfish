package View;

import Model.Game;
import Model.GameListener;
import Model.MoveResult;
import Model.Player;
import Model.QuestionEffectResult;
import Model.RollResult;
import Model.SurpriseResult;

import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * Plays a sound for what happens in the game (FR-UI-11, proposed).
 * <p>
 * <b>Observer pattern:</b> like the board and the side panel, it listens to the
 * {@link Game} and reacts to each event; the game does not know that sounds exist.
 * The sound of a question's answer is played by the question window, at the moment the
 * answer is shown.
 * <p>
 * Sounds that belong to the end of a move (a capture, a piece reaching home, the next
 * player's turn) wait until the piece has landed on the board, so what is heard matches
 * what is seen.
 */
public class SoundEffects implements GameListener {

    /** When the 6 is heard after the throw: the die has stopped by then. */
    static final int SIX_DELAY_MS = 650;
    /** How long after the last sound of a turn the next player's bell rings. */
    static final int TURN_GAP_MS = 450;
    /** When the turn passes because no piece can move, after the throw. */
    static final int NO_MOVE_TURN_MS = 1100;

    /** Runs something a little later (a Swing timer in the game, at once in tests). */
    interface Later {
        void after(int millis, Runnable action);
    }

    private final Consumer<Sound> play;
    private final ToIntFunction<MoveResult> landing;
    private final Later later;
    /** The player whose turn it was at the last event, or null before the first one. */
    private Player lastPlayer;

    /** Sounds with no waiting for the board (pieces land at once). */
    public SoundEffects(SoundManager sounds) {
        this(sounds, result -> 0);
    }

    /**
     * @param sounds  where the sounds are played
     * @param landing how long the board takes to move a piece (milliseconds)
     */
    public SoundEffects(SoundManager sounds, ToIntFunction<MoveResult> landing) {
        this(sounds::play, landing, SoundEffects::swingLater);
    }

    SoundEffects(Consumer<Sound> play, ToIntFunction<MoveResult> landing, Later later) {
        this.play = play;
        this.landing = landing;
        this.later = later;
    }

    private static void swingLater(int millis, Runnable action) {
        if (millis <= 0) {
            action.run();
            return;
        }
        javax.swing.Timer timer = new javax.swing.Timer(millis, e -> action.run());
        timer.setRepeats(false);
        timer.start();
    }

    private void playLater(int millis, Sound sound) {
        later.after(millis, () -> play.accept(sound));
    }

    @Override
    public void diceRolled(Game game, RollResult roll) {
        if (lastPlayer == null) {
            lastPlayer = roll.player();
        }
        play.accept(Sound.DICE);
        if (roll.value() == 6) {
            playLater(SIX_DELAY_MS, Sound.SIX);
        }
        turnPassed(game, NO_MOVE_TURN_MS);
    }

    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        if (lastPlayer == null) {
            lastPlayer = mover;
        }
        int land = Math.max(0, landing.applyAsInt(result));
        int end = land;
        if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
            play.accept(Sound.SURPRISE);
        } else {
            play.accept(Sound.MOVE);
            if (result.capturedAny()) {
                playLater(land, Sound.CAPTURE);
                end = land + 500;
            }
            if (result.finished()) {
                playLater(land + (result.capturedAny() ? 350 : 0), Sound.PIECE_HOME);
                end = land + 700;
            }
        }
        turnPassed(game, end + TURN_GAP_MS);
    }

    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        if (result.capturedAny()) {
            play.accept(Sound.CAPTURE);
        }
        turnPassed(game, 900);
    }

    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        play.accept(Sound.SURPRISE);
        turnPassed(game, 1200);
    }

    @Override
    public void gameOver(Game game) {
        play.accept(Sound.WIN);
    }

    /** Rings the bell if the turn has gone to another player (not after a 6, not at the end). */
    private void turnPassed(Game game, int millis) {
        Player now = game.getCurrentPlayer();
        if (game.isOver() || now == null) {
            return;
        }
        if (lastPlayer != null && now != lastPlayer) {
            playLater(millis, Sound.TURN);
        }
        lastPlayer = now;
    }
}
