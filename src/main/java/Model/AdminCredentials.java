package Model;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.CodeSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

/**
 * Where the administrator password is kept (SRS FR-A-02, FR-A-03, FR-A-13, DATA-05).
 * <ul>
 *   <li>The salted verifier of the password ({@link PasswordHasher}) is in its own file,
 *       {@value #FILE_NAME}, next to the runnable JAR, apart from the questions.</li>
 *   <li>The fact that the administrator was set up is recorded in the questions database,
 *       in the table {@code admin_setup}. So if the credentials file is deleted later, the
 *       program knows that a password existed and stays locked instead of asking for a new
 *       one (FR-A-13). The questions themselves are not touched.</li>
 * </ul>
 * The three states:
 * <ul>
 *   <li>{@link Status#NOT_SET_UP}: no credentials file and no record: the first password
 *       may be set (FR-A-02).</li>
 *   <li>{@link Status#READY}: the credentials file holds a well-formed verifier.</li>
 *   <li>{@link Status#LOCKED}: the record says a password was set, but the file is missing,
 *       or the file is damaged. Question Management stays closed until an authorized person
 *       restores the file (FR-A-13, DATA-05).</li>
 * </ul>
 */
public final class AdminCredentials {

    /** The credentials file of the running program. */
    public static final String FILE_NAME = "admin.credentials";

    /** What the administrator can do now. */
    public enum Status {
        /** No password was ever set: the first one may be set. */
        NOT_SET_UP,
        /** A password is set: the administrator can log in. */
        READY,
        /** A password was set but its file is missing or damaged: nobody can log in. */
        LOCKED
    }

    private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS admin_setup ("
            + "id INTEGER PRIMARY KEY CHECK (id = 1), set_up_at TEXT NOT NULL)";

    private final Path credentialsFile;
    private final Path databaseFile;

    /**
     * @param credentialsFile the file with the password verifier
     * @param databaseFile    the questions database, which records that the password was set
     * @throws IllegalArgumentException if a path is null
     */
    public AdminCredentials(Path credentialsFile, Path databaseFile) {
        if (credentialsFile == null || databaseFile == null) {
            throw new IllegalArgumentException("files must not be null");
        }
        this.credentialsFile = credentialsFile;
        this.databaseFile = databaseFile;
    }

    /**
     * The credentials file of the running program: next to the runnable JAR, or in the
     * working folder when the program does not run from a JAR (same rule as the game
     * history and the questions database).
     *
     * @return where the password verifier is kept
     */
    public static Path defaultFile() {
        CodeSource source = AdminCredentials.class.getProtectionDomain().getCodeSource();
        URL location = source == null ? null : source.getLocation();
        if (location != null) {
            try {
                Path jar = Path.of(location.toURI());
                if (Files.isRegularFile(jar)) {
                    return jar.resolveSibling(FILE_NAME);
                }
            } catch (URISyntaxException | IllegalArgumentException e) {
                // not a plain file location: fall back to the working folder
            }
        }
        return Path.of(System.getProperty("user.dir"), FILE_NAME);
    }

    /** @return the file with the password verifier */
    public Path getFile() {
        return credentialsFile;
    }

    /**
     * @return whether a password can be set, used, or neither
     * @throws IOException if the file or the database cannot be read
     */
    public Status status() throws IOException {
        if (Files.exists(credentialsFile)) {
            return PasswordHasher.isWellFormed(readFile()) ? Status.READY : Status.LOCKED;
        }
        return isSetUpRecorded() ? Status.LOCKED : Status.NOT_SET_UP;
    }

    /**
     * @return the saved password verifier
     * @throws IOException if there is none, or it is damaged
     */
    String readVerifier() throws IOException {
        String verifier = readFile();
        if (!PasswordHasher.isWellFormed(verifier)) {
            throw new IOException("The administrator credentials file is damaged: " + credentialsFile);
        }
        return verifier;
    }

    /**
     * Saves the first password: writes the credentials file, then records in the database
     * that the administrator was set up. An existing file is never overwritten.
     *
     * @param verifier the verifier of the new password
     * @throws IOException if the status is not {@link Status#NOT_SET_UP}, or a file cannot
     *                     be written
     */
    void saveFirstVerifier(String verifier) throws IOException {
        if (!PasswordHasher.isWellFormed(verifier)) {
            throw new IllegalArgumentException("not a password verifier");
        }
        if (status() != Status.NOT_SET_UP) {
            throw new IOException("The administrator password is already set");
        }
        Files.writeString(credentialsFile, verifier + System.lineSeparator(),
                StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        recordSetUp();
    }

    /**
     * Records the set-up if the record is missing, for example when the game folder was
     * copied with the credentials file but without the questions database.
     *
     * @throws IOException if the database cannot be written
     */
    void recordSetUp() throws IOException {
        try (Connection connection = open()) {
            try (Statement sql = connection.createStatement()) {
                sql.execute(CREATE_TABLE);
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT OR IGNORE INTO admin_setup (id, set_up_at) VALUES (1, ?)")) {
                insert.setString(1, LocalDateTime.now().withNano(0).toString());
                insert.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IOException("Cannot record the administrator set-up in "
                    + databaseFile + ": " + e.getMessage(), e);
        }
    }

    /** @return true if the database says that a password was set before */
    boolean isSetUpRecorded() throws IOException {
        try (Connection connection = open(); Statement sql = connection.createStatement()) {
            sql.execute(CREATE_TABLE);
            try (ResultSet rows = sql.executeQuery("SELECT COUNT(*) FROM admin_setup")) {
                return rows.next() && rows.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IOException("Cannot read the administrator set-up from "
                    + databaseFile + ": " + e.getMessage(), e);
        }
    }

    private String readFile() throws IOException {
        return Files.readString(credentialsFile, StandardCharsets.UTF_8).strip();
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databaseFile.toAbsolutePath());
    }
}
