package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.Color;

/** The colours used to draw the board, the pieces and the legend, kept in one place. */
public final class BoardColors {

    public static final Color BOARD_BACKGROUND = new Color(250, 250, 245);
    public static final Color GRID_LINE = new Color(90, 90, 90);
    public static final Color PROTECTION = new Color(190, 190, 190);
    public static final Color SYMBOL = new Color(40, 40, 40);
    /** Surprise squares (FR-B-09). */
    public static final Color SURPRISE = new Color(186, 160, 230);

    private BoardColors() {
    }

    /** @return the strong colour of a player (pieces, start squares, castle frame) */
    public static Color strong(PlayerColor color) {
        switch (color) {
            case RED:
                return new Color(214, 48, 49);
            case GREEN:
                return new Color(39, 174, 96);
            case YELLOW:
                return new Color(241, 196, 15);
            case BLUE:
            default:
                return new Color(41, 128, 185);
        }
    }

    /** @return a light version of the player's colour (castle and home path background) */
    public static Color light(PlayerColor color) {
        Color c = strong(color);
        return new Color((c.getRed() + 255 * 2) / 3, (c.getGreen() + 255 * 2) / 3,
                (c.getBlue() + 255 * 2) / 3);
    }

    /**
     * @return the colour of a Question square of this level: green for Easy, yellow for
     *         Medium, red for Hard (FR-B-09)
     */
    public static Color question(QuestionLevel level) {
        switch (level) {
            case EASY:
                return new Color(129, 212, 140);
            case MEDIUM:
                return new Color(255, 226, 110);
            case HARD:
            default:
                return new Color(240, 128, 128);
        }
    }
}
