package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;

/**
 * A look of the game that the player can choose (FR-UI-09).
 * <p>
 * <b>Strategy pattern.</b> {@link BoardView} does not know how a square, a castle or a
 * piece looks: it asks the current theme to draw it. Each theme (for example
 * {@link WoodTheme}, {@link ForestTheme} or {@link BeachTheme}) is one strategy, and {@link ThemeManager} decides which one is in
 * use. Adding a theme means adding a class - the board view does not change.
 * <p>
 * Every method draws inside the bounds it is given, in board coordinates.
 * <p>
 * The screens around the board (menu, setup, side panel, dialogs) take their colours,
 * fonts, panels and buttons from the theme too. Those methods have a plain default, so a
 * theme only overrides what it wants to change.
 */
public interface Theme {

    /** @return a short id that is saved in the settings file, for example "forest" */
    String id();

    /** @return the name the player sees, for example "Forest" */
    String displayName();

    /** Fills the whole board panel before anything else is drawn. */
    void paintBackground(Graphics2D g, int width, int height);

    /**
     * Draws a castle of a colour.
     *
     * @param area the castle, 6 x 6 cells
     * @param cell the size of one cell in pixels
     */
    void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell);

    /** Draws one square of the route or of a home path, with its symbol. */
    void paintSquare(Graphics2D g, SquareInfo square, Rectangle bounds);

    /** Draws the finish triangle of a colour in the centre of the board. */
    void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle);

    /** Draws a symbol in the middle of a cell (used for the finish marks in the centre). */
    void paintSymbol(Graphics2D g, String symbol, Rectangle bounds);

    /**
     * Draws a piece.
     *
     * @param highlighted true if the current player may move this piece now
     */
    void paintPiece(Graphics2D g, PlayerColor color, Rectangle bounds, boolean highlighted);

    /** Marks a square that holds a Double Block (FR-M-06, FR-UI-07). */
    void paintDoubleBlock(Graphics2D g, Rectangle bounds);

    /** @return the strong colour of a player in this theme (labels outside the board) */
    Color playerColor(PlayerColor color);

    /** @return a light version of the player's colour in this theme */
    Color playerLight(PlayerColor color);

    /** @return the colour of a Question square of this level in this theme */
    Color questionColor(QuestionLevel level);

    // ------------------------------------------------------------------ game screen (defaults)

    /**
     * Draws what lies under the board on the game screen, around the squares: a frame
     * that is a little bigger than the board.
     *
     * @param board the area of the squares (the 15, 17 or 19 cells)
     */
    default void paintBoardFrame(Graphics2D g, Rectangle board) {
        int margin = 6;
        g.setColor(new Color(250, 250, 245));
        g.fillRect(board.x - margin, board.y - margin, board.width + 2 * margin, board.height + 2 * margin);
        g.setColor(new Color(150, 150, 150));
        g.drawRect(board.x - margin, board.y - margin, board.width + 2 * margin, board.height + 2 * margin);
    }

    /**
     * Draws a die.
     *
     * @param value      the value shown, or 0 before the first roll
     * @param multiplier true for the Boost or UltraBoost die: it shows its number, not dots
     */
    default void paintDie(Graphics2D g, Rectangle bounds, int value, boolean multiplier) {
        DieDrawing.paint(g, bounds, value, multiplier,
                multiplier ? new Color(255, 236, 179) : Color.WHITE, new Color(60, 60, 60),
                new Color(40, 40, 40), bodyFont(Font.BOLD, bounds.height * 0.5f), 0);
    }

    // ------------------------------------------------------------------ screens (defaults)

    /** Fills the background of a whole screen (menu, setup ...). */
    default void paintScreen(Graphics2D g, int width, int height) {
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, width, height);
    }

    /** Draws a panel (a card that holds a form or a list) on a screen. */
    default void paintPanel(Graphics2D g, Rectangle bounds) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(bounds.x, bounds.y,
                bounds.width - 1, bounds.height - 1, 12, 12);
        g.setColor(panelBackground());
        g.fill(shape);
        g.setColor(new Color(210, 214, 220));
        g.draw(shape);
    }

    /**
     * Draws the body of a button (not its text).
     *
     * @param primary true for the main action of a screen, such as "Start Game"
     */
    default void paintButton(Graphics2D g, Rectangle bounds, boolean primary, ButtonState state) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(bounds.x + 1, bounds.y + 1,
                bounds.width - 3, bounds.height - 3, 10, 10);
        Color fill = primary ? new Color(41, 128, 185) : Color.WHITE;
        if (state == ButtonState.HOVER) {
            fill = primary ? fill.brighter() : new Color(236, 241, 247);
        } else if (state == ButtonState.PRESSED) {
            fill = primary ? fill.darker() : new Color(220, 228, 238);
        } else if (state == ButtonState.DISABLED) {
            fill = new Color(232, 232, 232);
        }
        g.setColor(fill);
        g.fill(shape);
        g.setColor(state == ButtonState.DISABLED ? new Color(200, 200, 200) : new Color(120, 130, 140));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(shape);
        g.setStroke(new BasicStroke(1f));
    }

    /** @return the colour of a button's text */
    default Color buttonText(boolean primary, ButtonState state) {
        if (state == ButtonState.DISABLED) {
            return new Color(150, 150, 150);
        }
        return primary ? Color.WHITE : new Color(40, 40, 40);
    }

    /** @return how far the text of a pressed button moves down, in pixels */
    default int pressedTextShift() {
        return 0;
    }

    /** @return the colour of text written straight on a screen's background */
    default Color screenText() {
        return new Color(40, 40, 40);
    }

    /** @return the background of text fields and drop-down lists */
    default Color fieldBackground() {
        return Color.WHITE;
    }

    /** @return the colour of the frame around text fields and drop-down lists */
    default Color fieldBorder() {
        return new Color(150, 156, 165);
    }

    /** @return the colour of a panel's background */
    default Color panelBackground() {
        return Color.WHITE;
    }

    /** @return the colour of text written on a panel */
    default Color panelText() {
        return new Color(40, 40, 40);
    }

    /** @return the colour of error messages */
    default Color errorText() {
        return new Color(190, 30, 30);
    }

    /** @return the colour of the keyboard-focus ring and other highlights */
    default Color accent() {
        return new Color(41, 128, 185);
    }

    /** @return the font of titles */
    default Font titleFont(float size) {
        return new Font("Arial", Font.BOLD, Math.round(size));
    }

    /**
     * @param style {@link Font#PLAIN} or {@link Font#BOLD}
     * @return the font of ordinary text, labels and buttons
     */
    default Font bodyFont(int style, float size) {
        return new Font("Arial", style, Math.round(size));
    }
}
