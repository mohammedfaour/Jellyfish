package Model;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

/**
 * The administrator login of the Question Manager (SRS FR-A-01..05, FR-A-12, FR-A-13).
 * <ul>
 *   <li><b>First password</b> (FR-A-02): when no password was ever set, the administrator
 *       sets one of at least {@value #MIN_PASSWORD_LENGTH} characters and types it twice.
 *       There is no built-in password.</li>
 *   <li><b>Login</b> (FR-A-01, FR-A-03): the typed password is compared with the salted
 *       verifier in {@link AdminCredentials}; the password itself is never saved.</li>
 *   <li><b>Too many tries</b> (FR-A-04): after {@value #MAX_WRONG_ATTEMPTS} wrong passwords
 *       in a row, login is blocked for 30 seconds. Tries during the block are refused
 *       without checking the password.</li>
 *   <li><b>Session</b> (FR-A-05, FR-A-12): {@link #logout()} ends it. The Question Manager
 *       calls {@link #requireAdmin()} before every operation, not only when it opens.</li>
 *   <li><b>Locked</b> (FR-A-13): if the credentials are missing after the first password
 *       was set, nobody can log in and no new password can be set.</li>
 * </ul>
 * The clock is passed in, so tests can move time forward instead of waiting 30 seconds.
 */
public final class AdminAuth implements AdminCheck {

    /** Shortest allowed password (FR-A-02). */
    public static final int MIN_PASSWORD_LENGTH = 8;
    /** Wrong passwords in a row before login is blocked (FR-A-04). */
    public static final int MAX_WRONG_ATTEMPTS = 3;
    /** How long login is blocked after too many wrong passwords (FR-A-04). */
    public static final Duration BLOCK_TIME = Duration.ofSeconds(30);

    /** What happened when someone tried to log in. */
    public enum Outcome {
        /** The password was right: the administrator is logged in. */
        LOGGED_IN,
        /** The password was wrong; {@link LoginResult#attemptsLeft()} tries are left. */
        WRONG_PASSWORD,
        /** Too many wrong passwords: wait {@link LoginResult#secondsBlocked()} seconds. */
        BLOCKED,
        /** No password was set yet: the first one must be set. */
        NOT_SET_UP,
        /** The credentials are missing or damaged: nobody can log in (FR-A-13). */
        LOCKED
    }

    /**
     * The result of a login.
     *
     * @param outcome        what happened
     * @param attemptsLeft   wrong passwords still allowed before the block (0 if not relevant)
     * @param secondsBlocked seconds until login is allowed again (0 if not blocked)
     */
    public record LoginResult(Outcome outcome, int attemptsLeft, long secondsBlocked) {
    }

    /** The result of setting the first password (FR-A-02). */
    public enum SetupResult {
        /** Saved; the administrator is logged in. */
        DONE,
        /** Shorter than {@value AdminAuth#MIN_PASSWORD_LENGTH} characters; nothing saved. */
        TOO_SHORT,
        /** The two passwords are not the same; nothing saved. */
        NOT_SAME,
        /** A password was already set (or is locked); it is never replaced here (FR-A-13). */
        ALREADY_SET_UP
    }

    private final AdminCredentials credentials;
    private final PasswordHasher hasher;
    private final Clock clock;

    private int wrongAttempts;
    private Instant blockedUntil;
    private boolean loggedIn;

    /**
     * Creates the login of the real program.
     *
     * @param credentials where the password is kept
     */
    public AdminAuth(AdminCredentials credentials) {
        this(credentials, new PasswordHasher(), Clock.systemUTC());
    }

    /**
     * @param credentials where the password is kept
     * @param hasher      turns passwords into verifiers
     * @param clock       the current time, for the 30-second block
     * @throws IllegalArgumentException if an argument is null
     */
    public AdminAuth(AdminCredentials credentials, PasswordHasher hasher, Clock clock) {
        if (credentials == null || hasher == null || clock == null) {
            throw new IllegalArgumentException("credentials, hasher and clock must not be null");
        }
        this.credentials = credentials;
        this.hasher = hasher;
        this.clock = clock;
    }

