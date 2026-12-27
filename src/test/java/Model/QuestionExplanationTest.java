package Model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the explanation of a question (bonus): why the correct answer is right. It is read
 * from the questions file, saved in the database, changed in the Question Manager and shown
 * in the question window after the answer.
 */
class QuestionExplanationTest {

    private static final List<String> ANSWERS = List.of("Model", "View", "Controller", "Main");

    @TempDir
    Path folder;

    private static Question question(String text, String explanation) {
        return new Question(text, ANSWERS, 0, QuestionLevel.EASY, explanation);
    }

    private static List<Question> bundled() throws Exception {
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            return QuestionLoader.read(in);
        }
    }

    @Test
    @DisplayName("EX-01 A question keeps its explanation, without spaces at the ends")
    void aQuestionKeepsItsExplanation() {
        Question q = question("Which part keeps the data?", "  The Model holds the data.  ");

        assertEquals("The Model holds the data.", q.getExplanation());
        assertTrue(q.hasExplanation());
    }

    @Test
    @DisplayName("EX-02 A question without an explanation has an empty one, never null")
    void aQuestionWithoutAnExplanationHasAnEmptyOne() {
        assertEquals("", new Question("Q?", ANSWERS, 0, QuestionLevel.EASY).getExplanation());
        assertEquals("", question("Q?", null).getExplanation());
        assertFalse(question("Q?", "   ").hasExplanation());
    }

    @Test
    @DisplayName("EX-03 The explanation does not make two questions different")
    void theExplanationIsNotPartOfEquality() {
        assertEquals(question("Q?", "one reason"), question("Q?", "another reason"));
    }

    @Test
    @DisplayName("EX-04 Every question of the bundled file has an explanation")
    void everyBundledQuestionHasAnExplanation() throws Exception {
        List<Question> questions = bundled();

        assertEquals(40, questions.size(), "the game has 40 questions");
        for (Question q : questions) {
            assertTrue(q.hasExplanation(), "no explanation for: " + q.getText());
            assertFalse(q.getExplanation().contains("â€"), "broken characters in: " + q.getText());
        }
    }

    @Test
    @DisplayName("EX-05 The explanation is saved, read back and changed in the database")
    void theExplanationIsSavedAndChanged() throws Exception {
        QuestionRepository repository = new QuestionRepository(folder.resolve("q.db"));
        repository.createIfMissing();

        StoredQuestion saved = repository.add(question("A new question?", "Because of the rules."));
        assertEquals("Because of the rules.", findText(repository, saved.id()).getExplanation());

        repository.update(saved.id(), question("A new question?", "A better reason."));
        assertEquals("A better reason.", findText(repository, saved.id()).getExplanation());

        repository.update(saved.id(), question("A new question?", ""));
        assertFalse(findText(repository, saved.id()).hasExplanation(), "the explanation can be removed");
    }

    @Test
    @DisplayName("EX-06 A database of the older version gets the column and the explanations")
    void anOlderDatabaseIsUpgraded() throws Exception {
        Path file = folder.resolve("old.db");
        String firstText = bundled().get(0).getText();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement sql = connection.createStatement()) {
            // the table as Iteration 3 made it: no explanation column
            sql.execute("CREATE TABLE questions (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "text TEXT NOT NULL UNIQUE COLLATE NOCASE, answer1 TEXT NOT NULL, "
                    + "answer2 TEXT NOT NULL, answer3 TEXT NOT NULL, answer4 TEXT NOT NULL, "
                    + "correct INTEGER NOT NULL, level TEXT NOT NULL, topic TEXT, source TEXT)");
            sql.execute("INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                    + "VALUES ('" + firstText.toUpperCase().replace("'", "''") + "', 'a', 'b', 'c', 'd', 1, 'EASY')");
            sql.execute("INSERT INTO questions (text, answer1, answer2, answer3, answer4, correct, level) "
                    + "VALUES ('A question the administrator added', 'a', 'b', 'c', 'd', 2, 'HARD')");
        }

        QuestionRepository repository = new QuestionRepository(file);
        assertEquals(0, repository.createIfMissing(), "nothing is imported into a table with questions");

        assertTrue(hasColumn(file, "explanation"));
        List<StoredQuestion> all = repository.findAll();
        assertEquals(2, all.size(), "no question was added or removed");
        assertEquals(bundled().get(0).getExplanation(), all.get(0).question().getExplanation(),
                "the bundled question got its explanation (the text matches in any letter case)");
        assertFalse(all.get(1).question().hasExplanation(), "a question of the administrator stays as it was");
        assertEquals("a", all.get(0).question().getOptions().get(0), "the answers were not changed");
    }

    @Test
    @DisplayName("EX-07 An explanation that was written already is never replaced")
    void anExistingExplanationIsKept() throws Exception {
        QuestionRepository repository = new QuestionRepository(folder.resolve("q.db"));
        repository.createIfMissing();
        StoredQuestion first = repository.findAll().get(0);
        repository.update(first.id(), new Question(first.question().getText(), first.question().getOptions(),
                first.question().getCorrectIndex(), first.question().getLevel(), "Our own reason."));

        assertEquals(0, repository.addMissingExplanations(bundled()));
        assertEquals("Our own reason.", findText(repository, first.id()).getExplanation());
    }

    private static Question findText(QuestionRepository repository, int id) throws QuestionStorageException {
        for (StoredQuestion stored : repository.findAll()) {
            if (stored.id() == id) {
                return stored.question();
            }
        }
        throw new AssertionError("no question " + id);
    }

    private static boolean hasColumn(Path file, String column) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement sql = connection.createStatement();
             ResultSet columns = sql.executeQuery("PRAGMA table_info(questions)")) {
            while (columns.next()) {
                if (column.equals(columns.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }
}
