package View;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.InputStream;

/**
 * Plays one piece of {@link Music} again and again, quietly, under the game's sounds
 * (FR-UI-11, proposed). Switching to another piece stops the first one. If the computer
 * cannot play sound, nothing happens and the game works the same.
 */
final class BackgroundMusic {

    /** How much quieter than the file the music plays, so the game's sounds stand out. */
    static final float GAIN_DB = -6f;

    private Clip clip;
    private Music playing;

    /** Plays the piece in a loop; does nothing if it is already playing. */
    synchronized void play(Music music) {
        if (music == playing && clip != null && clip.isRunning()) {
            return;
        }
        stop();
        try (InputStream file = BackgroundMusic.class.getResourceAsStream("/sounds/" + music.getFile())) {
            if (file == null) {
                return;
            }
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(file))) {
                clip = AudioSystem.getClip();
                clip.open(stream);
            }
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), GAIN_DB));
            }
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            playing = music;
        } catch (Exception | LinkageError e) {
            stop(); // no music on this computer: the game works the same without it
        }
    }

    /** Stops the music and frees the sound device. */
    synchronized void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
        playing = null;
    }

    /** @return the piece playing now, or null */
    synchronized Music getPlaying() {
        return playing;
    }
}
