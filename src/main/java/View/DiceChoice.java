package View;

import java.nio.file.Path;

/**
 * Keeps the dice design that the players chose (bonus, FR-UI-12 proposed). It is saved in the
 * settings file next to the JAR, like the theme, so the next game starts with the same dice. If
 * the file is missing or names a design that does not exist, the classic dice are used.
 */
public final class DiceChoice {

    /** The key of the chosen design in the settings file. */
    static final String DICE_KEY = "dice";

    private static DiceChoice instance;

    private final Path settingsFile;
    private DiceDesign current;

    /** @param settingsFile where the choice is saved */
    public DiceChoice(Path settingsFile) {
        this.settingsFile = settingsFile;
        this.current = DiceDesign.byId(SettingsFile.load(settingsFile).getProperty(DICE_KEY, "").trim());
    }

    /** @return the choice of the running game */
    public static synchronized DiceChoice get() {
        if (instance == null) {
            instance = new DiceChoice(ThemeManager.defaultFile());
        }
        return instance;
    }

    /** @return the design in use now */
    public DiceDesign current() {
        return current;
    }

    /** Uses this design from now on and saves the choice. */
    public void select(DiceDesign design) {
        if (design == null) {
            throw new IllegalArgumentException("a dice design is needed");
        }
        if (design != current) {
            current = design;
            SettingsFile.save(settingsFile, DICE_KEY, design.id());
        }
    }
}
