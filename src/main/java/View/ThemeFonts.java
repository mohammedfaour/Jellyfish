package View;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads the fonts that come inside the JAR ({@code /fonts/...ttf}), so every computer
 * shows the themes with the same letters (FR-UI-09). Each file is read once.
 * If a file is missing or damaged, a font of the same family that Java always has
 * (serif or sans serif) is used instead, and the game still works.
 */
public final class ThemeFonts {

    private static final Map<String, Font> LOADED = new HashMap<>();

    private ThemeFonts() {
    }

    /**
     * @param file     the font file inside {@code /fonts/}, for example "Rye-Regular.ttf"
     * @param fallback the logical font to use if the file cannot be read ({@link Font#SERIF}...)
     * @param style    {@link Font#PLAIN} or {@link Font#BOLD}, used only by the fallback
     * @param size     the size in points
     * @return the font, in the given size
     */
    public static synchronized Font get(String file, String fallback, int style, float size) {
        Font base = LOADED.computeIfAbsent(file, ThemeFonts::read);
        if (base == null) {
            LOADED.remove(file); // try again next time instead of keeping a failure
            return new Font(fallback, style, Math.round(size));
        }
        return base.deriveFont(size);
    }

    private static Font read(String file) {
        try (InputStream in = ThemeFonts.class.getResourceAsStream("/fonts/" + file)) {
            if (in == null) {
                return null;
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, in);
            // Text written as HTML finds fonts by name, so tell Java about this one.
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (IOException | FontFormatException e) {
            return null;
        }
    }
}
