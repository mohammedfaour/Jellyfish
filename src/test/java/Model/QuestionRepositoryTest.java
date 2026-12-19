package Model;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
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
import java.util.concurrent.TimeUnit;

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
 * Test fixture, as in the JUnit practice:
 * <ul>
 *   <li>{@link #loadTheBundledQuestionsOnce()} ({@code @BeforeAll}) reads the bundled questions
 *       file once for the whole class; {@link #forgetTheBundledQuestions()} ({@code @AfterAll})
 *       lets it go at the end.</li>
 *   <li>{@link #createAnEmptyDatabase()} ({@code @BeforeEach}) gives every test a new database
 *       whose table exists but has no questions; {@link #closeTheDatabase()} ({@code @AfterEach})
 *       drops the repository, and JUnit deletes the temporary folder with its file.</li>
 * </ul>
 * The test IDs QR-01 .. QR-17 are the IDs of the JUnit results table in the test report.
 * <p>
 * Written by Muhammad Faour (Iteration 3, personal JUnit class).
 */
class QuestionRepositoryTest {

    @TempDir
    Path folder;

    private Path file() {
        return folder.resolve(QuestionRepository.FILE_NAME);
    }

    /** A database file that no test has created yet (for the tests of the first start). */
    private Path freshFile() {
        return folder.resolve("fresh-" + QuestionRepository.FILE_NAME);
    }

    /** The questions of the bundled questions file, read once by {@link #loadTheBundledQuestionsOnce()}. */
    private static List<Question> bundledQuestions;

    /** The repository of the test: a new database with an empty table (see {@link #createAnEmptyDatabase()}). */
    private QuestionRepository repository;

    // ------------------------------------------------------------------ test fixture

    @BeforeAll
    static void loadTheBundledQuestionsOnce() throws Exception {
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            bundledQuestions = QuestionLoader.read(in);
        }
        assertTrue(bundledQuestions.size() >= QuestionBank.MIN_TOTAL,
                "the bundled questions file must have at least 30 questions");
    }

    @AfterAll
    static void forgetTheBundledQuestions() {
        bundledQuestions = null;
    }

    @BeforeEach
    void createAnEmptyDatabase() throws Exception {
        repository = new QuestionRepository(file());
        repository.createIfMissing();
        execute("DELETE FROM questions");
        assertEquals(0, repository.count(), "every test starts with an empty table");
    }

    @AfterEach
    void closeTheDatabase() {
        repository = null; // JUnit deletes the temporary folder and the database file in it
    }

    /** Runs SQL on the test file directly, around the repository. */
    private void execute(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file());
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /** The questions of the bundled questions file, read the same way the game reads them. */
    private static List<Question> bundled() {
        return bundledQuestions;
    }

    private static long bundledOfLevel(QuestionLevel level) {
        return bundled().stream().filter(q -> q.getLevel() == level).count();
    }

    private static Question question(String text, int correctIndex, QuestionLevel level) {
        return new Question(text, List.of("Answer A", "Answer B", "Answer C", "Answer D"),
                correctIndex, level);
    }

    // ------------------------------------------------------------------ creating

    @Test
    @DisplayName("QR-01 The first start creates the database and imports the bundled questions")
    @Timeout(value = 5, unit = TimeUnit.SECONDS) // importing every question must stay fast
    void createIfMissingCreatesTheFileAndImportsTheBundledQuestions() throws Exception {
        QuestionRepository fresh = new QuestionRepository(freshFile());

        int imported = fresh.createIfMissing();

        assertTrue(Files.exists(freshFile()), "the database file was created");
        assertEquals(bundled().size(), imported, "number of imported questions");
        assertEquals(bundled().size(), fresh.count(), "number of saved questions");
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(bundledOfLevel(level), fresh.findByLevel(level).size(),
                    "questions of " + level);
            assertTrue(fresh.findByLevel(level).size() >= QuestionBank.MIN_PER_LEVEL,
                    "at least 10 questions of " + level);
        }
    }

    @Test
    @DisplayName("QR-02 Starting again never imports the bundled questions a second time")
    void createIfMissingNeverImportsAgainIntoATableThatHasQuestions() throws Exception {
        QuestionRepository fresh = new QuestionRepository(freshFile());
        fresh.createIfMissing();
        fresh.add(question("A question added by the administrator?", 0, QuestionLevel.EASY));

        int importedAgain = fresh.createIfMissing();

        assertEquals(0, importedAgain, "nothing is imported the second time");
        assertEquals(bundled().size() + 1, fresh.count(), "the bundled questions and the added one");
    }

    // ------------------------------------------------------------------ adding and reading

    @Test
    @DisplayName("QR-03 A new question gets an ID and is read back the same")
    void addGivesTheQuestionAnIdAndItCanBeReadBack() throws Exception {
        Question original = question("What does MVC stand for?", 2, QuestionLevel.MEDIUM);

        StoredQuestion saved = repository.add(original);
        List<StoredQuestion> all = repository.findAll();

        assertTrue(saved.id() > 0, "the new question has an ID");
        assertEquals(1, all.size(), "number of saved questions");
        assertEquals(saved.id(), all.get(0).id(), "the ID read back");
        assertEquals(original, all.get(0).question(), "the question read back");
    }

    @Test
    @DisplayName("QR-04 The correct answer and the level are kept")
    void theCorrectAnswerAndTheLevelSurviveTheDatabase() throws Exception {
        repository.add(question("Which answer is the last one?", 3, QuestionLevel.HARD));

        Question read = repository.findAll().get(0).question();

        assertEquals(3, read.getCorrectIndex(), "correct index");  // saved as 4 in the table, read as 3
        assertEquals("Answer D", read.getCorrectAnswer(), "correct answer");
        assertEquals(QuestionLevel.HARD, read.getLevel(), "level");
    }

    @Test
    @DisplayName("QR-05 The same text cannot be added twice, even in other letter case (FR-A-10)")
    void theSameTextCannotBeAddedTwiceEvenInOtherLetterCase() throws Exception {
        repository.add(question("What is a user story?", 0, QuestionLevel.EASY));

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> repository.add(question("WHAT IS A USER STORY?", 1, QuestionLevel.HARD)));

        assertEquals("A question with the same text already exists", error.getMessage(), "error message");
        assertEquals(1, repository.count(), "the second question was not saved");
    }

    @Test
    @DisplayName("QR-06 Quotes and SQL in the text are saved as plain text (no SQL injection)")
    void textWithQuotesAndSqlIsSavedAsItIs() throws Exception {
        String text = "What's wrong with 'x'; DROP TABLE questions; --?";

        repository.add(question(text, 1, QuestionLevel.HARD));

        assertEquals(text, repository.findAll().get(0).question().getText(), "the text read back");
        assertEquals(1, repository.count(), "the table is still there");
    }

    @Test
    @DisplayName("QR-07 Reading one level gives only questions of that level")
    void findByLevelReturnsOnlyTheQuestionsOfThatLevel() throws Exception {
        repository.add(question("Easy one?", 0, QuestionLevel.EASY));
        repository.add(question("Hard one?", 0, QuestionLevel.HARD));
        repository.add(question("Another easy one?", 0, QuestionLevel.EASY));

        List<StoredQuestion> easy = repository.findByLevel(QuestionLevel.EASY);

        assertEquals(2, easy.size(), "number of Easy questions");
        for (StoredQuestion stored : easy) {
            assertEquals(QuestionLevel.EASY, stored.question().getLevel(), "level of each question read");
        }
        assertEquals(0, repository.findByLevel(QuestionLevel.MEDIUM).size(), "number of Medium questions");
    }

    // ------------------------------------------------------------------ changing

    @Test
    @DisplayName("QR-08 Editing a question keeps its ID (FR-A-08)")
    void updateReplacesTheSavedQuestion() throws Exception {
        StoredQuestion saved = repository.add(question("Old text?", 0, QuestionLevel.EASY));
        Question changed = question("New text?", 2, QuestionLevel.MEDIUM);

        repository.update(saved.id(), changed);

        List<StoredQuestion> all = repository.findAll();
        assertEquals(1, all.size(), "still one question");
        assertEquals(saved.id(), all.get(0).id(), "the ID did not change");
        assertEquals(changed, all.get(0).question(), "the new content");
    }

    @Test
    @DisplayName("QR-09 Editing a question that does not exist is rejected")
    void updateOfAQuestionThatDoesNotExistIsRejected() throws Exception {

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> repository.update(999, question("Any text?", 0, QuestionLevel.EASY)));

        assertEquals("There is no question number 999", error.getMessage(), "error message");
        assertEquals(0, repository.count(), "nothing was saved");
    }

    @Test
    @DisplayName("QR-10 A rejected edit changes nothing (FR-A-10)")
    void updateToTheTextOfAnotherQuestionIsRejectedAndNothingChanges() throws Exception {
        repository.add(question("First question?", 0, QuestionLevel.EASY));
        StoredQuestion second = repository.add(question("Second question?", 1, QuestionLevel.EASY));

        assertThrows(QuestionStorageException.class,
                () -> repository.update(second.id(), question("First question?", 2, QuestionLevel.HARD)));

        assertEquals("Second question?", repository.findAll().get(1).question().getText(),
                "the second question kept its text");
    }

    @Test
    @DisplayName("QR-11 A question can be deleted only once")
    void deleteRemovesTheQuestionOnlyOnce() throws Exception {
        StoredQuestion saved = repository.add(question("To be deleted?", 0, QuestionLevel.EASY));

        assertTrue(repository.delete(saved.id()), "the first delete deletes it");
        assertFalse(repository.delete(saved.id()), "the second delete finds nothing");
        assertEquals(0, repository.count(), "no questions left");
    }

    @Test
    @DisplayName("QR-12 The ID of a deleted question is never given again")
    void theIdOfADeletedQuestionIsNeverGivenAgain() throws Exception {
        StoredQuestion first = repository.add(question("First?", 0, QuestionLevel.EASY));
        repository.delete(first.id());

        StoredQuestion next = repository.add(question("Next?", 0, QuestionLevel.EASY));

        assertNotEquals(first.id(), next.id(), "the new question has a new ID");
    }

    // ------------------------------------------------------------------ the game and bad data

    @Test
    @DisplayName("QR-13 The game gets every saved question, also one added by the administrator")
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void loadBankGivesTheGameEverySavedQuestion() throws Exception {
        QuestionRepository fresh = new QuestionRepository(freshFile());
        fresh.createIfMissing();
        fresh.add(question("A new medium question?", 1, QuestionLevel.MEDIUM));

        QuestionBank bank = fresh.loadBank(new Random(1));

        assertEquals(bundled().size() + 1, bank.size(), "questions in the game's bank");
        assertEquals(bundledOfLevel(QuestionLevel.MEDIUM) + 1,
                bank.getQuestions(QuestionLevel.MEDIUM).size(), "Medium questions in the bank");
        assertTrue(bank.meetsMinimum(), "the bank has 30 questions and 10 per level");
    }

    @Test
    @DisplayName("QR-14 Importing saves all questions or none (one transaction)")
    void importAllSavesAllQuestionsOrNone() throws Exception {
        List<Question> twoWithTheSameText = List.of(
                question("Same text?", 0, QuestionLevel.EASY),
                question("Same text?", 1, QuestionLevel.HARD));

        assertThrows(QuestionStorageException.class, () -> repository.importAll(twoWithTheSameText));

        assertEquals(0, repository.count(), "the first question was rolled back too");
    }

    @Test
    @DisplayName("QR-15 A broken row in the database is reported, not skipped (DATA-06)")
    void aBrokenRowInTheFileIsReportedNotSkipped() throws Exception {
        // Written around the repository: two equal answers, which a Question never allows.
        execute("INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                + "VALUES ('Broken?', 'Same', 'Same', 'C', 'D', 1, 'EASY')");

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                repository::findAll);

        assertTrue(error.getMessage().startsWith("Question number "), error.getMessage());
        assertEquals(1, repository.count(), "nothing was deleted or changed (DATA-06)");
    }

    @Test
    @DisplayName("QR-16 The table itself rejects a wrong level or correct answer")
    void theTableRejectsAWrongLevelOrCorrectAnswerEvenWithoutTheJavaChecks() throws Exception {
        assertThrows(SQLException.class, () -> execute(
                "INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                        + "VALUES ('Level?', 'A', 'B', 'C', 'D', 1, 'easy')"));
        assertThrows(SQLException.class, () -> execute(
                "INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                        + "VALUES ('Correct?', 'A', 'B', 'C', 'D', 5, 'EASY')"));
    }

    @Test
    @DisplayName("QR-17 Null arguments are rejected")
    void nullArgumentsAreRejected() throws Exception {

        assertThrows(IllegalArgumentException.class, () -> new QuestionRepository(null));
        assertThrows(IllegalArgumentException.class, () -> repository.add(null));
        assertThrows(IllegalArgumentException.class, () -> repository.update(1, null));
        assertThrows(IllegalArgumentException.class, () -> repository.findByLevel(null));
        assertThrows(IllegalArgumentException.class, () -> repository.importAll(null));
    }
}
