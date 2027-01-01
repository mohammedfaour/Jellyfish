package View;

import Model.PlayerColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clips of the capture film (bonus, FR-TT-04 proposed). */
class CaptureClipTest {

    /** @return a small JPEG of one colour */
    static byte[] jpeg(Color color) {
        BufferedImage image = new BufferedImage(32, 16, BufferedImage.TYPE_INT_RGB);
        Graphics g = image.getGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 32, 16);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "jpg", out);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return out.toByteArray();
    }

    static byte[] join(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            out.writeBytes(part);
        }
        return out.toByteArray();
    }

    static Stream<String> pairs() {
        return Stream.of(PlayerColor.values()).flatMap(by -> Stream.of(PlayerColor.values())
                .filter(of -> of != by).map(of -> by + "-" + of));
    }

    @ParameterizedTest
    @MethodSource("pairs")
    void everyPairOfColoursHasAWholeClip(String pair) {
        String[] colours = pair.split("-");
        CaptureClip clip = CaptureClip.load(PlayerColor.valueOf(colours[0]), PlayerColor.valueOf(colours[1]))
                .orElseThrow();
        assertEquals(97, clip.size());
        for (int i = 0; i < clip.size(); i += 8) {
            BufferedImage picture = clip.picture(i);
            assertEquals(960, picture.getWidth());
            assertEquals(408, picture.getHeight());
            assertTrue(light(picture) > 15, "picture " + i + " of " + pair + " is black");
        }
    }

    private static double light(BufferedImage picture) {
        double sum = 0;
        int count = 0;
        for (int y = 0; y < picture.getHeight(); y += 8) {
            for (int x = 0; x < picture.getWidth(); x += 8) {
                int rgb = picture.getRGB(x, y);
                sum += ((rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255)) / 3.0;
                count++;
            }
        }
        return sum / count;
    }

    @Test
    void thePicturesAreFoundOneAfterTheOther() {
        CaptureClip clip = CaptureClip.of(join(jpeg(Color.RED), jpeg(Color.GREEN), jpeg(Color.BLUE))).orElseThrow();
        assertEquals(3, clip.size());
        assertEquals(0.1, clip.seconds(), 0.0001);
        assertEquals(255, new Color(clip.picture(0).getRGB(9, 9)).getRed(), 6);
        assertEquals(255, new Color(clip.picture(1).getRGB(9, 9)).getGreen(), 6);
        assertEquals(255, new Color(clip.picture(99).getRGB(9, 9)).getBlue(), 6);   // the last one stays
        assertEquals(255, new Color(clip.pictureAt(0.04).getRGB(9, 9)).getGreen(), 6);
    }

    @Test
    void aDamagedPictureKeepsTheOneBefore() {
        byte[] broken = {(byte) 0xFF, (byte) 0xD8, 1, 2, 3, (byte) 0xFF, (byte) 0xD9};
        CaptureClip clip = CaptureClip.of(join(jpeg(Color.RED), broken)).orElseThrow();
        BufferedImage first = clip.picture(0);
        assertNotNull(first);
        assertSame(first, clip.picture(1));
        assertNull(CaptureClip.of(broken).orElseThrow().picture(0));
    }

    @Test
    void aFileWithoutPicturesIsNoClip() {
        assertTrue(CaptureClip.of(new byte[0]).isEmpty());
        assertTrue(CaptureClip.of("no picture here".getBytes()).isEmpty());
        assertTrue(CaptureClip.load(PlayerColor.RED, PlayerColor.RED).isEmpty());
    }
}
