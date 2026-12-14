package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;

/**
 * A look of the game that the player can choose (FR-UI-09).
 * <p>
 * <b>Strategy pattern.</b> {@link BoardView} does not know how a square, a castle or a
 * piece looks: it asks the current theme to draw it. Each theme (for example
 * {@link ClassicTheme}) is one strategy, and {@link ThemeManager} decides which one is in
 * use. Adding a theme means adding a class - the board view does not change.
 * <p>
 * Every method draws inside the bounds it is given, in board coordinates.
 */
public interface Theme {

    /** @return a short id that is saved in the settings file, for example "classic" */
    String id();

    /** @return the name the player sees, for example "Classic" */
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
}