    /**
     * @return whether the first password must be set, the administrator can log in, or
     *         nobody can
     * @throws IOException if the credentials cannot be read
     */
    public AdminCredentials.Status status() throws IOException {
        return credentials.status();
    }

    /**
     * Sets the first administrator password (FR-A-02). Allowed only while no password was
     * ever set. On success the administrator is logged in.
     *
     * @param password     the new password
     * @param confirmation the same password typed again
     * @return what happened
     * @throws IOException if the credentials cannot be read or written
     */
    public SetupResult setFirstPassword(char[] password, char[] confirmation) throws IOException {
        if (password == null || confirmation == null) {
            throw new IllegalArgumentException("passwords must not be null");
        }
        if (credentials.status() != AdminCredentials.Status.NOT_SET_UP) {
            return SetupResult.ALREADY_SET_UP;
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return SetupResult.TOO_SHORT;
        }
        if (!Arrays.equals(password, confirmation)) {
            return SetupResult.NOT_SAME;
        }
        credentials.saveFirstVerifier(hasher.hash(password));
        wrongAttempts = 0;
        loggedIn = true;
        return SetupResult.DONE;
    }

    /**
     * Tries to log in (FR-A-01, FR-A-04).
     *
     * @param password the typed password
     * @return what happened
     * @throws IOException if the credentials cannot be read
     */
    public LoginResult login(char[] password) throws IOException {
        if (password == null) {
            throw new IllegalArgumentException("password must not be null");
        }
        AdminCredentials.Status status = credentials.status();
        if (status != AdminCredentials.Status.READY) {
            loggedIn = false;
            return new LoginResult(outcomeOf(status), 0, 0);
        }
        long secondsLeft = secondsBlocked();
        if (secondsLeft > 0) {
            return new LoginResult(Outcome.BLOCKED, 0, secondsLeft);
        }
        if (hasher.matches(password, credentials.readVerifier())) {
            wrongAttempts = 0;
            loggedIn = true;
            credentials.recordSetUp(); // in case the folder was copied without the database
            return new LoginResult(Outcome.LOGGED_IN, 0, 0);
        }
        wrongAttempts++;
        if (wrongAttempts >= MAX_WRONG_ATTEMPTS) {
            wrongAttempts = 0;
            blockedUntil = clock.instant().plus(BLOCK_TIME);
            return new LoginResult(Outcome.BLOCKED, 0, BLOCK_TIME.toSeconds());
        }
        return new LoginResult(Outcome.WRONG_PASSWORD, MAX_WRONG_ATTEMPTS - wrongAttempts, 0);
    }

    /** @return the login outcome for credentials that are not ready */
    private static Outcome outcomeOf(AdminCredentials.Status status) {
        return status == AdminCredentials.Status.NOT_SET_UP ? Outcome.NOT_SET_UP : Outcome.LOCKED;
    }

    /**
     * @return whole seconds until login is allowed again, rounded up; 0 if it is allowed now
     */
    public long secondsBlocked() {
        if (blockedUntil == null) {
            return 0;
        }
        Duration left = Duration.between(clock.instant(), blockedUntil);
        if (left.isNegative() || left.isZero()) {
            return 0;
        }
        return (left.toMillis() + 999) / 1000;
    }

    /** Ends the administrator session (FR-A-05). */
    public void logout() {
        loggedIn = false;
    }

    /** @return true while the administrator is logged in */
    public boolean isLoggedIn() {
        return loggedIn;
    }

    /**
     * The check the Question Manager makes before every operation (FR-A-12).
     *
     * @throws AdminAccessException if the administrator is not logged in
     */
    @Override
    public void requireAdmin() throws AdminAccessException {
        if (!loggedIn) {
            throw new AdminAccessException();
        }
    }
}
