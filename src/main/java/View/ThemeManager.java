package View;

import Model.QuestionRepository;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Keeps the theme the player chose (FR-UI-09).
 * <ul>
 *   <li>The first theme in the list is the default.</li>
 *   <li>The choice is saved in a small settings file next to the JAR
 *       ({@value #FILE_NAME}), so the game opens with the same theme next time.</li>
 *   <li>If the file is missing, damaged or names a theme that does not exist, the
 *       default theme is used and the game still starts.</li>
 *   <li><b>Observer pattern:</b> views register a listener and draw themselves again
 *       when the theme changes.</li>
 * </ul>
 */
public final class ThemeManager {

    /** The settings file of the running program. */
    public static final String FILE_NAME = "settings.properties";
    /** The key of the chosen theme in the settings file. */
    static final String THEME_KEY = "theme";

    private static ThemeManager instance;

    private final Map<String, Theme> themes = new LinkedHashMap<>();
    private final Path settingsFile;
    private final List<Consumer<Theme>> listeners = new CopyOnWriteArrayList<>();
    private Theme current;

    /**
     * @param themes       the themes the player can choose from; the first is the default
     * @param settingsFile where the choice is saved
     */
    public ThemeManager(List<Theme> themes, Path settingsFile) {
        if (themes == null || themes.isEmpty()) {
            throw new IllegalArgumentException("at least one theme is needed");
        }
        for (Theme theme : themes) {
            if (this.themes.putIfAbsent(theme.id(), theme) != null) {
                throw new IllegalArgumentException("two themes have the id " + theme.id());
            }
        }
        this.settingsFile = settingsFile;
        this.current = loadSavedTheme();
    }

    /** @return the manager of the running game, with all built-in themes */
    public static synchronized ThemeManager get() {
        if (instance == null) {
            instance = new ThemeManager(List.of(new WoodTheme(), new ClassicTheme()), defaultFile());
        }
        return instance;
    }

    /** @return the settings file next to the JAR (or in the working folder in the IDE) */
    public static Path defaultFile() {
        return QuestionRepository.defaultFile().resolveSibling(FILE_NAME);
    }

    /** @return the theme in use now */
    public Theme current() {
        return current;
    }

    /** @return all themes, the default first */
    public List<Theme> themes() {
        return new ArrayList<>(themes.values());
    }

    /**
     * Switches to another theme, saves the choice and tells every listener.
     * Choosing the theme that is already in use changes nothing.
     *
     * @throws IllegalArgumentException if no theme has this id
     */
    public void select(String id) {
        Theme theme = themes.get(id);
        if (theme == null) {
            throw new IllegalArgumentException("unknown theme: " + id);
        }
        if (theme == current) {
            return;
        }
        current = theme;
        save();
        for (Consumer<Theme> listener : listeners) {
            listener.accept(theme);
        }
    }

    /** @param listener called with the new theme every time the theme changes */
    public void addListener(Consumer<Theme> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<Theme> listener) {
        listeners.remove(listener);
    }

    private Theme defaultTheme() {
        return themes.values().iterator().next();
    }

    /** @return the saved theme, or the default one if there is no valid saved choice */
    private Theme loadSavedTheme() {
        if (settingsFile == null || !Files.isRegularFile(settingsFile)) {
            return defaultTheme();
        }
        Properties settings = new Properties();
        try (Reader in = Files.newBufferedReader(settingsFile, StandardCharsets.UTF_8)) {
            settings.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return defaultTheme(); // damaged file: start with the default look
        }
        Theme saved = themes.get(settings.getProperty(THEME_KEY, "").trim());
        return saved == null ? defaultTheme() : saved;
    }

    /** Saves the choice; if the file cannot be written the game goes on without saving. */
    private void save() {
        if (settingsFile == null) {
            return;
        }
        Properties settings = new Properties();
        settings.setProperty(THEME_KEY, current.id());
        try (Writer out = Files.newBufferedWriter(settingsFile, StandardCharsets.UTF_8)) {
            settings.store(out, "Jellyfish Ludo settings");
        } catch (IOException e) {
            System.err.println("Cannot save the theme choice: " + e.getMessage());
        }
    }
}
