package View;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.awt.GraphicsEnvironment;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Plays the background music and the short sounds of the game (FR-UI-11, proposed).
 * <ul>
 *   <li>Music and sounds can each be turned on and off; the choice is saved in the
 *       settings file and kept for next time.</li>
 *   <li>Sounds play on their own thread, so the game never waits for them.</li>
 *   <li>On a computer without sound (or in tests without a screen) nothing is played and
 *       nothing fails: the game works the same in silence.</li>
 * </ul>
 */
public final class SoundManager {

    static final String MUSIC_KEY = "music";
    static final String SOUNDS_KEY = "sounds";

    private static SoundManager instance;

    private final Path settingsFile;
    private final boolean canPlay;
    private final Map<String, byte[]> files = new java.util.HashMap<>();
    private final java.util.Random pick = new java.util.Random();
    private final BackgroundMusic music = new BackgroundMusic();
    private ExecutorService player;
    private boolean musicOn;
    private boolean soundsOn;
    private Music wanted = Music.GAME;

    /**
     * @param settingsFile where the choices are saved
     * @param canPlay      false to never play anything (used by tests)
     */
    SoundManager(Path settingsFile, boolean canPlay) {
        this.settingsFile = settingsFile;
        this.canPlay = canPlay;
        java.util.Properties settings = SettingsFile.load(settingsFile);
        musicOn = !"off".equals(settings.getProperty(MUSIC_KEY, "on").trim());
        soundsOn = !"off".equals(settings.getProperty(SOUNDS_KEY, "on").trim());
    }

    /** @return the sound manager of the running game */
    public static synchronized SoundManager get() {
        if (instance == null) {
            instance = new SoundManager(ThemeManager.defaultFile(), !GraphicsEnvironment.isHeadless());
        }
        return instance;
    }

    /** @return true if the background music is on */
    public synchronized boolean isMusicOn() {
        return musicOn;
    }

    /** @return true if the short sounds are on */
    public synchronized boolean isSoundsOn() {
        return soundsOn;
    }

    /** Turns the music on or off, saves the choice, and starts or stops the music. */
    public synchronized void setMusicOn(boolean on) {
        musicOn = on;
        SettingsFile.save(settingsFile, MUSIC_KEY, on ? "on" : "off");
        if (on) {
            playMusic(wanted);
        } else {
            background().execute(music::stop);
        }
    }

    /** Turns the short sounds on or off and saves the choice. */
    public synchronized void setSoundsOn(boolean on) {
        soundsOn = on;
        SettingsFile.save(settingsFile, SOUNDS_KEY, on ? "on" : "off");
    }

    /** Starts the music of the menus and the game, if music is on. */
    public void startMusic() {
        playMusic(Music.GAME);
    }

    /**
     * Switches the background music to this piece (if music is on). The music is loaded on
     * the sound thread, so the screen never waits for it.
     */
    public synchronized void playMusic(Music music) {
        wanted = music;
        if (musicOn && canPlay) {
            background().execute(() -> this.music.play(music));
        }
    }

    /** @return the piece that should play now (it plays only if music is on) */
    public synchronized Music getWantedMusic() {
        return wanted;
    }

    /**
     * Plays a short sound, if sounds are on. Returns at once.
     *
     * @return true if the sound was sent to be played
     */
    public synchronized boolean play(Sound sound) {
        if (!soundsOn || !canPlay) {
            return false;
        }
        java.util.List<String> names = sound.getFiles();
        String name = names.get(names.size() == 1 ? 0 : pick.nextInt(names.size()));
        byte[] data = files.computeIfAbsent(name, SoundManager::read);
        if (data == null) {
            return false;
        }
        background().execute(() -> playNow(data));
        return true;
    }

    /** @return the thread that loads and plays all sounds, made the first time it is needed */
    private synchronized ExecutorService background() {
        if (player == null) {
            player = Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "sounds");
                thread.setDaemon(true); // never keeps the program running
                return thread;
            });
        }
        return player;
    }

    private static void playNow(byte[] data) {
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(
                new BufferedInputStream(new ByteArrayInputStream(data)))) {
            Clip clip = AudioSystem.getClip();
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.open(stream);
            clip.start();
        } catch (Exception | LinkageError e) {
            // No sound device, or it is busy: the game goes on in silence.
        }
    }

    /** @return the bytes of a sound file in the JAR, or null if it is missing */
    static byte[] read(Sound sound) {
        return read(sound.getFile());
    }

    /** @return the bytes of a file in {@code /sounds/} inside the JAR, or null if it is missing */
    static byte[] read(String file) {
        try (InputStream in = SoundManager.class.getResourceAsStream("/sounds/" + file)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }
}
