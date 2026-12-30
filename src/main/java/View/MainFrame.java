package View;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/**
 * The single application window. Every screen of the game (main menu, game setup,
 * board, results ...) is a panel registered here, and the controller switches
 * between them by name.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final int START_WIDTH = 1000;
    private static final int START_HEIGHT = 700;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    /** The name of the screen on display, or null before the first one. */
    private String shown;

    public MainFrame() {
        super("Ludo - Jellyfish");
        // The controller decides what happens on close (it asks for confirmation).
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setBounds(startBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds()));
        setContentPane(root);
        // A new theme changes fonts and colours on every screen: lay them out again (FR-UI-09).
        ThemeManager.get().addListener(theme -> refresh());
    }

    /**
     * The window's first place: 1000 x 700 in the middle, or smaller on a small screen, so that
     * the taskbar never covers the buttons at the bottom.
     *
     * @param free the part of the screen that a window can use
     */
    static Rectangle startBounds(Rectangle free) {
        int width = Math.min(START_WIDTH, free.width);
        int height = Math.min(START_HEIGHT, free.height);
        return new Rectangle(free.x + (free.width - width) / 2, free.y + (free.height - height) / 2, width, height);
    }

    /** Lays out and draws every screen again, for example after the theme changed. */
    public void refresh() {
        invalidateAll(root);
        root.revalidate();
        root.repaint();
    }

    private static void invalidateAll(Component component) {
        component.invalidate();
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                invalidateAll(child);
            }
        }
    }

    /**
     * Registers a screen under a unique name.
     *
     * @param name   the name used later in {@link #showScreen(String)}
     * @param screen the panel to show
     */
    public void addScreen(String name, JPanel screen) {
        root.add(screen, name);
    }

    /**
     * Shows the screen that was registered under the given name.
     *
     * @param name the screen name
     */
    public void showScreen(String name) {
        cards.show(root, name);
        shown = name;
    }

    /** @return true if the screen with this name is the one on display now */
    public boolean isShowing(String name) {
        return name.equals(shown);
    }
}
