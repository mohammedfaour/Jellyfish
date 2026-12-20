package Model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link AdminAuth}, the administrator login (SRS FR-A-01..05, FR-A-12,
 * FR-A-13). The tests set the clock by hand, so the 30-second block is tested without
 * waiting. Test IDs UT-AD-01 to UT-AD-16 are used in the Iteration 3 tests document.
 */
class AdminAuthTest {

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
    private AdminAuth auth;

    @BeforeEach
    void newLogin() {
        auth = newAuth();
    }

    /** A login over the files of this test's folder, as after a restart of the program. */
    private AdminAuth newAuth() {
        AdminCredentials credentials = new AdminCredentials(folder.resolve(AdminCredentials.FILE_NAME),
                folder.resolve(AdminCredentials.SETUP_FILE_NAME));
        return new AdminAuth(credentials, new PasswordHasher(1_000, new SecureRandom()), clock);
    }

    private static char[] pw(String text) {
        return text.toCharArray();
    }

    /** Sets the first password and logs out, so a test starts from the login screen. */
    private void setUpAndLogOut() throws IOException {
        assertEquals(AdminAuth.SetupResult.DONE, auth.setFirstPassword(pw(PASSWORD), pw(PASSWORD)));
        auth.logout();
    }

    @Test // UT-AD-01
    void aPasswordOfExactlyEightCharactersIsAcceptedAndLogsIn() throws IOException {
        AdminAuth.SetupResult result = auth.setFirstPassword(pw("12345678"), pw("12345678"));

        assertEquals(AdminAuth.SetupResult.DONE, result);
        assertTrue(auth.isLoggedIn());
        assertEquals(AdminCredentials.Status.READY, auth.status());
    }

    @Test // UT-AD-02
    void aPasswordOfSevenCharactersIsRefusedAndNothingIsSaved() throws IOException {
        AdminAuth.SetupResult result = auth.setFirstPassword(pw("1234567"), pw("1234567"));

        assertEquals(AdminAuth.SetupResult.TOO_SHORT, result);
        assertFalse(auth.isLoggedIn());
        assertEquals(AdminCredentials.Status.NOT_SET_UP, auth.status());
    }

    @Test // UT-AD-03
    void aDifferentConfirmationIsRefusedAndNothingIsSaved() throws IOException {
        AdminAuth.SetupResult result = auth.setFirstPassword(pw(PASSWORD), pw(PASSWORD + "x"));

        assertEquals(AdminAuth.SetupResult.NOT_SAME, result);
        assertEquals(AdminCredentials.Status.NOT_SET_UP, auth.status());
    }

    @Test // UT-AD-04
    void theFirstPasswordCannotBeSetTwice() throws IOException {
        setUpAndLogOut();

        AdminAuth.SetupResult again = auth.setFirstPassword(pw("AnotherPassword"), pw("AnotherPassword"));

        assertEquals(AdminAuth.SetupResult.ALREADY_SET_UP, again);
        assertEquals(AdminAuth.Outcome.LOGGED_IN, auth.login(pw(PASSWORD)).outcome(),
                "the old password still works");
    }

    @Test // UT-AD-05
    void theRightPasswordLogsIn() throws IOException {
        setUpAndLogOut();

        AdminAuth.LoginResult result = auth.login(pw(PASSWORD));

        assertEquals(AdminAuth.Outcome.LOGGED_IN, result.outcome());
        assertTrue(auth.isLoggedIn());
    }

    @Test // UT-AD-06
    void eachWrongPasswordSaysHowManyTriesAreLeft() throws IOException {
        setUpAndLogOut();

        AdminAuth.LoginResult first = auth.login(pw("wrong-1"));
        AdminAuth.LoginResult second = auth.login(pw("wrong-2"));

        assertEquals(AdminAuth.Outcome.WRONG_PASSWORD, first.outcome());
        assertEquals(2, first.attemptsLeft());
        assertEquals(1, second.attemptsLeft());
        assertFalse(auth.isLoggedIn());
    }

    @Test // UT-AD-07
    void theThirdWrongPasswordInARowBlocksLoginForThirtySeconds() throws IOException {
        setUpAndLogOut();
        auth.login(pw("wrong-1"));
        auth.login(pw("wrong-2"));

        AdminAuth.LoginResult third = auth.login(pw("wrong-3"));

        assertEquals(AdminAuth.Outcome.BLOCKED, third.outcome());
        assertEquals(30, third.secondsBlocked());
        assertEquals(30, auth.secondsBlocked());
    }

