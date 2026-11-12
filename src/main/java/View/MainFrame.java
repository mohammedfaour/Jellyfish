package View;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;

/**
 * The single application window. Every screen of the game (main menu, game setup,
 * board, results ...) is a panel registered here, and the controller switches
 * between them by name.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    public MainFrame() {
        super("Ludo - Jellyfish");
        // The controller decides what happens on close (it asks for confirmation).
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setContentPane(root);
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
    }
}
