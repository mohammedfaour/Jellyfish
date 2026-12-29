package View;

import Model.PieceCharacter;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the pictures of the characters (bonus, FR-T-03 proposed). */
class CharacterArtTest {

    private static final List<Theme> THEMES = List.of(new WoodTheme(), new ForestTheme(), new BeachTheme());
    /** One piece on a square of the Easy board. */
    private static final int BIG = 40;
    /** One of two pieces that share a square of the Hard board. */
    private static final int SMALL = 16;

    private static BufferedImage draw(Theme theme, PieceCharacter character, PlayerColor color, int size,
                                      boolean highlighted) {
        BufferedImage image = new BufferedImage(size * 3, size * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        CharacterArt.piece(g, theme, character, color, new Rectangle(size, size, size, size), highlighted);
        g.dispose();
        return image;
    }

    /** Counts the clearly coloured pixels that look most like each player's colour. */
    private static int[] likePlayers(BufferedImage image, Theme theme) {
        int[] counts = new int[PlayerColor.values().length];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color pixel = new Color(image.getRGB(x, y), true);
                float[] hsb = hsb(pixel);
                if (pixel.getAlpha() < 200 || hsb[1] < 0.4 || hsb[2] < 0.25) {
                    continue;
                }
                int nearest = -1;
                float least = 0.07f; // the hues of two players are further apart than this
                for (PlayerColor color : PlayerColor.values()) {
                    float distance = Math.abs(hsb[0] - hsb(theme.playerColor(color))[0]);
                    distance = Math.min(distance, 1 - distance);
                    if (distance < least) {
                        least = distance;
                        nearest = color.ordinal();
                    }
                }
                if (nearest >= 0) {
                    counts[nearest]++;
                }
            }
        }
        return counts;
    }

    private static float[] hsb(Color color) {
        return Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
    }

    @ParameterizedTest
    @EnumSource(value = PieceCharacter.class, names = "PAWN", mode = EnumSource.Mode.EXCLUDE)
    void everyCharacterShowsThePlayersColourMoreThanAnyOther(PieceCharacter character) {
        for (Theme theme : THEMES) {
            for (PlayerColor own : PlayerColor.values()) {
                for (int size : new int[] {BIG, SMALL}) {
                    int[] counts = likePlayers(draw(theme, character, own, size, false), theme);
                    for (PlayerColor other : PlayerColor.values()) {
                        assertTrue(other == own || counts[own.ordinal()] > 1.5 * counts[other.ordinal()],
                                character + " of " + own + " in " + theme.id() + ", " + size + " pixels: "
                                        + counts[own.ordinal()] + " like " + own + ", " + counts[other.ordinal()]
                                        + " like " + other);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(PieceCharacter.class)
    void everyPieceStaysInItsSquare(PieceCharacter character) {
        for (boolean highlighted : new boolean[] {false, true}) {
            BufferedImage image = draw(THEMES.get(0), character, PlayerColor.RED, BIG, highlighted);
            int inside = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if (image.getRGB(x, y) >>> 24 > 0) {
                        assertTrue(x >= BIG - 1 && x <= 2 * BIG && y >= BIG - 1 && y <= 2 * BIG,
                                character + " paints at " + x + "," + y);
                        inside++;
                    }
                }
            }
            assertTrue(inside > BIG * BIG / 4, character + " is too small to see: " + inside + " pixels");
        }
    }

    @ParameterizedTest
    @EnumSource(PieceCharacter.class)
    void aPieceThatMayMoveHasARing(PieceCharacter character) {
        // The middle of the left edge belongs to the ring only.
        BufferedImage plain = draw(THEMES.get(0), character, PlayerColor.BLUE, BIG, false);
        BufferedImage ring = draw(THEMES.get(0), character, PlayerColor.BLUE, BIG, true);

        assertEquals(0, plain.getRGB(BIG + 2, BIG + BIG / 2) >>> 24);
        assertTrue(ring.getRGB(BIG + 2, BIG + BIG / 2) >>> 24 > 200);
    }

    @Test
    void thePawnIsLeftToTheTheme() {
        Graphics2D g = new BufferedImage(BIG, BIG, BufferedImage.TYPE_INT_ARGB).createGraphics();
        assertThrows(IllegalArgumentException.class, () -> CharacterArt.paint(g, PieceCharacter.PAWN, Color.RED,
                new Rectangle(0, 0, BIG, BIG), false));
    }
}
