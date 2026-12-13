package Controller;

import Model.AdminAuth;
import Model.AdminCredentials;
import Model.PasswordHasher;
import Model.QuestionRepository;
import View.AdminLoginView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.AbstractButton;
import javax.swing.JPasswordField;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Tests for {@link AdminLoginController} with the real {@link AdminLoginView}: the tests type
 * into the password fields and click the buttons, as a user would (SRS FR-A-01, FR-A-02,
 * FR-A-04, FR-A-05, FR-A-13). The clock is set by hand, so the 30-second block is tested
 * without waiting.
 */
class AdminLoginControllerTest {

    private static final String PASSWORD = "Jellyfish2026";

    @TempDir
    Path folder;

    /** A clock that moves only when the test moves it. */
    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-14T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final TestClock clock = new TestClock();
    private AdminLoginView view;
    private AdminAuth auth;
    private AdminLoginController controller;
    private int opened;
    private int backToMenu;

    @BeforeEach
    void openTheScreen() {
        view = new AdminLoginView();
        AdminCredentials credentials = new AdminCredentials(folder.resolve(AdminCredentials.FILE_NAME),
                folder.resolve(QuestionRepository.FILE_NAME));
        auth = new AdminAuth(credentials, new PasswordHasher(), clock);
        controller = new AdminLoginController(view, auth, () -> opened++, () -> backToMenu++);
        controller.open();
    }

    @AfterEach
    void stopTheCountdown() {
        controller.leave(); // stops the timer of a block
    }

    // ------------------------------------------------------------------ helpers

    private <T extends Component> T find(String name, Class<T> type) {
        T found = find(view, name, type);
        if (found == null) {
            fail("no component named " + name);
        }
        return found;
    }

    private static <T extends Component> T find(Container root, String name, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName()) && type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container container) {
                T found = find(container, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void type(String field, String text) {
        find(field, JPasswordField.class).setText(text);
    }

    private void click(String button) {
        find(button, AbstractButton.class).doClick();
    }

    private void setFirstPassword(String password, String again) {
        type("newPassword", password);
        type("confirmPassword", again);
        click("savePassword");
    }

    private void logIn(String password) {
        type("password", password);
        click("login");
    }

    /** Sets the first password, leaves, and opens the screen again: the login form. */
    private void setUpAndReopen() {
        setFirstPassword(PASSWORD, PASSWORD);
        controller.leave();
        opened = 0;
        backToMenu = 0;
        controller.open();
    }

    // ------------------------------------------------------------------ tests

    @Test
    void theFirstVisitAsksForTheFirstPassword() {
        assertEquals(AdminLoginView.SETUP, view.getShownForm());
    }

    @Test
    void aGoodFirstPasswordOpensTheQuestionManager() {
        setFirstPassword(PASSWORD, PASSWORD);

        assertEquals(1, opened);
        assertTrue(auth.isLoggedIn());
        assertTrue(Files.exists(folder.resolve(AdminCredentials.FILE_NAME)));
    }

    @Test
    void aShortFirstPasswordIsRefusedWithAMessage() {
        setFirstPassword("1234567", "1234567");

        assertEquals(0, opened);
        assertEquals("The password must have at least 8 characters.", view.getMessage());
        assertEquals(AdminLoginView.SETUP, view.getShownForm());
    }

    @Test
    void twoDifferentPasswordsAreRefusedWithAMessage() {
        setFirstPassword(PASSWORD, "Jellyfish2025");

        assertEquals(0, opened);
        assertEquals("The two passwords are not the same. Type them again.", view.getMessage());
    }

    @Test
    void afterTheFirstPasswordTheScreenShowsTheLoginForm() {
        setUpAndReopen();

        assertEquals(AdminLoginView.LOGIN, view.getShownForm());
        assertFalse(auth.isLoggedIn(), "every visit starts logged out");
    }

    @Test
    void theRightPasswordOpensTheQuestionManager() {
        setUpAndReopen();

        logIn(PASSWORD);

        assertEquals(1, opened);
        assertTrue(auth.isLoggedIn());
    }

    @Test
    void aWrongPasswordSaysHowManyTriesAreLeft() {
        setUpAndReopen();

        logIn("wrong");
        assertEquals("Wrong password. 2 tries left.", view.getMessage());
        logIn("wrong");
        assertEquals("Wrong password. 1 try left.", view.getMessage());
        assertEquals(0, opened);
    }

    @Test
    void threeWrongPasswordsTurnTheLoginOffWithACountdown() {
        setUpAndReopen();
        logIn("wrong");
        logIn("wrong");

        logIn("wrong");

        assertFalse(view.isLoginEnabled());
        assertTrue(controller.isCountingDown());
        assertEquals("Too many wrong passwords. Try again in 30 s.", view.getMessage());

        clock.advance(Duration.ofSeconds(12));
        controller.refreshBlock(); // what the timer does every second
        assertEquals("Too many wrong passwords. Try again in 18 s.", view.getMessage());

        clock.advance(Duration.ofSeconds(18));
        controller.refreshBlock();
        assertTrue(view.isLoginEnabled());
        assertFalse(controller.isCountingDown());
        assertEquals("You can try again now.", view.getMessage());

        logIn(PASSWORD);
        assertEquals(1, opened);
    }

    @Test
    void missingCredentialsShowTheLockedForm() throws Exception {
        setUpAndReopen();
        Files.delete(folder.resolve(AdminCredentials.FILE_NAME));

        controller.open();

        assertEquals(AdminLoginView.LOCKED, view.getShownForm());
        assertEquals(0, opened);
    }

    @Test
    void passwordsAreClearedFromTheScreenAfterEveryTry() {
        setUpAndReopen();

        logIn("wrong");

        assertEquals(0, find("password", JPasswordField.class).getPassword().length);
    }

    @Test
    void backToMenuLeavesLoggedOut() {
        setUpAndReopen();
        logIn(PASSWORD);

        click("back");

        assertEquals(1, backToMenu);
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void wrongPasswordTextUsesTheRightWord() {
        assertEquals("Wrong password. 2 tries left.", AdminLoginController.wrongPasswordText(2));
        assertEquals("Wrong password. 1 try left.", AdminLoginController.wrongPasswordText(1));
    }
}
