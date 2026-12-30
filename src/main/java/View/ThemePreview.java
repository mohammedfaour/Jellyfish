package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * A small piece of board drawn by one theme: a castle with pieces in it and a few squares
 * of the track next to it (FR-UI-09). Because the theme draws it itself, the preview always
 * looks exactly like the board will look - no screenshot has to be kept up to date.
 */
public class ThemePreview extends JComponent {

    private static final long serialVersionUID = 1L;

    /** The preview is 9 cells wide (a 6-cell castle and 3 track columns) and 6 cells high. */
    static final int COLUMNS = 9;
    static final int ROWS = 6;

    private final transient Theme theme;

    public ThemePreview(Theme theme) {
        this.theme = theme;
        setPreferredSize(new Dimension(234, 156));
        setMinimumSize(new Dimension(117, 78)); // smaller in a small window, but never gone
    }

    /** @return the theme this preview shows */
    public Theme getTheme() {
        return theme;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        theme.paintBackground(g, getWidth(), getHeight());
        int cell = Math.min(getWidth() / COLUMNS, getHeight() / ROWS);
        g.translate((getWidth() - cell * COLUMNS) / 2, (getHeight() - cell * ROWS) / 2);
        paintScene(g, theme, cell);
        g.dispose();
    }

    /** Draws the preview scene with the given theme, cells of the given size. */
    static void paintScene(Graphics2D g, Theme theme, int cell) {
        PlayerColor red = PlayerColor.RED;
        theme.paintCastle(g, red, new Rectangle(0, 0, 6 * cell, 6 * cell), cell);
        int[][] castlePlaces = {{2, 2}, {3, 2}, {2, 3}};
        for (int[] place : castlePlaces) {
            theme.paintPiece(g, red, cellAt(place[0], place[1], cell), false);
        }

        // Three columns of track: the outer ones are the route, the middle one a home path.
        for (int row = 0; row < ROWS; row++) {
            square(g, theme, 6, row, cell, new SquareInfo(SquareKind.REGULAR, null, null, ""));
            square(g, theme, 7, row, cell, new SquareInfo(SquareKind.HOME, red, null, ""));
            square(g, theme, 8, row, cell, new SquareInfo(SquareKind.REGULAR, null, null, ""));
        }
        square(g, theme, 6, 4, cell, new SquareInfo(SquareKind.START, red, null, "#"));
        square(g, theme, 8, 1, cell, new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.MEDIUM, "?"));
        square(g, theme, 6, 1, cell, new SquareInfo(SquareKind.PROTECTION, null, null, "★"));
        square(g, theme, 8, 4, cell, new SquareInfo(SquareKind.SURPRISE, null, null, "!"));
        square(g, theme, 8, 3, cell, new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.EASY, "?"));

        theme.paintPiece(g, red, cellAt(6, 4, cell), true);
        theme.paintPiece(g, PlayerColor.BLUE, cellAt(8, 2, cell), false);
        theme.paintPiece(g, PlayerColor.GREEN, cellAt(6, 2, cell), false);
    }

    private static void square(Graphics2D g, Theme theme, int column, int row, int cell, SquareInfo info) {
        theme.paintSquare(g, info, cellAt(column, row, cell));
    }

    private static Rectangle cellAt(int column, int row, int cell) {
        return new Rectangle(column * cell, row * cell, cell, cell);
    }
}
