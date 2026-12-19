package View;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The small settings file next to the JAR ({@code settings.properties}) that keeps the
 * player's choices: the theme (FR-UI-09) and music and sounds on or off (FR-UI-11,
 * proposed). Each setting is saved without losing the others. If the file is missing or
 * damaged, every setting has its default and the game still starts.
 */
final class SettingsFile {

    private SettingsFile() {
    }

    /** @return the settings in the file, or none if it is missing or cannot be read */
    static Properties load(Path file) {
        Properties settings = new Properties();
        if (file == null || !Files.isRegularFile(file)) {
            return settings;
        }
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            settings.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return new Properties(); // damaged file: start with the defaults
        }
        return settings;
    }

    /**
     * Saves one setting and keeps the others. If the file cannot be written the game goes
     * on without saving.
     */
    static void save(Path file, String key, String value) {
        if (file == null) {
            return;
        }
        Properties settings = load(file);
        settings.setProperty(key, value);
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            settings.store(out, "Jellyfish Ludo settings");
        } catch (IOException e) {
            System.err.println("Cannot save the setting " + key + ": " + e.getMessage());
        }
    }
}
