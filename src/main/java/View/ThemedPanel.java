package View;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * A panel drawn by the theme in use (FR-UI-09): either a whole screen's background, or a
 * card that holds a form or a list on top of a screen.
 */
public class ThemedPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** What the panel is. */
    public enum Kind {
        /** The background of a whole screen. */
        SCREEN,
        /** A card on a screen, with room around its content for the frame. */
        CARD
    }

    private final Kind kind;

    public ThemedPanel(LayoutManager layout, Kind kind) {
        super(layout);
        this.kind = kind;
        setOpaque(kind == Kind.SCREEN);
        if (kind == Kind.CARD) {
            setBorder(BorderFactory.createEmptyBorder(26, 34, 30, 34));
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        if (kind == Kind.SCREEN) {
            theme.paintScreen(g, getWidth(), getHeight());
        } else {
            theme.paintPanel(g, new Rectangle(0, 0, getWidth(), getHeight()));
        }
        g.dispose();
    }
}
