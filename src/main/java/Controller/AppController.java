package Controller;

import Model.Difficulty;
import Model.PlayerColor;
import View.GameView;
import View.MainFrame;
import View.MainMenuView;
import View.SetupView;

import javax.swing.JOptionPane;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Application controller: creates the main window and the screens, and decides
 * what happens when the user presses a button on them.
 */
public class AppController {

    /** Name of the main menu screen inside {@link MainFrame}. */
    public static final String MENU = "MENU";
    /** Name of the game setup screen inside {@link MainFrame}. */
    public static final String SETUP = "SETUP";
    /** Name of the game screen inside {@link MainFrame}. */
    public static final String GAME = "GAME";

    private final MainFrame frame = new MainFrame();
    private final MainMenuView menuView = new MainMenuView();
    private final SetupView setupView = new SetupView();
    private final GameView gameView = new GameView();
    private GameController gameController;

    /** Builds the window, wires the menu buttons and shows the main menu. */
    public void start() {
        frame.addScreen(MENU, menuView);
        frame.addScreen(SETUP, setupView);
        frame.addScreen(GAME, gameView);

        new SetupController(setupView, this::showMenu, this::showGame);
        gameController = new GameController(gameView, this::showMenu);

        menuView.addNewGameListener(e -> showSetup());
        // Screens that are not built yet in iteration 1 show an information message.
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

        showMenu();
        frame.setVisible(true);
    }

    private void showMenu() {
        frame.showScreen(MENU);
    }

    private void showSetup() {
        setupView.reset();
        frame.showScreen(SETUP);
    }

    private void showGame(Difficulty difficulty, List<String> names, List<PlayerColor> colors) {
        if (gameController.startGame(difficulty, names, colors)) {
            frame.showScreen(GAME);
        }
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
