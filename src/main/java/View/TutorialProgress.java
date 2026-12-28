package View;

import java.nio.file.Path;

/**
 * Remembers whether "How to play" was already seen (bonus), in the settings file next to the
 * JAR, so the tutorial opens by itself only the first time the game is opened.
 */
public final class TutorialProgress {

    /** The key in the settings file. */
    static final String SEEN_KEY = "tutorialSeen";

    private final Path settingsFile;

    /** @param settingsFile the settings file ({@link ThemeManager#defaultFile()} in the game) */
    public TutorialProgress(Path settingsFile) {
        this.settingsFile = settingsFile;
    }

    /** @return the progress kept in the settings file of the running game */
    public static TutorialProgress forGame() {
        return new TutorialProgress(ThemeManager.defaultFile());
    }

    /** @return true if the tutorial was closed once (with Skip or at its end) */
    public boolean isSeen() {
        return Boolean.parseBoolean(SettingsFile.load(settingsFile).getProperty(SEEN_KEY, "false").trim());
    }

    /** Remembers that the tutorial was seen; the other settings are kept. */
    public void markSeen() {
        SettingsFile.save(settingsFile, SEEN_KEY, "true");
    }
}
