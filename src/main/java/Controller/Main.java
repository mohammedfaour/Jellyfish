package Controller;

import javax.swing.SwingUtilities;

/**
 * Entry point of the runnable JAR: starts the application on the Swing event thread
 * and opens the main menu (FR-UI-01).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppController().start());
    }
}
