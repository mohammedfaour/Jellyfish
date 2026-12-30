package View.board3d;

import Model.PieceCharacter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the characters as pieces of the 3D table (bonus, FR-T-03 proposed). */
class CharacterScenesTest {

    /** The colours of the pieces on the 3D table: red, green, yellow, blue. */
    private static final double[][] PLAYERS = {
        {0.50, 0.035, 0.02}, {0.035, 0.22, 0.05}, {0.72, 0.42, 0.02}, {0.02, 0.09, 0.38}};
    private static final float[] HUES = {0.01f, 0.35f, 0.14f, 0.61f};

    private static Sprite draw(PieceCharacter character, double[] colour, double theta) {
        Camera3D camera = new Camera3D(theta, 34, 3.4, 2.3, 100, 100);
        return Sprite.render(CharacterScenes.of(character, colour, theta), camera, 400, 0.065, 0, 0.23);
    }

    /** Counts the clearly coloured pixels that look most like each player's colour. */
    private static int[] likePlayers(BufferedImage image) {
        int[] counts = new int[HUES.length];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color pixel = new Color(image.getRGB(x, y), true);
                float[] hsb = Color.RGBtoHSB(pixel.getRed(), pixel.getGreen(), pixel.getBlue(), null);
                if (pixel.getAlpha() < 200 || hsb[1] < 0.4 || hsb[2] < 0.25) {
                    continue;
                }
                for (int i = 0; i < HUES.length; i++) {
                    float distance = Math.abs(hsb[0] - HUES[i]);
                    if (Math.min(distance, 1 - distance) < 0.06) {
                        counts[i]++;
                    }
                }
            }
        }
        return counts;
    }

    private static BufferedImage smaller(BufferedImage image, int times) {
        BufferedImage small = new BufferedImage(image.getWidth() / times, image.getHeight() / times,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, small.getWidth(), small.getHeight(), null);
        g.dispose();
        return small;
    }

    /** FR-UI-07: near and far, and from every player's side. */
    @ParameterizedTest
    @EnumSource(value = PieceCharacter.class, names = "PAWN", mode = EnumSource.Mode.EXCLUDE)
    void everyCharacterShowsThePlayersColourMoreThanAnyOther(PieceCharacter character) {
        for (int own = 0; own < PLAYERS.length; own++) {
            for (double theta : new double[] {0, 90, 180, 270}) {
                BufferedImage near = draw(character, PLAYERS[own], theta).image;
                for (BufferedImage image : new BufferedImage[] {near, smaller(near, 2)}) {
                    int[] counts = likePlayers(image);
                    for (int other = 0; other < PLAYERS.length; other++) {
                        assertTrue(other == own || counts[own] > 1.5 * counts[other], character + " of player " + own
                                + " from " + theta + " degrees: " + counts[own] + " own, " + counts[other]
                                + " like player " + other);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = PieceCharacter.class, names = "PAWN", mode = EnumSource.Mode.EXCLUDE)
    void noPartOfACharacterIsCutOffAtTheEdgeOfItsPicture(PieceCharacter character) {
        for (double theta = 0; theta < 360; theta += 45) {
            BufferedImage image = draw(character, PLAYERS[0], theta).image;
            int w = image.getWidth(), h = image.getHeight();
            for (int i = 0; i < Math.max(w, h); i++) {
                int x = Math.min(i, w - 1), y = Math.min(i, h - 1);
                assertEquals(0, (image.getRGB(x, 0) | image.getRGB(x, h - 1) | image.getRGB(0, y)
                        | image.getRGB(w - 1, y)) >>> 24, character + " from " + theta + " degrees");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = PieceCharacter.class, names = "PAWN", mode = EnumSource.Mode.EXCLUDE)
    void theStarStandsOnTheHead(PieceCharacter character) {
        Shader.Sdf figure = CharacterScenes.of(character, PLAYERS[0], 0);
        Shader.Sdf star = CharacterScenes.star(character, 0);
        double middle = CharacterScenes.starHeight(character);
        Shader.Hit hit = new Shader.Hit();

        assertTrue(star.map(0, 0, middle, hit) < 0, "the star is where it says");
        assertTrue(star.map(0, 0, middle + CharacterScenes.STAR_REACH, hit) > 0, "and as big as it says");
        assertTrue(figure.map(0, 0, middle, hit) > 0, "the middle of the star is not hidden in the head");
        assertTrue(figure.map(0, 0, middle - CharacterScenes.STAR_REACH, hit) < 0.01, "it does not float in the air");
    }

    @Test
    void thePawnIsNotACharacterOfThisClass() {
        assertThrows(IllegalArgumentException.class, () -> CharacterScenes.of(PieceCharacter.PAWN, PLAYERS[0], 0));
        assertThrows(IllegalArgumentException.class, () -> CharacterScenes.star(PieceCharacter.PAWN, 0));
    }
}
