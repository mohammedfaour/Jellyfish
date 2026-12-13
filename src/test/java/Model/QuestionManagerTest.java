package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link QuestionManager}, the rules of the Question Manager screen
 * (FR-A-06..10). Each test builds its own database with an exact number of questions of
 * every level, so the tests do not depend on how many questions the bundled file has.
 */
class QuestionManagerTest {

    @TempDir
    Path folder;

    private QuestionRepository repository;

    /** A manager whose database has exactly these numbers of questions. */
    private QuestionManager managerWith(int easy, int medium, int hard) throws Exception {
        Path file = folder.resolve(QuestionRepository.FILE_NAME);
        repository = new QuestionRepository(file);
        repository.createIfMissing();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM questions");
        }
        add(QuestionLevel.EASY, easy);
        add(QuestionLevel.MEDIUM, medium);
        add(QuestionLevel.HARD, hard);
        return new QuestionManager(repository, () -> { }); // an administrator is logged in
    }

    private void add(QuestionLevel level, int count) throws Exception {
        for (int i = 1; i <= count; i++) {
            repository.add(question(level.getDisplayName() + " question number " + i + "?", level));
        }
    }

    private static Question question(String text, QuestionLevel level) {
        return new Question(text, List.of("One", "Two", "Three", "Four"), 0, level);
    }

    private int firstIdOf(QuestionLevel level) throws Exception {
        return repository.findByLevel(level).get(0).id();
    }

    @Test
    void deleteIsRefusedWhenFewerThanThirtyQuestionsWouldBeLeft() throws Exception {
        QuestionManager manager = managerWith(10, 10, 10);            // exactly 30

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(firstIdOf(QuestionLevel.EASY)));

        assertEquals("Cannot delete: the game needs at least 30 questions. Add a question first.",
                error.getMessage());
        assertEquals(30, repository.count());
    }

    @Test
    void deleteIsRefusedWhenALevelWouldHaveFewerThanTenQuestions() throws Exception {
        QuestionManager manager = managerWith(10, 10, 11);            // 31, but only 10 easy

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(firstIdOf(QuestionLevel.EASY)));

        assertEquals("Cannot delete: the game needs at least 10 Easy questions. "
                + "Add another Easy question first.", error.getMessage());
        assertEquals(31, repository.count());
    }

    @Test
    void deleteWorksWhenTheLevelAndTheTotalStayLargeEnough() throws Exception {
        QuestionManager manager = managerWith(11, 10, 10);            // 31, and 11 easy

        manager.delete(firstIdOf(QuestionLevel.EASY));

        assertEquals(30, repository.count());
        assertEquals(10, (int) manager.countByLevel().get(QuestionLevel.EASY));
    }

    @Test
    void deleteOfAQuestionThatDoesNotExistIsRejected() throws Exception {
        QuestionManager manager = managerWith(11, 11, 11);

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(999));

        assertEquals("There is no question number 999", error.getMessage());
        assertEquals(33, repository.count());
    }

    @Test
    void countByLevelCountsEveryLevel() throws Exception {
        QuestionManager manager = managerWith(10, 11, 12);

        Map<QuestionLevel, Integer> counts = manager.countByLevel();

        assertEquals(10, (int) counts.get(QuestionLevel.EASY));
        assertEquals(11, (int) counts.get(QuestionLevel.MEDIUM));
        assertEquals(12, (int) counts.get(QuestionLevel.HARD));
    }

    @Test
    void editKeepsTheIdOfTheQuestion() throws Exception {
        QuestionManager manager = managerWith(10, 10, 10);
        int id = firstIdOf(QuestionLevel.HARD);
        Question changed = question("A changed hard question?", QuestionLevel.HARD);

        manager.edit(id, changed);

        StoredQuestion stored = repository.findByLevel(QuestionLevel.HARD).get(0);
        assertEquals(id, stored.id());
        assertEquals(changed, stored.question());
    }

    // ------------------------------------------------- administrator check (FR-A-01, FR-A-12)

    @Test
    void everyOperationIsRefusedWithoutAnAdministratorAndNothingChanges() throws Exception {
        managerWith(10, 10, 11);
        QuestionManager manager = new QuestionManager(repository, () -> {
            throw new AdminAccessException();
        });
        int id = firstIdOf(QuestionLevel.HARD);
        Question changed = question("A changed hard question?", QuestionLevel.HARD);

        assertThrows(AdminAccessException.class, manager::allQuestions);
        assertThrows(AdminAccessException.class, manager::countByLevel);
        assertThrows(AdminAccessException.class,
                () -> manager.add(question("A new easy question?", QuestionLevel.EASY)));
        assertThrows(AdminAccessException.class, () -> manager.edit(id, changed));
        assertThrows(AdminAccessException.class, () -> manager.delete(id));

        assertEquals(31, repository.count(), "no question was added or deleted");
        assertEquals(id, repository.findByLevel(QuestionLevel.HARD).get(0).id());
        assertEquals("Hard question number 1?",
                repository.findByLevel(QuestionLevel.HARD).get(0).question().getText());
    }

    @Test
    void theCheckIsMadeOnEveryChangeNotOnlyOnce() throws Exception {
        managerWith(10, 10, 10);
        boolean[] loggedIn = {true};
        QuestionManager manager = new QuestionManager(repository, () -> {
            if (!loggedIn[0]) {
                throw new AdminAccessException();
            }
        });

        manager.add(question("Added while logged in?", QuestionLevel.EASY));
        loggedIn[0] = false; // the session ended while the screen was still open
        assertThrows(AdminAccessException.class,
                () -> manager.add(question("Added after the session ended?", QuestionLevel.EASY)));

        assertEquals(31, repository.count());
    }

    @Test
    void missingAdminCheckIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new QuestionManager(new QuestionRepository(folder.resolve("x.db")), null));
    }
}
