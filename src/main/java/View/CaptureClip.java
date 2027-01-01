package View;

import Model.PlayerColor;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The short film of a capture (bonus, FR-TT-04 proposed): one for every pair of colours, in
 * {@code /clips/} inside the JAR, e.g. {@code red-blue.mjpg} for Red captures Blue.
 * <p>
 * Java has no video player of its own, so a clip is a file of JPEG pictures, one after the
 * other (Motion JPEG). Only the picture that is shown is unpacked, so a clip needs little
 * memory.
 */
final class CaptureClip {

    /** Pictures per second. */
    static final int FPS = 30;

    private final byte[] data;
    /** Where each picture starts; the last entry is the end of the last picture. */
    private final List<Integer> starts;
    private BufferedImage shown;
    private int shownIndex = -1;

    private CaptureClip(byte[] data, List<Integer> starts) {
        this.data = data;
        this.starts = starts;
    }

    /** @return the file name of the clip for these two colours */
    static String fileName(PlayerColor by, PlayerColor of) {
        return (by.name() + "-" + of.name()).toLowerCase(Locale.ROOT) + ".mjpg";
    }

    /** @return the clip of this pair of colours, or empty if it is missing or damaged */
    static Optional<CaptureClip> load(PlayerColor by, PlayerColor of) {
        try (InputStream in = CaptureClip.class.getResourceAsStream("/clips/" + fileName(by, of))) {
            return in == null ? Optional.empty() : of(in.readAllBytes());
        } catch (IOException e) {
            return Optional.empty(); // the capture is then shown without the film
        }
    }

    /**
     * Finds the pictures. A JPEG starts with the bytes FF D8 and ends with FF D9; inside the
     * picture data an FF is always followed by 00 or a restart mark, so the end is never
     * found by mistake.
     *
     * @param data JPEG pictures, one after the other
     * @return the clip, or empty if there is no complete picture
     */
    static Optional<CaptureClip> of(byte[] data) {
        List<Integer> starts = new ArrayList<>();
        int start = -1;
        int end = 0;
        for (int i = 0; i + 1 < data.length; i++) {
            if ((data[i] & 0xFF) != 0xFF) {
                continue;
            }
            int mark = data[i + 1] & 0xFF;
            if (mark == 0xD8 && start < 0) {
                start = i;
            } else if (mark == 0xD9 && start >= 0) {
                starts.add(start);
                start = -1;
                end = i + 2;
            }
        }
        if (starts.isEmpty()) {
            return Optional.empty();
        }
        starts.add(end);
        return Optional.of(new CaptureClip(data, starts));
    }

    /** @return the number of pictures */
    int size() {
        return starts.size() - 1;
    }

    /** @return how long the clip is, in seconds */
    double seconds() {
        return size() / (double) FPS;
    }

    /**
     * @param index 0 to size() - 1; an index outside gives the first or last picture
     * @return the picture, or the one before it if this one is damaged (null if none was good)
     */
    BufferedImage picture(int index) {
        int wanted = Math.max(0, Math.min(size() - 1, index));
        if (wanted != shownIndex) {
            int from = starts.get(wanted);
            try {
                BufferedImage read = ImageIO.read(new MemoryCacheImageInputStream(
                        new ByteArrayInputStream(data, from, starts.get(wanted + 1) - from)));
                shown = read == null ? shown : read;
            } catch (IOException | RuntimeException e) {
                // a damaged picture: the one before it stays on the screen
            }
            shownIndex = wanted;
        }
        return shown;
    }

    /** @return the picture at this time of the clip, in seconds */
    BufferedImage pictureAt(double seconds) {
        return picture((int) Math.floor(seconds * FPS));
    }
}
