package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link AdminCredentials}: the credentials file and the set-up record
 * (SRS FR-A-02, FR-A-13, DATA-05). Every test uses its own temporary folder.
 */
class AdminCredentialsTest {

    @TempDir
    Path folder;

    private final PasswordHasher hasher = new PasswordHasher(1_000, new SecureRandom());

    private Path credentialsFile() {
        return folder.resolve(AdminCredentials.FILE_NAME);
    }

    private Path setupFile() {
        return folder.resolve(AdminCredentials.SETUP_FILE_NAME);
    }

    private AdminCredentials credentials() {
        return new AdminCredentials(credentialsFile(), setupFile());
    }

    private String verifier() {
        return hasher.hash("Jellyfish2026".toCharArray());
    }

    @Test
    void aNewGameFolderIsNotSetUpAndReadingTheStatusCreatesNoFile() throws IOException {
        assertEquals(AdminCredentials.Status.NOT_SET_UP, credentials().status());

        assertFalse(Files.exists(credentialsFile()));
        assertFalse(Files.exists(setupFile()));
        assertFalse(Files.exists(folder.resolve(QuestionRepository.FILE_NAME)),
                "the questions database is not created by the login");
    }

    @Test
    void savingTheFirstVerifierMakesTheLoginReadyAndRecordsTheSetUp() throws IOException {
        AdminCredentials credentials = credentials();
        String verifier = verifier();

        credentials.saveFirstVerifier(verifier);

        assertEquals(AdminCredentials.Status.READY, credentials.status());
        assertEquals(verifier, credentials.readVerifier());
        assertEquals(verifier, Files.readString(credentialsFile(), StandardCharsets.UTF_8).strip());
        assertTrue(Files.exists(setupFile()));
    }

    @Test
    void deletingTheFileAfterSetUpLocksInsteadOfAskingForANewPassword() throws IOException {
        AdminCredentials credentials = credentials();
        credentials.saveFirstVerifier(verifier());

        Files.delete(credentialsFile());

        assertEquals(AdminCredentials.Status.LOCKED, credentials.status(), "FR-A-13");
        assertThrows(IOException.class, () -> credentials.saveFirstVerifier(verifier()));
        assertFalse(Files.exists(credentialsFile()), "no new password was saved");
    }

    @Test
    void aSharedQuestionsDatabaseWithAnOldSetUpRecordDoesNotLock() throws Exception {
        // the questions.db in Git had the record of the earlier version: it must not count
        try (Connection db = DriverManager.getConnection(
                "jdbc:sqlite:" + folder.resolve(QuestionRepository.FILE_NAME).toAbsolutePath());
             Statement sql = db.createStatement()) {
            sql.execute("CREATE TABLE admin_setup (id INTEGER PRIMARY KEY, set_up_at TEXT NOT NULL)");
            sql.execute("INSERT INTO admin_setup VALUES (1, '2026-12-14T15:46:36')");
        } catch (SQLException e) {
            throw new IOException(e);
        }

        assertEquals(AdminCredentials.Status.NOT_SET_UP, credentials().status(),
                "a new copy of the game asks for the first password (FR-A-02)");
    }

    @Test
    void aDamagedFileLocks() throws IOException {
        Files.writeString(credentialsFile(), "not a verifier", StandardCharsets.UTF_8);

        assertEquals(AdminCredentials.Status.LOCKED, credentials().status(), "DATA-05");
        assertThrows(IOException.class, () -> credentials().readVerifier());
    }

    @Test
    void aSecondFirstPasswordIsRefusedAndTheFileIsKept() throws IOException {
        AdminCredentials credentials = credentials();
        String first = verifier();
        credentials.saveFirstVerifier(first);

        assertThrows(IOException.class, () -> credentials.saveFirstVerifier(verifier()));

        assertEquals(first, credentials.readVerifier());
    }

    @Test
    void aCopiedFolderWithoutTheRecordIsReadyAndGetsItsRecordBack() throws IOException {
        Files.writeString(credentialsFile(), verifier(), StandardCharsets.UTF_8);
        AdminCredentials credentials = credentials();

        assertEquals(AdminCredentials.Status.READY, credentials.status());
        assertFalse(credentials.isSetUpRecorded());

        credentials.recordSetUp();
        String record = Files.readString(setupFile(), StandardCharsets.UTF_8);
        credentials.recordSetUp(); // a second time changes nothing

        assertTrue(credentials.isSetUpRecorded());
        assertEquals(record, Files.readString(setupFile(), StandardCharsets.UTF_8));
    }

    @Test
    void theSetUpDoesNotTouchTheQuestions() throws IOException {
        QuestionRepository questions = new QuestionRepository(folder.resolve(QuestionRepository.FILE_NAME));
        questions.createIfMissing();
        int before = questions.count();
        byte[] database = Files.readAllBytes(questions.getFile());

        credentials().saveFirstVerifier(verifier());

        assertEquals(before, questions.count());
        assertArrayEquals(database, Files.readAllBytes(questions.getFile()),
                "the questions database file is not changed at all");
    }

    @Test
    void onlyAVerifierCanBeSaved() {
        assertThrows(IllegalArgumentException.class,
                () -> credentials().saveFirstVerifier("Jellyfish2026"));
        assertFalse(Files.exists(credentialsFile()));
        assertFalse(Files.exists(setupFile()));
    }

    @Test
    void theDefaultFilesAreSideBySide() {
        Path credentials = AdminCredentials.defaultFile();
        Path setup = AdminCredentials.defaultSetupFile();

        assertEquals(AdminCredentials.FILE_NAME, credentials.getFileName().toString());
        assertEquals(AdminCredentials.SETUP_FILE_NAME, setup.getFileName().toString());
        assertEquals(credentials.getParent(), setup.getParent());
    }

    @Test
    void missingPathsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AdminCredentials(null, folder));
        assertThrows(IllegalArgumentException.class, () -> new AdminCredentials(folder, null));
    }
}
