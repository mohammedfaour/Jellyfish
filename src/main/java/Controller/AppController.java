package Controller;

import View.MainFrame;
import View.MainMenuView;

import javax.swing.JOptionPane;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Application controller: creates the main window and the screens, and decides
 * what happens when the user presses a button on them.
 */
public class AppController {

    /** Name of the main menu screen inside {@link MainFrame}. */
    public static final String MENU = "MENU";

    private final MainFrame frame = new MainFrame();
    private final MainMenuView menuView = new MainMenuView();

    /** Builds the window, wires the menu buttons and shows the main menu. */
    public void start() {
        frame.addScreen(MENU, menuView);

        // Screens that are not built yet in iteration 1 show an information message.
        menuView.addNewGameListener(e -> showNotReady("New Game"));
        menuView.addHistoryListener(e -> showNotReady("Game History"));
        menuView.addQuestionsListener(e -> showNotReady("Question Manager"));
        menuView.addExitListener(e -> confirmExit());

        // Closing the window with X behaves exactly like the Exit button.
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });

        frame.showScreen(MENU);
        frame.setVisible(true);
    }

    private void showNotReady(String screen) {
        JOptionPane.showMessageDialog(frame, screen + " screen is under development.",
                screen, JOptionPane.INFORMATION_MESSAGE);
    }

    private void confirmExit() {
        int answer = JOptionPane.showConfirmDialog(frame, "Exit the game?", "Exit",
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            frame.dispose();
            System.exit(0);
        }
    }
}
