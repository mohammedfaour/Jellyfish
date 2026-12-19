package View;

import Model.Game;
import Model.GameListener;
import Model.MoveResult;
import Model.Player;
import Model.QuestionEffectResult;
import Model.RollResult;
import Model.SurpriseResult;

/**
 * Plays a sound for what happens in the game (FR-UI-11, proposed).
 * <p>
 * <b>Observer pattern:</b> like the board and the side panel, it listens to the
 * {@link Game} and reacts to each event; the game does not know that sounds exist.
 * The sound of a question's answer is played by the question window, at the moment the
 * answer is shown.
 */
public class SoundEffects implements GameListener {

    private final SoundManager sounds;

    public SoundEffects(SoundManager sounds) {
        this.sounds = sounds;
    }

    @Override
    public void diceRolled(Game game, RollResult roll) {
        sounds.play(Sound.DICE);
    }

    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
            sounds.play(Sound.SURPRISE);
        } else {
            sounds.play(result.capturedAny() ? Sound.CAPTURE : Sound.MOVE);
        }
    }

    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        if (result.capturedAny()) {
            sounds.play(Sound.CAPTURE);
        }
    }

    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        sounds.play(Sound.SURPRISE);
    }

    @Override
    public void gameOver(Game game) {
        sounds.play(Sound.WIN);
    }
}
