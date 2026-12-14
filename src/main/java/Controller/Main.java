package Controller;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.SplashScreen;

/**
 * Entry point of the runnable JAR: starts the application on the Swing event thread
 * and opens the main menu (FR-UI-01).
 * <p>
 * When the game is started from the JAR, Java shows the opening picture
 * ({@code splash.jpg}, named in the JAR's manifest) while the game loads (FR-UI-09).
 * The picture stays at least {@value #SPLASH_MILLIS} ms, so it does not just flash.
 */
public final class Main {

    /** The shortest time the opening picture is shown, in milliseconds. */
    static final long SPLASH_MILLIS = 1800;

    private Main() {
    }

    public static void main(String[] args) {
        waitForSplash(System.currentTimeMillis());
        SwingUtilities.invokeLater(() -> new AppController().start());
    }

    /**
     * Keeps the opening picture on the screen until {@link #SPLASH_MILLIS} have passed
     * since the start. Does nothing when there is no picture (for example in the IDE).
     */
    private static void waitForSplash(long start) {
        try {
            if (GraphicsEnvironment.isHeadless() || SplashScreen.getSplashScreen() == null) {
                return;
            }
        } catch (UnsupportedOperationException e) {
            return; // this system cannot show an opening picture: just start the game
        }
        long left = SPLASH_MILLIS - (System.currentTimeMillis() - start);
        if (left > 0) {
            try {
                Thread.sleep(left);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
