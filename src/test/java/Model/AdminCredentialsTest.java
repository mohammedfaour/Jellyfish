package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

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

    private AdminCredentials credentials() {
        return new AdminCredentials(credentialsFile(), folder.resolve(QuestionRepository.FILE_NAME));
    }

    private String verifier() {
        return hasher.hash("Jellyfish2026".toCharArray());
    }

    @Test
    void aNewGameFolderIsNotSetUp() throws IOException {
        assertEquals(AdminCredentials.Status.NOT_SET_UP, credentials().status());
        assertFalse(Files.exists(credentialsFile()), "reading the status creates no file");
    }

    @Test
    void savingTheFirstVerifierMakesTheLoginReady() throws IOException {
        AdminCredentials credentials = credentials();
        String verifier = verifier();

        credentials.saveFirstVerifier(verifier);

        assertEquals(AdminCredentials.Status.READY, credentials.status());
        assertEquals(verifier, credentials.readVerifier());
        assertEquals(verifier, Files.readString(credentialsFile(), StandardCharsets.UTF_8).strip());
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
    void aCopiedFolderWithoutTheDatabaseIsReadyAndGetsItsRecordBack() throws IOException {
        Files.writeString(credentialsFile(), verifier(), StandardCharsets.UTF_8);
        AdminCredentials credentials = credentials();

        assertEquals(AdminCredentials.Status.READY, credentials.status());
        assertFalse(credentials.isSetUpRecorded());

        credentials.recordSetUp();
        credentials.recordSetUp(); // a second time changes nothing

        assertTrue(credentials.isSetUpRecorded());
    }

    @Test
    void theSetUpRecordDoesNotTouchTheQuestions() throws IOException {
        QuestionRepository questions = new QuestionRepository(folder.resolve(QuestionRepository.FILE_NAME));
        questions.createIfMissing();
        int before = questions.count();

        credentials().saveFirstVerifier(verifier());

        assertEquals(before, questions.count());
    }

    @Test
    void onlyAVerifierCanBeSaved() {
        assertThrows(IllegalArgumentException.class,
                () -> credentials().saveFirstVerifier("Jellyfish2026"));
        assertFalse(Files.exists(credentialsFile()));
    }

    @Test
    void theDefaultFileHasTheCredentialsFileName() {
        assertEquals(AdminCredentials.FILE_NAME,
                AdminCredentials.defaultFile().getFileName().toString());
    }

    @Test
    void missingPathsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AdminCredentials(null, folder));
        assertThrows(IllegalArgumentException.class, () -> new AdminCredentials(folder, null));
    }
}
