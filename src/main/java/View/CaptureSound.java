package View;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.awt.GraphicsEnvironment;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The sound of a capture film (bonus, FR-TT-04 proposed). Unlike the short sounds of the
 * game it can be stopped, because the film can be skipped. It follows the same switch as the
 * other sounds, and a computer without sound plays the film in silence.
 * <p>
 * The sound is loaded and played on its own thread, so the picture never waits for it.
 */
final class CaptureSound {

    static final String FILE = "/clips/capture.wav";

    private ExecutorService thread;
    private Clip clip; // used only on the sound thread

    /** Loads the sound while the screen goes dark, so that it starts exactly with the film. */
    void prepare() {
        if (GraphicsEnvironment.isHeadless() || !SoundManager.get().isSoundsOn()) {
            return;
        }
        if (thread == null) {
            thread = Executors.newSingleThreadExecutor(task -> {
                Thread made = new Thread(task, "capture sound");
                made.setDaemon(true); // never keeps the program running
                return made;
            });
        }
        thread.execute(this::load);
    }

    /** Starts the sound, if it was prepared. */
    void start() {
        if (thread != null) {
            thread.execute(() -> {
                if (clip != null) {
                    clip.start();
                }
            });
        }
    }

    /** Ends the sound now. */
    void stop() {
        if (thread != null) {
            thread.execute(this::close);
        }
    }

    private void load() {
        close();
        try (InputStream file = CaptureSound.class.getResourceAsStream(FILE)) {
            if (file == null) {
                return;
            }
            try (AudioInputStream sound = AudioSystem.getAudioInputStream(new BufferedInputStream(file))) {
                Clip made = AudioSystem.getClip();
                made.open(sound);
                made.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        made.close(); // played to the end: give the sound card back
                    }
                });
                clip = made;
            }
        } catch (Exception e) {
            clip = null; // no sound card, or it is busy: the film is shown in silence
        }
    }

    private void close() {
        if (clip != null) {
            clip.close();
            clip = null;
        }
    }
}
