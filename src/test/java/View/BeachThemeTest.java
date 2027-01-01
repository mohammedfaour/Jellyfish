package View;

import Model.PlayerColor;
import Model.QuestionLevel;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the Sea-and-beach theme (FR-UI-09): it draws every part, at every size. */
class BeachThemeTest {

    private static final Color EMPTY = new Color(1, 2, 3);

    private final BeachTheme theme = new BeachTheme();

    private static BufferedImage image(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(EMPTY);
        g.fillRect(0, 0, size, size);
        g.dispose();
        return image;
    }

    @Test
    void everyKindOfSquareIsDrawnAtSmallAndLargeSizes() {
        for (int size : new int[] {8, 20, 31, 64}) {
            for (SquareKind kind : SquareKind.values()) {
                BufferedImage image = image(size);
                Graphics2D g = image.createGraphics();
                theme.paintSquare(g, new SquareInfo(kind, PlayerColor.RED, QuestionLevel.MEDIUM, "?"),
                        new Rectangle(0, 0, size, size));
                g.dispose();
                assertFalse(EMPTY.equals(new Color(image.getRGB(size / 2, size / 2))),
                        kind + " at " + size + " px left the square empty");
            }
        }
    }

    @Test
    void aStartSquareShowsTheColourOfItsOwner() {
        BufferedImage image = image(40);
        Graphics2D g = image.createGraphics();
        theme.paintSquare(g, new SquareInfo(SquareKind.START, PlayerColor.GREEN, null, ""),
                new Rectangle(0, 0, 40, 40));
        g.dispose();

        assertEquals(theme.playerColor(PlayerColor.GREEN), new Color(image.getRGB(12, 30)));
    }

    @Test
    void aPieceIsDrawnOnlyInsideItsCell() {
        for (boolean highlighted : new boolean[] {false, true}) {
            BufferedImage image = image(60);
            Graphics2D g = image.createGraphics();
            theme.paintPiece(g, PlayerColor.BLUE, new Rectangle(15, 15, 30, 30), highlighted);
            g.dispose();
            for (int x = 0; x < 60; x++) {
                for (int y = 0; y < 60; y++) {
                    boolean inside = x >= 14 && x <= 45 && y >= 14 && y <= 45;
                    if (!inside) {
                        assertEquals(EMPTY, new Color(image.getRGB(x, y)),
                                "pixel (" + x + "," + y + ") outside the cell was painted");
                    }
                }
            }
        }
    }

    @Test
    void aPieceThatMayMoveGetsARingInTheSunColour() {
        BufferedImage image = image(60);
        Graphics2D g = image.createGraphics();
        theme.paintPiece(g, PlayerColor.RED, new Rectangle(0, 0, 60, 60), true);
        g.dispose();

        // the ring passes through the left middle of the cell
        assertEquals(BeachTheme.SUNNY, new Color(image.getRGB(4, 30)));
    }

    @Test
    void castlesTrianglesAndDoubleBlocksAreDrawnWithoutErrors() {
        BufferedImage image = image(240);
        Graphics2D g = image.createGraphics();
        for (PlayerColor color : PlayerColor.values()) {
            theme.paintCastle(g, color, new Rectangle(0, 0, 240, 240), 40);
            theme.paintCentreTriangle(g, color, new Polygon(new int[] {0, 100, 50}, new int[] {0, 0, 50}, 3));
        }
        theme.paintDoubleBlock(g, new Rectangle(10, 10, 40, 40));
        theme.paintSymbol(g, "⌂", new Rectangle(60, 60, 40, 40));
        theme.paintBackground(g, 240, 240);
        g.dispose();
    }

    @Test
    void theLightColourOfAPlayerIsLighterThanItsStrongColour() {
        for (PlayerColor color : PlayerColor.values()) {
            Color strong = theme.playerColor(color);
            Color light = theme.playerLight(color);
            assertTrue(light.getRed() + light.getGreen() + light.getBlue()
                    > strong.getRed() + strong.getGreen() + strong.getBlue(), color.name());
        }
    }

    @Test
    void theGameOffersThisThemeAfterTheWoodTheme() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (Theme t : ThemeManager.get().themes()) {
            ids.add(t.id());
        }
        assertEquals(java.util.List.of(WoodTheme.ID, ForestTheme.ID, BeachTheme.ID, JellyfishTheme.ID),
                ids);
        assertTrue(ids.contains(BeachTheme.ID));
    }

    @Test
    void theBackgroundPictureOfTheScreensIsInTheGame() {
        assertTrue(ThemeImages.get("beach.jpg").isPresent(), "beach.jpg is missing from the resources");
        BufferedImage screen = image(300);
        Graphics2D g = screen.createGraphics();
        theme.paintScreen(g, 300, 200);
        g.dispose();
        assertFalse(EMPTY.equals(new Color(screen.getRGB(150, 100))), "the screen was not painted");
    }

    @Test
    void theBoardFrameAndTheDiceAreDrawnWithoutErrors() {
        BufferedImage image = image(300);
        Graphics2D g = image.createGraphics();
        theme.paintBoardFrame(g, new Rectangle(30, 30, 240, 240));
        for (int value = 0; value <= 6; value++) {
            theme.paintDie(g, new Rectangle(0, 0, 40, 40), value, false);
            theme.paintDie(g, new Rectangle(50, 0, 40, 40), value, true);
        }
        theme.paintPanel(g, new Rectangle(0, 0, 200, 120));
        for (ButtonState state : ButtonState.values()) {
            theme.paintButton(g, new Rectangle(0, 0, 120, 44), true, state);
            theme.paintButton(g, new Rectangle(0, 50, 120, 44), false, state);
        }
        g.dispose();
        assertFalse(EMPTY.equals(new Color(image.getRGB(150, 150))), "the board inside the frame was not painted");
    }
}
