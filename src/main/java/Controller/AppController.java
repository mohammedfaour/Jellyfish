package Controller;

import Model.Game;
import Model.GameConfig;
import Model.GameHistory;
import View.GameView;
import View.HistoryView;
import View.MainFrame;
import View.MainMenuView;
import View.ResultsView;
import View.SetupView;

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
    /** Name of the game setup screen inside {@link MainFrame}. */
    public static final String SETUP = "SETUP";
    /** Name of the game screen inside {@link MainFrame}. */
    public static final String GAME = "GAME";
    /** Name of the results screen inside {@link MainFrame}. */
    public static final String RESULTS = "RESULTS";
    /** Name of the Game History screen inside {@link MainFrame}. */
    public static final String HISTORY = "HISTORY";

    private final MainFrame frame = new MainFrame();
    private final MainMenuView menuView = new MainMenuView();
    private final SetupView setupView = new SetupView();
    private final GameView gameView = new GameView();
    private final ResultsView resultsView = new ResultsView();
    private final HistoryView historyView = new HistoryView();
    /** Finished games, saved next to the runnable JAR (FR-H-01); read by the history screen. */
    private final GameHistory history = new GameHistory(GameHistory.defaultFile());
    private GameController gameController;
    private ResultsController resultsController;
    private HistoryController historyController;

    /** Builds the window, wires the menu buttons and shows the main menu. */
    public void start() {
        frame.addScreen(MENU, menuView);
        frame.addScreen(SETUP, setupView);
        frame.addScreen(GAME, gameView);
        frame.addScreen(RESULTS, resultsView);
        frame.addScreen(HISTORY, historyView);

        new SetupController(setupView, this::showMenu, this::showGame);
        resultsController = new ResultsController(resultsView, this::showSetup, this::showMenu);
        gameController = new GameController(gameView, history, this::showMenu, this::showResults);
        historyController = new HistoryController(historyView, history, this::showMenu);

        menuView.addNewGameListener(e -> showSetup());
        menuView.addHistoryListener(e -> showHistory());
        // The Question Manager is built in Iteration 3; until then it shows a message.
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

    private void showGame(GameConfig config) {
        if (gameController.startGame(config)) {
            frame.showScreen(GAME);
        }
    }

    /** Opens the winner screen when a game is over (FR-UI-05). */
    private void showResults(Game game, int seconds) {
        resultsController.showResults(game, seconds, gameController.getSavedGameId());
        frame.showScreen(RESULTS);
    }

    private void showHistory() {
        historyController.refresh(); // read the file again: a game may have just been saved
        frame.showScreen(HISTORY);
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
