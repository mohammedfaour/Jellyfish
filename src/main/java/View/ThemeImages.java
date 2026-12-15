package View;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Loads the pictures that come inside the JAR ({@code /images/...}) for the themes'
 * backgrounds (FR-UI-09). Each picture is read once. A missing or damaged picture gives
 * an empty result, and the theme then draws its plain background instead.
 */
public final class ThemeImages {

    private static final Map<String, Optional<BufferedImage>> LOADED = new HashMap<>();

    private ThemeImages() {
    }

    /** @return the picture {@code /images/<file>}, or empty if it cannot be read */
    public static synchronized Optional<BufferedImage> get(String file) {
        return LOADED.computeIfAbsent(file, ThemeImages::read);
    }

    private static Optional<BufferedImage> read(String file) {
        try (InputStream in = ThemeImages.class.getResourceAsStream("/images/" + file)) {
            return in == null ? Optional.empty() : Optional.ofNullable(ImageIO.read(in));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /**
     * Draws the picture so it covers the whole area without being stretched: it is scaled
     * until both sides are filled, and the part that does not fit is cut off evenly.
     */
    public static void drawCover(Graphics2D g, BufferedImage image, int width, int height) {
        double scale = Math.max(width / (double) image.getWidth(), height / (double) image.getHeight());
        int w = (int) Math.ceil(image.getWidth() * scale);
        int h = (int) Math.ceil(image.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, (width - w) / 2, (height - h) / 2, w, h, null);
    }
}
