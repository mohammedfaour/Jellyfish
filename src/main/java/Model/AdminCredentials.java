package Model;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.CodeSource;
import java.time.LocalDateTime;

/**
 * Where the administrator password is kept (SRS FR-A-02, FR-A-03, FR-A-13, DATA-05).
 * <ul>
 *   <li>The salted verifier of the password ({@link PasswordHasher}) is in its own file,
 *       {@value #FILE_NAME}, next to the runnable JAR, apart from the questions.</li>
 *   <li>The fact that the administrator was set up is recorded in a second small file,
 *       {@value #SETUP_FILE_NAME}, next to it. So if the credentials file is deleted later,
 *       the program knows that a password existed and stays locked instead of asking for a
 *       new one (FR-A-13).</li>
 * </ul>
 * The record is not kept in the questions database: that file is shared through Git and
 * handed in with the game, so a record in it would lock every other copy of the game, which
 * has no credentials file. Both administrator files stay on the computer where the password
 * was set.
 * <p>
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

    /** The file that records that a password was set. */
    public static final String SETUP_FILE_NAME = "admin.setup";

    /** What the administrator can do now. */
    public enum Status {
        /** No password was ever set: the first one may be set. */
        NOT_SET_UP,
        /** A password is set: the administrator can log in. */
        READY,
        /** A password was set but its file is missing or damaged: nobody can log in. */
        LOCKED
    }

    private final Path credentialsFile;
    private final Path setupFile;

    /**
     * @param credentialsFile the file with the password verifier
     * @param setupFile       the file that records that the password was set
     * @throws IllegalArgumentException if a path is null
     */
    public AdminCredentials(Path credentialsFile, Path setupFile) {
        if (credentialsFile == null || setupFile == null) {
            throw new IllegalArgumentException("files must not be null");
        }
        this.credentialsFile = credentialsFile;
        this.setupFile = setupFile;
    }

    /**
     * The credentials file of the running program: next to the runnable JAR, or in the
     * working folder when the program does not run from a JAR (same rule as the game
     * history and the questions database).
     *
     * @return where the password verifier is kept
     */
    public static Path defaultFile() {
        return nextToTheProgram(FILE_NAME);
    }

    /**
     * The set-up record of the running program, in the same folder as {@link #defaultFile()}.
     *
     * @return where the record that a password was set is kept
     */
    public static Path defaultSetupFile() {
        return nextToTheProgram(SETUP_FILE_NAME);
    }

    private static Path nextToTheProgram(String fileName) {
        CodeSource source = AdminCredentials.class.getProtectionDomain().getCodeSource();
        URL location = source == null ? null : source.getLocation();
        if (location != null) {
            try {
                Path jar = Path.of(location.toURI());
                if (Files.isRegularFile(jar)) {
                    return jar.resolveSibling(fileName);
                }
            } catch (URISyntaxException | IllegalArgumentException e) {
                // not a plain file location: fall back to the working folder
            }
        }
        return Path.of(System.getProperty("user.dir"), fileName);
    }

    /** @return the file with the password verifier */
    public Path getFile() {
        return credentialsFile;
    }

    /** @return the file that records that a password was set */
    public Path getSetupFile() {
        return setupFile;
    }

    /**
     * Reads the status without creating or changing any file.
     *
     * @return whether a password can be set, used, or neither
     * @throws IOException if the credentials file cannot be read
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
     * Saves the first password: writes the credentials file, then records that the
     * administrator was set up. An existing file is never overwritten.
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
     * copied with the credentials file but without the record. An existing record is kept.
     *
     * @throws IOException if the record cannot be written
     */
    void recordSetUp() throws IOException {
        if (isSetUpRecorded()) {
            return;
        }
        String text = "The administrator password of this game was set up on "
                + LocalDateTime.now().withNano(0) + "." + System.lineSeparator()
                + "While this file exists, a missing " + FILE_NAME
                + " locks the Question Manager (FR-A-13)." + System.lineSeparator();
        try {
            Files.writeString(setupFile, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            // written at the same moment by another run: the record exists, which is enough
        }
    }

    /** @return true if a password was set before on this copy of the game */
    boolean isSetUpRecorded() {
        return Files.exists(setupFile);
    }

    private String readFile() throws IOException {
        return Files.readString(credentialsFile, StandardCharsets.UTF_8).strip();
    }
}
