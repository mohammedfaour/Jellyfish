package View;

import Model.PlayerColor;
import Model.QuestionLevel;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The Classic theme must draw the board exactly as before themes were added (FR-UI-09):
 * each test draws one square on an image and checks the colour in its middle area.
 */
class ClassicThemeTest {

    private final ClassicTheme theme = new ClassicTheme();

    /** Draws the square on a 40 x 40 image and returns the colour of the pixel at (5, 5). */
    private Color drawn(SquareInfo square) {
        BufferedImage image = new BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        theme.paintSquare(g, square, new Rectangle(0, 0, 40, 40));
        g.dispose();
        return new Color(image.getRGB(5, 5));
    }

    @Test
    void aStartSquareIsDrawnInTheStrongColourOfItsOwner() {
        assertEquals(BoardColors.strong(PlayerColor.BLUE),
                drawn(new SquareInfo(SquareKind.START, PlayerColor.BLUE, null, "")));
    }

    @Test
    void aHomeSquareIsDrawnInTheLightColourOfItsOwner() {
        assertEquals(BoardColors.light(PlayerColor.GREEN),
                drawn(new SquareInfo(SquareKind.HOME, PlayerColor.GREEN, null, "")));
    }

    @Test
    void aHardQuestionSquareIsDrawnInTheHardQuestionColour() {
        assertEquals(BoardColors.question(QuestionLevel.HARD),
                drawn(new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.HARD, "?")));
    }

    @Test
    void aRegularSquareIsWhite() {
        assertEquals(Color.WHITE, drawn(new SquareInfo(SquareKind.REGULAR, null, null, null)));
    }

    @Test
    void aSquareWithoutAKindIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new SquareInfo(null, null, null, ""));
    }
}
