package View;

import Model.PlayerColor;
import View.board3d.Sprite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The jellyfish that are the pieces of the Jellyfish theme (bonus, FR-UI-09). */
class JellyfishArtTest {

    private static BufferedImage piece(PlayerColor color, int size, double zoom) {
        int pixels = (int) Math.round(size * zoom);
        BufferedImage image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.scale(zoom, zoom);
        JellyfishArt.piece(g, color, Color.GRAY, new Rectangle(0, 0, size, size), false);
        g.dispose();
        return image;
    }

    /** @return the average colour of the bell, the upper half of the piece */
    private static double[] bell(BufferedImage image) {
        double[] sum = new double[3];
        int count = 0;
        int size = image.getWidth();
        for (int x = size * 3 / 10; x < size * 7 / 10; x++) {
            for (int y = size / 6; y < size * 4 / 10; y++) {
                Color c = new Color(image.getRGB(x, y));
                sum[0] += c.getRed();
                sum[1] += c.getGreen();
                sum[2] += c.getBlue();
                count++;
            }
        }
        return new double[] {sum[0] / count, sum[1] / count, sum[2] / count};
    }

    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void everyColourHasItsFourPictures(PlayerColor color) {
        for (String view : new String[] {"board", "table", "home", "sea"}) {
            BufferedImage picture = JellyfishArt.picture(color, view).orElseThrow();
            assertTrue(picture.getColorModel().hasAlpha(), color + " " + view);
            assertEquals(0, picture.getRGB(0, 0) >>> 24, "the corner must be empty water");
        }
    }

    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void aJellyfishShowsTheColourOfItsPlayerAlsoWhenItIsSmall(PlayerColor color) {
        for (int size : new int[] {12, 24, 60}) {
            double[] c = bell(piece(color, size, 1));
            switch (color) {
                case RED -> assertTrue(c[0] > c[1] + 40 && c[0] > c[2] + 40, "size " + size);
                case GREEN -> assertTrue(c[1] > c[0] + 40 && c[1] > c[2] + 20, "size " + size);
                case YELLOW -> assertTrue(c[0] > c[2] + 40 && c[1] > c[2] + 40, "size " + size);
                case BLUE -> assertTrue(c[2] > c[0] + 40 && c[2] > c[1] + 20, "size " + size);
            }
        }
    }

    @Test
    void aJellyfishHasTheSamePlaceOnAnEnlargedScreen() {
        double[] normal = bell(piece(PlayerColor.RED, 60, 1));
        double[] enlarged = bell(piece(PlayerColor.RED, 60, 1.5));
        for (int i = 0; i < 3; i++) {
            assertEquals(normal[i], enlarged[i], 12);
        }
    }

    @Test
    void onTheTableTheCrownedJellyfishStandsExactlyWhereThePlainOneStood() {
        for (int resolution : new int[] {350, 700, 9000}) {
            Sprite plain = JellyfishArt.sprite(PlayerColor.BLUE, false, resolution).orElseThrow();
            Sprite crowned = JellyfishArt.sprite(PlayerColor.BLUE, true, resolution).orElseThrow();
            assertEquals(plain.anchorX, crowned.anchorX, 0.001);
            assertEquals(plain.anchorY, crowned.anchorY, 0.001);
            assertEquals(plain.pixelsPerUnit, crowned.pixelsPerUnit, 0.001);
            double wide = plain.image.getWidth() / plain.pixelsPerUnit;
            assertEquals(0.135, wide, 0.003, "the same size on the table in every sharpness");
        }
    }

    @Test
    void onlyTheJellyfishThemeChangesThePawnOfTheTable() {
        assertEquals(Board3DView.JELLYFISH, Board3DView.hatFor(JellyfishTheme.ID));
        for (String id : new String[] {WoodTheme.ID, ForestTheme.ID, BeachTheme.ID}) {
            assertTrue(Board3DView.hatFor(id) != Board3DView.JELLYFISH, id);
        }
    }
}