    @Test // UT-AD-08
    void theRightPasswordIsRefusedDuringTheBlock() throws IOException {
        setUpAndLogOut();
        for (int i = 0; i < AdminAuth.MAX_WRONG_ATTEMPTS; i++) {
            auth.login(pw("wrong"));
        }
        clock.advance(Duration.ofSeconds(10));

        AdminAuth.LoginResult result = auth.login(pw(PASSWORD));

        assertEquals(AdminAuth.Outcome.BLOCKED, result.outcome());
        assertEquals(20, result.secondsBlocked());
        assertFalse(auth.isLoggedIn());
    }

    @Test // UT-AD-09
    void loginWorksAgainExactlyThirtySecondsAfterTheBlock() throws IOException {
        setUpAndLogOut();
        for (int i = 0; i < AdminAuth.MAX_WRONG_ATTEMPTS; i++) {
            auth.login(pw("wrong"));
        }

        clock.advance(Duration.ofMillis(29_999));
        assertEquals(1, auth.secondsBlocked(), "one millisecond left still counts as a second");
        clock.advance(Duration.ofMillis(1));
        assertEquals(0, auth.secondsBlocked());

        assertEquals(AdminAuth.Outcome.LOGGED_IN, auth.login(pw(PASSWORD)).outcome());
    }

    @Test // UT-AD-10
    void aRightPasswordStartsTheCountOfWrongPasswordsAgain() throws IOException {
        setUpAndLogOut();
        auth.login(pw("wrong-1"));
        auth.login(pw("wrong-2"));
        auth.login(pw(PASSWORD));
        auth.logout();

        auth.login(pw("wrong-3"));
        AdminAuth.LoginResult result = auth.login(pw("wrong-4"));

        assertEquals(AdminAuth.Outcome.WRONG_PASSWORD, result.outcome(), "not blocked: not in a row");
        assertEquals(1, result.attemptsLeft());
    }

    @Test // UT-AD-11
    void logoutEndsTheSessionAndTheQuestionManagerIsRefused() throws IOException {
        setUpAndLogOut();
        auth.login(pw(PASSWORD));
        auth.requireAdmin(); // allowed while logged in

        auth.logout();

        assertFalse(auth.isLoggedIn());
        assertThrows(AdminAccessException.class, auth::requireAdmin);
    }

    @Test // UT-AD-12
    void nobodyIsLoggedInWhenTheProgramStarts() throws IOException {
        setUpAndLogOut();

        AdminAuth afterRestart = newAuth();

        assertFalse(afterRestart.isLoggedIn());
        assertThrows(AdminAccessException.class, afterRestart::requireAdmin);
    }

    @Test // UT-AD-13
    void deletedCredentialsLockTheLoginAndNoNewPasswordCanBeSet() throws IOException {
        setUpAndLogOut();
        Files.delete(folder.resolve(AdminCredentials.FILE_NAME));

        assertEquals(AdminAuth.Outcome.LOCKED, auth.login(pw(PASSWORD)).outcome());
        assertEquals(AdminAuth.SetupResult.ALREADY_SET_UP,
                auth.setFirstPassword(pw("NewPassword1"), pw("NewPassword1")));
        assertFalse(Files.exists(folder.resolve(AdminCredentials.FILE_NAME)), "FR-A-13");
    }

    @Test // UT-AD-14
    void loginBeforeAnyPasswordWasSetAsksForTheFirstPassword() throws IOException {
        AdminAuth.LoginResult result = auth.login(pw(PASSWORD));

        assertEquals(AdminAuth.Outcome.NOT_SET_UP, result.outcome());
        assertFalse(auth.isLoggedIn());
    }

    @Test // UT-AD-15
    void thePasswordIsNeverSavedAsPlainText() throws IOException {
        setUpAndLogOut();

        String saved = Files.readString(folder.resolve(AdminCredentials.FILE_NAME), StandardCharsets.UTF_8);

        assertFalse(saved.contains(PASSWORD), "FR-A-03");
        assertTrue(saved.startsWith("pbkdf2-sha256$"));
    }

    @Test // UT-AD-16
    void missingValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> auth.login(null));
        assertThrows(IllegalArgumentException.class, () -> auth.setFirstPassword(null, pw(PASSWORD)));
        assertThrows(IllegalArgumentException.class, () -> auth.setFirstPassword(pw(PASSWORD), null));
        assertThrows(IllegalArgumentException.class, () -> new AdminAuth(null));
    }
}
