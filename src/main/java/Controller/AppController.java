package Controller;

import Model.AdminAuth;
import Model.AdminCredentials;
import Model.Game;
import Model.GameConfig;
import Model.GameHistory;
import Model.QuestionManager;
import Model.QuestionRepository;
import Model.QuestionSource;
import Model.QuestionStorageException;
import View.AdminLoginView;
import View.GameView;
import View.HistoryView;
import View.StatisticsView;
import View.MainFrame;
import View.MainMenuView;
import View.QuestionManagerView;
import View.ResultsView;
import View.SetupView;
import View.ThemeManager;
import View.ThemeView;
import View.TutorialProgress;
import View.TutorialView;
import View.Music;
import View.SoundManager;
import View.ThemedDialogs;

import javax.swing.Timer;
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
    /** Name of the Player Statistics screen inside {@link MainFrame}. */
    public static final String STATISTICS = "STATISTICS";
    public static final String QUESTIONS = "QUESTIONS";
    /** Name of the administrator login screen inside {@link MainFrame}. */
    public static final String ADMIN_LOGIN = "ADMIN_LOGIN";
    /** Name of the "Choose a theme" screen inside {@link MainFrame} (FR-UI-09). */
    public static final String THEME = "THEME";
    /** Name of the "How to play" screen inside {@link MainFrame} (bonus). */
    public static final String TUTORIAL = "TUTORIAL";
    /** Time for the winner's fanfare before the game-over music starts, in milliseconds. */
    static final int RESULTS_MUSIC_DELAY_MS = 3000;

    private final MainFrame frame = new MainFrame();
    private final MainMenuView menuView = new MainMenuView();
    private final SetupView setupView = new SetupView();
    private final GameView gameView = new GameView();
    private final ResultsView resultsView = new ResultsView();
    private final HistoryView historyView = new HistoryView();
    private final StatisticsView statisticsView = new StatisticsView();
    /** Finished games, saved next to the runnable JAR (FR-H-01); read by the history screen. */
    private final GameHistory history = new GameHistory(GameHistory.defaultFile());
    private final QuestionManagerView questionManagerView = new QuestionManagerView();
    private final QuestionRepository questions =
            new QuestionRepository(QuestionRepository.defaultFile());
    private final AdminLoginView adminLoginView = new AdminLoginView();
    private final ThemeView themeView = new ThemeView();
    private final TutorialView tutorialView = new TutorialView();
    /**
     * The administrator login (FR-A-01..05): the password file and the record that a password
     * was set, both next to the JAR and apart from the shared questions database (FR-A-13).
     */
    private final AdminAuth adminAuth = new AdminAuth(new AdminCredentials(
            AdminCredentials.defaultFile(), AdminCredentials.defaultSetupFile()));
    private AdminLoginController adminLoginController;
    private GameController gameController;
    private ResultsController resultsController;
    private HistoryController historyController;
    private StatisticsController statisticsController;
    private QuestionManagerController questionManagerController;
    private ThemeController themeController;
    private TutorialController tutorialController;

    /** Builds the window, wires the menu buttons and shows the main menu. */
    public void start() {
        frame.addScreen(MENU, menuView);
        frame.addScreen(SETUP, setupView);
        frame.addScreen(GAME, gameView);
        frame.addScreen(RESULTS, resultsView);
        frame.addScreen(HISTORY, historyView);
        frame.addScreen(STATISTICS, statisticsView);
        frame.addScreen(QUESTIONS, questionManagerView);
        frame.addScreen(ADMIN_LOGIN, adminLoginView);
        frame.addScreen(THEME, themeView);
        frame.addScreen(TUTORIAL, tutorialView);

        new SetupController(setupView, this::showMenu, this::showGame);
        resultsController = new ResultsController(resultsView, this::showThemes, this::showMenu);
        gameController = new GameController(gameView, history, new QuestionSource(questions),
                this::showMenu, this::showResults);
        historyController = new HistoryController(historyView, history, this::showMenu);
        statisticsController = new StatisticsController(statisticsView, history, this::showMenu);
        questionManagerController = new QuestionManagerController(questionManagerView,
                new QuestionManager(questions, adminAuth), this::leaveQuestionManager);
        adminLoginController = new AdminLoginController(adminLoginView, adminAuth,
                this::openQuestionManager, this::showMenu);
        themeController = new ThemeController(themeView, ThemeManager.get(), this::showMenu,
                this::showSetup);

        tutorialController = new TutorialController(tutorialView, TutorialProgress.forGame());

        menuView.addNewGameListener(e -> showThemes());
        menuView.addTutorialListener(e -> showTutorial());
        menuView.addHistoryListener(e -> showHistory());
        menuView.addStatisticsListener(e -> showStatistics());
        menuView.addQuestionsListener(e -> showQuestionManager());
        menuView.addExitListener(e -> confirmExit());

        // Closing the window with X behaves exactly like the Exit button.
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });

        // The first time the game is opened it explains itself; later it opens on the menu.
        if (tutorialController.shouldShowAtStart()) {
            showTutorial();
        } else {
            showMenu();
        }
        frame.setVisible(true);
        SoundManager.get().startMusic(); // quiet classical music, if it is on (FR-UI-11)
    }

    private void showMenu() {
        SoundManager.get().playMusic(Music.GAME); // back from the winner screen: usual music
        frame.showScreen(MENU);
    }

    /** "How to play" (bonus): pictures with explanations; Skip or the end returns to the menu. */
    private void showTutorial() {
        tutorialController.open(this::showMenu);
        frame.showScreen(TUTORIAL);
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
        // After the winner's fanfare, the quiet game-over music (FR-UI-11, proposed).
        Timer later = new Timer(RESULTS_MUSIC_DELAY_MS, e -> {
            if (frame.isShowing(RESULTS)) {
                SoundManager.get().playMusic(Music.RESULTS);
            }
        });
        later.setRepeats(false);
        later.start();
    }

    /** New Game starts with the "Choose a theme" screen; Next opens the setup (FR-UI-09). */
    private void showThemes() {
        SoundManager.get().playMusic(Music.GAME);
        themeController.open();
        frame.showScreen(THEME);
    }

    private void showHistory() {
        historyController.refresh(); // read the file again: a game may have just been saved
        frame.showScreen(HISTORY);
    }

    /** Opens the Player Statistics screen, counted again from the saved games. */
    private void showStatistics() {
        statisticsController.open();
        frame.showScreen(STATISTICS);
    }

    /**
     * The Question Manager button (FR-UI-06). The questions database is created the first
     * time, with the bundled questions. Then the administrator login screen opens
     * (FR-A-01); the Question Manager itself opens only after a successful login.
     */
    private void showQuestionManager() {
        try {
            questions.createIfMissing();
        } catch (QuestionStorageException e) {
            ThemedDialogs.inform(frame, "Question Manager", e.getMessage());
            return;
        }
        adminLoginController.open();
        frame.showScreen(ADMIN_LOGIN);
    }

    /** Opens the Question Manager once the administrator is logged in (FR-A-01). */
    private void openQuestionManager() {
        questionManagerView.showMessage(" ", false);
        questionManagerController.refresh();
        frame.showScreen(QUESTIONS);
    }

    /** Leaving the Question Manager ends the administrator session (FR-A-05). */
    private void leaveQuestionManager() {
        adminAuth.logout();
        showMenu();
    }

    private void confirmExit() {
        if (ThemedDialogs.confirm(frame, "Exit", "Exit the game?", "Exit", "Stay")) {
            frame.dispose();
            System.exit(0);
        }
    }
}
