package Controller;

import Model.AdminAuth;
import Model.AdminCredentials;
import Model.Game;
import Model.GameConfig;
import Model.GameHistory;
import Model.MistakeFile;
import Model.MistakeRecorder;
import Model.PurchaseFile;
import Model.QuestionManager;
import Model.QuestionRepository;
import Model.QuestionSource;
import Model.QuestionStorageException;
import Model.Piece;
import Model.RecordedGame;
import Model.TokenShop;
import View.AdminLoginView;
import View.GameView;
import View.HistoryView;
import View.StatisticsView;
import View.MainFrame;
import View.MainMenuView;
import View.MatchReportView;
import View.QuestionManagerView;
import View.ResultsView;
import View.ReviewView;
import View.SetupView;
import View.ShopView;
import View.DiceChoice;
import View.ThemeManager;
import View.ThemeView;
import View.TutorialProgress;
import View.TutorialView;
import View.TimeTravelView;
import View.Music;
import View.Sound;
import View.SoundManager;
import View.ThemedDialogs;

import javax.swing.SwingUtilities;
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
    /** Name of the "Review Your Mistakes" screen inside {@link MainFrame} (bonus). */
    public static final String REVIEW = "REVIEW";
    /** Name of the token shop screen inside {@link MainFrame} (bonus). */
    public static final String SHOP = "SHOP";
    public static final String QUESTIONS = "QUESTIONS";
    /** Name of the administrator login screen inside {@link MainFrame}. */
    public static final String ADMIN_LOGIN = "ADMIN_LOGIN";
    /** Name of the "Choose a theme" screen inside {@link MainFrame} (FR-UI-09). */
    public static final String THEME = "THEME";
    /** Name of the "How to play" screen inside {@link MainFrame} (bonus). */
    public static final String TUTORIAL = "TUTORIAL";
    /** The screen that shows a finished game again (bonus, FR-TT-02 proposed). */
    public static final String TIME_TRAVEL = "TIME_TRAVEL";
    /** Name of the Advanced Match Report screen inside {@link MainFrame} (bonus, Exercise 7). */
    public static final String MATCH_REPORT = "MATCH_REPORT";
    /** Time for the winner's fanfare before the game-over music starts, in milliseconds. */
    static final int RESULTS_MUSIC_DELAY_MS = 3000;

    private final MainFrame frame = new MainFrame();
    private final MainMenuView menuView = new MainMenuView();
    private final SetupView setupView = new SetupView();
    private final GameView gameView = new GameView();
    private final ResultsView resultsView = new ResultsView();
    private final HistoryView historyView = new HistoryView();
    private final StatisticsView statisticsView = new StatisticsView();
    private final ReviewView reviewView = new ReviewView();
    private final ShopView shopView = new ShopView();
    /** The questions answered wrong and not fixed yet (bonus, FR-Q-10 proposed). */
    private final MistakeFile mistakes = new MistakeFile(MistakeFile.defaultFile());
    /** Finished games, saved next to the runnable JAR (FR-H-01); read by the history screen. */
    private final GameHistory history = new GameHistory(GameHistory.defaultFile());
    private final QuestionManagerView questionManagerView = new QuestionManagerView();
    private final QuestionRepository questions =
            new QuestionRepository(QuestionRepository.defaultFile());
    private final AdminLoginView adminLoginView = new AdminLoginView();
    private final ThemeView themeView = new ThemeView();
    private final TutorialView tutorialView = new TutorialView();
    private final TimeTravelView timeTravelView = new TimeTravelView();
    private final MatchReportView matchReportView = new MatchReportView();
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
    private ReviewController reviewController;
    private ShopController shopController;
    private QuestionManagerController questionManagerController;
    private ThemeController themeController;
    private TutorialController tutorialController;
    private TimeTravelController timeTravelController;
    /** The game shown on the results screen, for Time Travel (bonus). */
    private Game lastFinished;
    private MatchReportController matchReportController;

    /** Builds the window, wires the menu buttons and shows the main menu. */
    public void start() {
        frame.addScreen(MENU, menuView);
        frame.addScreen(SETUP, setupView);
        frame.addScreen(GAME, gameView);
        frame.addScreen(RESULTS, resultsView);
        frame.addScreen(HISTORY, historyView);
        frame.addScreen(STATISTICS, statisticsView);
        frame.addScreen(REVIEW, reviewView);
        frame.addScreen(SHOP, shopView);
        frame.addScreen(QUESTIONS, questionManagerView);
        frame.addScreen(ADMIN_LOGIN, adminLoginView);
        frame.addScreen(THEME, themeView);
        frame.addScreen(TUTORIAL, tutorialView);
        frame.addScreen(TIME_TRAVEL, timeTravelView);
        frame.addScreen(MATCH_REPORT, matchReportView);

        new SetupController(setupView, this::showMenu, this::showGame);
        resultsController = new ResultsController(resultsView, this::showThemes, this::showMenu);
        gameController = new GameController(gameView, history, new QuestionSource(questions),
                this::showMenu, this::showResults);
        historyController = new HistoryController(historyView, history, this::showMenu);
        statisticsController = new StatisticsController(statisticsView, history, this::showMenu);
        connectReview();
        connectShop();
        connectMatchReport();
        questionManagerController = new QuestionManagerController(questionManagerView,
                new QuestionManager(questions, adminAuth), this::leaveQuestionManager);
        adminLoginController = new AdminLoginController(adminLoginView, adminAuth,
                this::openQuestionManager, this::showMenu);
        themeController = new ThemeController(themeView, ThemeManager.get(), DiceChoice.get(), this::showMenu,
                this::showSetup);

        tutorialController = new TutorialController(tutorialView, TutorialProgress.forGame());
        timeTravelController = new TimeTravelController(timeTravelView,
                () -> frame.showScreen(RESULTS), this::startWhatIf);
        resultsView.addTimeTravelListener(e -> showTimeTravel());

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

    /** The game music starts after the start tune (milliseconds). */
    static final int GAME_MUSIC_DELAY_MS = 1300;

    private void showGame(GameConfig config) {
        gameView.setCharacters(shopController.charactersFor(config));
        if (gameController.startGame(config)) {
            frame.showScreen(GAME);
            // each theme has its own music during the game (bonus)
            // a short tune says "let's go", then each theme has its own music (bonus)
            SoundManager.get().play(Sound.GAME_START);
            Music music = Music.forTheme(ThemeManager.get().current().id());
            Timer after = new Timer(GAME_MUSIC_DELAY_MS, e -> {
                if (frame.isShowing(GAME)) {
                    SoundManager.get().playMusic(music);
                }
            });
            after.setRepeats(false);
            after.start();
        }
    }

    /** Opens the winner screen when a game is over (FR-UI-05). */
    private void showResults(Game game, int seconds) {
        lastFinished = game;
        resultsController.showResults(game, seconds, gameController.getSavedGameId());
        resultsView.setTimeTravelVisible(game instanceof RecordedGame);
        resultsView.setReviewVisible(reviewController.hasMistakes());
        resultsView.setMatchReportVisible(matchReportController.setReport(gameController.getMatchReport(seconds)));
        shopController.showEarned(resultsView, game, gameController.getSavedGameId().isPresent());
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
    /**
     * Opens the Time Travel screen for the game on the results screen (bonus, FR-TT-02
     * proposed). If its replay does not match the real game, the players are told and stay
     * on the results screen.
     */
    private void showTimeTravel() {
        if (lastFinished instanceof RecordedGame recorded
                && timeTravelController.open(recorded, shopController.charactersFor(recorded.getConfig()))) {
            frame.showScreen(TIME_TRAVEL);
        } else {
            ThemedDialogs.inform(frame, "Time Travel",
                    "This game cannot be watched again, because it could not be rebuilt exactly.");
        }
    }

    /**
     * Goes on with a What-if game from the Time Travel screen (bonus, FR-TT-03 proposed). The
     * game screen is shown first, so the question or Surprise window opens over the board.
     *
     * @param whatIf the game, at the step where the choice is made again
     * @param piece  the piece to move at once, or null if a window asks again
     */
    private void startWhatIf(RecordedGame whatIf, Piece piece) {
        gameView.setCharacters(shopController.charactersFor(whatIf.getConfig()));
        frame.showScreen(GAME);
        SoundManager.get().playMusic(Music.forTheme(ThemeManager.get().current().id()));
        SwingUtilities.invokeLater(() -> {
            try {
                gameController.continueWhatIf(whatIf, piece);
            } catch (IllegalArgumentException e) {
                frame.showScreen(TIME_TRAVEL);
                ThemedDialogs.inform(frame, "What if?", "This choice cannot be tried again.\n" + e.getMessage());
            }
        });
    }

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
     * "Review Your Mistakes" (bonus, FR-Q-10 proposed): wrong answers are saved during the
     * game, and the review opens from the results and from the statistics screen.
     */
    private void connectReview() {
        // Later, not at once: a window opened inside the game's message would block the board.
        gameController.setMistakeRecorder(new MistakeRecorder(mistakes, e -> SwingUtilities.invokeLater(
                () -> ThemedDialogs.inform(frame, "Review Mistakes",
                        "Wrong answers could not be saved for the review.\n" + e.getMessage()))));
        reviewController = new ReviewController(reviewView, mistakes,
                right -> SoundManager.get().play(right ? Sound.CORRECT : Sound.WRONG));
        resultsView.addReviewListener(e -> showReview(RESULTS));
        statisticsView.addReviewListener(e -> showReview(STATISTICS));
    }

    /** @param from the screen that "Back" returns to */
    private void showReview(String from) {
        reviewController.open(() -> frame.showScreen(from));
        frame.showScreen(REVIEW);
    }

    /**
     * The Advanced Match Report (bonus, Exercise 7) opens from the results and goes back to
     * them. It shows the game that has just ended.
     */
    private void connectMatchReport() {
        matchReportController = new MatchReportController(matchReportView, () -> frame.showScreen(RESULTS));
        resultsView.addMatchReportListener(e -> {
            if (matchReportController.open()) {
                frame.showScreen(MATCH_REPORT);
            }
        });
    }

    /** The token shop (bonus, FR-T-02 proposed) opens from the main menu and from the results. */
    private void connectShop() {
        shopController = new ShopController(shopView, new TokenShop(history,
                new PurchaseFile(PurchaseFile.defaultFile())),
                question -> ThemedDialogs.confirm(frame, "Token Shop", question, "Buy", "Not now"),
                () -> SoundManager.get().play(Sound.CORRECT));
        menuView.addShopListener(e -> showShop(MENU));
        resultsView.addShopListener(e -> showShop(RESULTS));
    }

    /** @param from the screen that "Back" returns to */
    private void showShop(String from) {
        shopController.open(() -> frame.showScreen(from));
        frame.showScreen(SHOP);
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
