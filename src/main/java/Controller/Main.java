package Controller;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Entry point of the runnable JAR.
 * <p>
 * TEMPORARY: shows a placeholder window so the JAR can be built and tested before the
 * main menu exists. Replace the body of {@link #start()} with opening the main menu
 * view (task FR-UI-01, Muhammad Faour).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        JFrame frame = new JFrame("Ludo - Jellyfish");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new JLabel("Ludo - Jellyfish (main menu coming soon)", SwingConstants.CENTER));
        frame.setSize(480, 240);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
