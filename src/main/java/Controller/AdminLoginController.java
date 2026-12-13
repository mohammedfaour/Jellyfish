package Controller;

import Model.AdminAuth;
import View.AdminLoginView;

import javax.swing.Timer;
import java.io.IOException;
import java.util.Arrays;

/**
 * Controller of the administrator login screen (SRS FR-A-01, FR-A-02, FR-A-04, FR-A-05,
 * FR-A-13). It passes what the user typed to {@link AdminAuth} and shows the answer:
 * <ul>
 *   <li>the right password opens the Question Manager;</li>
 *   <li>a wrong password says how many tries are left;</li>
 *   <li>after the third wrong password in a row the login is turned off and a countdown
 *       shows the seconds left of the 30-second block;</li>
 *   <li>the first time, the first password is set instead (at least 8 characters, typed
 *       twice);</li>
 *   <li>if the credentials are missing or damaged, the screen only says why it is locked.</li>
 * </ul>
 * Every typed password is cleared from the screen and from memory right after it is used.
 */
public class AdminLoginController {

    /** Shown when the credentials are missing or damaged (FR-A-13). */
    static final String LOCKED_TEXT = "The Question Manager is locked: the administrator password "
            + "file (admin.credentials) is missing or damaged. For safety, a new password cannot "
            + "be set here. An authorized person must put the original file back.";

    private final AdminLoginView view;
    private final AdminAuth auth;
    private final Runnable onLoggedIn;
    private final Runnable backToMenu;
    private final Timer countdown = new Timer(1000, e -> refreshBlock());

    /**
     * @param view       the login screen
     * @param auth       the administrator login rules
     * @param onLoggedIn what to do when the administrator is logged in: open the Question Manager
     * @param backToMenu what "Back to Menu" does
     */
    public AdminLoginController(AdminLoginView view, AdminAuth auth, Runnable onLoggedIn,
                                Runnable backToMenu) {
        this.view = view;
        this.auth = auth;
        this.onLoggedIn = onLoggedIn;
        this.backToMenu = backToMenu;
        view.addLoginListener(e -> login());
        view.addSaveListener(e -> saveFirstPassword());
        view.addMenuListener(e -> leave());
    }

    /**
     * Prepares the screen before it is shown: the first-password form, the login form, or
     * the locked message. Every visit starts logged out.
     */
    public void open() {
        auth.logout();
        try {
            switch (auth.status()) {
                case NOT_SET_UP:
                    view.showSetup();
                    break;
                case READY:
                    view.showLogin();
                    refreshBlock(); // a block from an earlier visit is still shown
                    break;
                case LOCKED:
                default:
                    view.showLocked(LOCKED_TEXT);
                    break;
            }
        } catch (IOException e) {
            view.showLocked("The administrator data cannot be read: " + e.getMessage());
        }
    }

    /** "Log In": checks the typed password (FR-A-01, FR-A-04). */
    void login() {
        char[] password = view.getPassword();
        view.clearPasswords();
        try {
            AdminAuth.LoginResult result = auth.login(password);
            switch (result.outcome()) {
                case LOGGED_IN:
                    countdown.stop();
                    view.showMessage(" ", false);
                    onLoggedIn.run();
                    break;
                case WRONG_PASSWORD:
                    view.showMessage(wrongPasswordText(result.attemptsLeft()), true);
                    break;
                case BLOCKED:
                    refreshBlock();
                    break;
                case NOT_SET_UP:
                    view.showSetup();
                    break;
                case LOCKED:
                default:
                    view.showLocked(LOCKED_TEXT);
                    break;
            }
        } catch (IOException e) {
            view.showMessage("The administrator data cannot be read: " + e.getMessage(), true);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    /** "Save Password": sets the first administrator password (FR-A-02). */
    void saveFirstPassword() {
        char[] password = view.getNewPassword();
        char[] confirmation = view.getConfirmation();
        view.clearPasswords();
        try {
            switch (auth.setFirstPassword(password, confirmation)) {
                case DONE:
                    view.showMessage(" ", false);
                    onLoggedIn.run();
                    break;
                case TOO_SHORT:
                    view.showMessage("The password must have at least "
                            + AdminAuth.MIN_PASSWORD_LENGTH + " characters.", true);
                    break;
                case NOT_SAME:
                    view.showMessage("The two passwords are not the same. Type them again.", true);
                    break;
                case ALREADY_SET_UP:
                default:
                    open();
                    break;
            }
        } catch (IOException e) {
            view.showMessage("The password could not be saved: " + e.getMessage(), true);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    /**
     * Shows the seconds left of a block and turns the login off; turns it on again when the
     * block is over. The countdown timer calls it every second (FR-A-04).
     */
    void refreshBlock() {
        long seconds = auth.secondsBlocked();
        if (seconds > 0) {
            view.setLoginEnabled(false);
            view.showMessage("Too many wrong passwords. Try again in " + seconds + " s.", true);
            if (!countdown.isRunning()) {
                countdown.start();
            }
        } else if (countdown.isRunning()) {
            countdown.stop();
            view.setLoginEnabled(true);
            view.showMessage("You can try again now.", false);
        }
    }

    /** "Back to Menu": leaves without logging in. */
    void leave() {
        countdown.stop();
        view.clearPasswords();
        auth.logout();
        backToMenu.run();
    }

    /** @return true while the countdown of a block is running */
    boolean isCountingDown() {
        return countdown.isRunning();
    }

    /** @return e.g. "Wrong password. 2 tries left." */
    static String wrongPasswordText(int attemptsLeft) {
        return "Wrong password. " + attemptsLeft + (attemptsLeft == 1 ? " try" : " tries") + " left.";
    }
}
