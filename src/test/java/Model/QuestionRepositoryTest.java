package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link QuestionRepository}, the SQLite questions database (FR-Q-01,
 * FR-A-07..09, DATA-06). Every test works on its own database file in a temporary folder,
 * so the tests never touch the real {@code questions.db} and do not depend on each other.
 * <p>
 * Written by Muhammad Faour (Iteration 3, personal JUnit class).
 */
class QuestionRepositoryTest {

    @TempDir
    Path folder;

    private Path file() {
        return folder.resolve(QuestionRepository.FILE_NAME);
    }

    /** A repository whose table exists but has no questions. */
    private QuestionRepository emptyRepository() throws Exception {
        QuestionRepository repository = new QuestionRepository(file());
        repository.createIfMissing();
        execute("DELETE FROM questions");
        return repository;
    }

    /** Runs SQL on the test file directly, around the repository. */
    private void execute(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file());
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** The questions of the bundled questions file, read the same way the game reads them. */
    private static List<Question> bundled() throws Exception {
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            return QuestionLoader.read(in);
        }
    }

    private static long bundledOfLevel(QuestionLevel level) throws Exception {
        return bundled().stream().filter(q -> q.getLevel() == level).count();
    }

    private static Question question(String text, int correctIndex, QuestionLevel level) {
        return new Question(text, List.of("Answer A", "Answer B", "Answer C", "Answer D"),
                correctIndex, level);
    }

    // ------------------------------------------------------------------ creating

    @Test
    void createIfMissingCreatesTheFileAndImportsTheBundledQuestions() throws Exception {
        QuestionRepository repository = new QuestionRepository(file());

        int imported = repository.createIfMissing();

        assertTrue(Files.exists(file()));
        assertEquals(bundled().size(), imported);
        assertEquals(bundled().size(), repository.count());
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(bundledOfLevel(level), repository.findByLevel(level).size(),
                    "questions of " + level);
            assertTrue(repository.findByLevel(level).size() >= QuestionBank.MIN_PER_LEVEL);
        }
    }

    @Test
    void createIfMissingNeverImportsAgainIntoATableThatHasQuestions() throws Exception {
        QuestionRepository repository = new QuestionRepository(file());
        repository.createIfMissing();
        repository.add(question("A question added by the administrator?", 0, QuestionLevel.EASY));

        int importedAgain = repository.createIfMissing();

        assertEquals(0, importedAgain);
        assertEquals(bundled().size() + 1, repository.count());
    }

    // ------------------------------------------------------------------ adding and reading

    @Test
    void addGivesTheQuestionAnIdAndItCanBeReadBack() throws Exception {
        QuestionRepository repository = emptyRepository();
        Question original = question("What does MVC stand for?", 2, QuestionLevel.MEDIUM);

        StoredQuestion saved = repository.add(original);
        List<StoredQuestion> all = repository.findAll();

        assertTrue(saved.id() > 0);
        assertEquals(1, all.size());
        assertEquals(saved.id(), all.get(0).id());
        assertEquals(original, all.get(0).question());
    }

    @Test
    void theCorrectAnswerAndTheLevelSurviveTheDatabase() throws Exception {
        QuestionRepository repository = emptyRepository();
        repository.add(question("Which answer is the last one?", 3, QuestionLevel.HARD));

        Question read = repository.findAll().get(0).question();

        assertEquals(3, read.getCorrectIndex());      // saved as 4 in the table, read as 3
        assertEquals("Answer D", read.getCorrectAnswer());
        assertEquals(QuestionLevel.HARD, read.getLevel());
    }

    @Test
    void theSameTextCannotBeAddedTwiceEvenInOtherLetterCase() throws Exception {
        QuestionRepository repository = emptyRepository();
        repository.add(question("What is a user story?", 0, QuestionLevel.EASY));

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> repository.add(question("WHAT IS A USER STORY?", 1, QuestionLevel.HARD)));

        assertEquals("A question with the same text already exists", error.getMessage());
        assertEquals(1, repository.count());
    }

    @Test
    void textWithQuotesAndSqlIsSavedAsItIs() throws Exception {
        QuestionRepository repository = emptyRepository();
        String text = "What's wrong with 'x'; DROP TABLE questions; --?";

        repository.add(question(text, 1, QuestionLevel.HARD));

        assertEquals(text, repository.findAll().get(0).question().getText());
        assertEquals(1, repository.count());           // the table is still there
    }

    @Test
    void findByLevelReturnsOnlyTheQuestionsOfThatLevel() throws Exception {
        QuestionRepository repository = emptyRepository();
        repository.add(question("Easy one?", 0, QuestionLevel.EASY));
        repository.add(question("Hard one?", 0, QuestionLevel.HARD));
        repository.add(question("Another easy one?", 0, QuestionLevel.EASY));

        List<StoredQuestion> easy = repository.findByLevel(QuestionLevel.EASY);

        assertEquals(2, easy.size());
        for (StoredQuestion stored : easy) {
            assertEquals(QuestionLevel.EASY, stored.question().getLevel());
        }
        assertEquals(0, repository.findByLevel(QuestionLevel.MEDIUM).size());
    }

    // ------------------------------------------------------------------ changing

    @Test
    void updateReplacesTheSavedQuestion() throws Exception {
        QuestionRepository repository = emptyRepository();
        StoredQuestion saved = repository.add(question("Old text?", 0, QuestionLevel.EASY));
        Question changed = question("New text?", 2, QuestionLevel.MEDIUM);

        repository.update(saved.id(), changed);

        List<StoredQuestion> all = repository.findAll();
        assertEquals(1, all.size());
        assertEquals(saved.id(), all.get(0).id());
        assertEquals(changed, all.get(0).question());
    }

    @Test
    void updateOfAQuestionThatDoesNotExistIsRejected() throws Exception {
        QuestionRepository repository = emptyRepository();

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> repository.update(999, question("Any text?", 0, QuestionLevel.EASY)));

        assertEquals("There is no question number 999", error.getMessage());
        assertEquals(0, repository.count());
    }

    @Test
    void updateToTheTextOfAnotherQuestionIsRejectedAndNothingChanges() throws Exception {
        QuestionRepository repository = emptyRepository();
        repository.add(question("First question?", 0, QuestionLevel.EASY));
        StoredQuestion second = repository.add(question("Second question?", 1, QuestionLevel.EASY));

        assertThrows(QuestionStorageException.class,
                () -> repository.update(second.id(), question("First question?", 2, QuestionLevel.HARD)));

        assertEquals("Second question?", repository.findAll().get(1).question().getText());
    }

    @Test
    void deleteRemovesTheQuestionOnlyOnce() throws Exception {
        QuestionRepository repository = emptyRepository();
        StoredQuestion saved = repository.add(question("To be deleted?", 0, QuestionLevel.EASY));

        assertTrue(repository.delete(saved.id()));
        assertFalse(repository.delete(saved.id()));
        assertEquals(0, repository.count());
    }

    @Test
    void theIdOfADeletedQuestionIsNeverGivenAgain() throws Exception {
        QuestionRepository repository = emptyRepository();
        StoredQuestion first = repository.add(question("First?", 0, QuestionLevel.EASY));
        repository.delete(first.id());

        StoredQuestion next = repository.add(question("Next?", 0, QuestionLevel.EASY));

        assertNotEquals(first.id(), next.id());
    }

    // ------------------------------------------------------------------ the game and bad data

    @Test
    void loadBankGivesTheGameEverySavedQuestion() throws Exception {
        QuestionRepository repository = new QuestionRepository(file());
        repository.createIfMissing();
        repository.add(question("A new medium question?", 1, QuestionLevel.MEDIUM));

        QuestionBank bank = repository.loadBank(new Random(1));

        assertEquals(bundled().size() + 1, bank.size());
        assertEquals(bundledOfLevel(QuestionLevel.MEDIUM) + 1,
                bank.getQuestions(QuestionLevel.MEDIUM).size());
        assertTrue(bank.meetsMinimum());
    }

    @Test
    void importAllSavesAllQuestionsOrNone() throws Exception {
        QuestionRepository repository = emptyRepository();
        List<Question> twoWithTheSameText = List.of(
                question("Same text?", 0, QuestionLevel.EASY),
                question("Same text?", 1, QuestionLevel.HARD));

        assertThrows(QuestionStorageException.class, () -> repository.importAll(twoWithTheSameText));

        assertEquals(0, repository.count());    // the first one was rolled back too
    }

    @Test
    void aBrokenRowInTheFileIsReportedNotSkipped() throws Exception {
        QuestionRepository repository = emptyRepository();
        // Written around the repository: two equal answers, which a Question never allows.
        execute("INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                + "VALUES ('Broken?', 'Same', 'Same', 'C', 'D', 1, 'EASY')");

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                repository::findAll);

        assertTrue(error.getMessage().startsWith("Question number "), error.getMessage());
        assertEquals(1, repository.count());    // nothing was deleted or changed (DATA-06)
    }

    @Test
    void theTableRejectsAWrongLevelOrCorrectAnswerEvenWithoutTheJavaChecks() throws Exception {
        emptyRepository();

        assertThrows(SQLException.class, () -> execute(
                "INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                        + "VALUES ('Level?', 'A', 'B', 'C', 'D', 1, 'easy')"));
        assertThrows(SQLException.class, () -> execute(
                "INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                        + "VALUES ('Correct?', 'A', 'B', 'C', 'D', 5, 'EASY')"));
    }

    @Test
    void nullArgumentsAreRejected() throws Exception {
        QuestionRepository repository = emptyRepository();

        assertThrows(IllegalArgumentException.class, () -> new QuestionRepository(null));
        assertThrows(IllegalArgumentException.class, () -> repository.add(null));
        assertThrows(IllegalArgumentException.class, () -> repository.update(1, null));
        assertThrows(IllegalArgumentException.class, () -> repository.findByLevel(null));
        assertThrows(IllegalArgumentException.class, () -> repository.importAll(null));
    }
}
