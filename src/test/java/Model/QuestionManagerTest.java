package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link QuestionManager}, the rules of the Question Manager screen
 * (FR-A-06..10). Every test starts from the 30 bundled questions (10 per level) in its own
 * temporary database.
 */
class QuestionManagerTest {

    @TempDir
    Path folder;

    private QuestionRepository repository;

    private QuestionManager managerWithTheBundledQuestions() throws Exception {
        repository = new QuestionRepository(folder.resolve(QuestionRepository.FILE_NAME));
        repository.createIfMissing();
        return new QuestionManager(repository);
    }

    private static Question question(String text, QuestionLevel level) {
        return new Question(text, List.of("One", "Two", "Three", "Four"), 0, level);
    }

    private int firstIdOf(QuestionLevel level) throws Exception {
        return repository.findByLevel(level).get(0).id();
    }

    @Test
    void deleteIsRefusedWhenFewerThanThirtyQuestionsWouldBeLeft() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(firstIdOf(QuestionLevel.EASY)));

        assertEquals("Cannot delete: the game needs at least 30 questions. Add a question first.",
                error.getMessage());
        assertEquals(30, repository.count());
    }

    @Test
    void deleteIsRefusedWhenALevelWouldHaveFewerThanTenQuestions() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();
        manager.add(question("An extra hard question?", QuestionLevel.HARD));   // 31 in total

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(firstIdOf(QuestionLevel.EASY)));

        assertEquals("Cannot delete: the game needs at least 10 Easy questions. "
                + "Add another Easy question first.", error.getMessage());
        assertEquals(31, repository.count());
    }

    @Test
    void deleteWorksWhenTheLevelAndTheTotalStayLargeEnough() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();
        manager.add(question("An extra easy question?", QuestionLevel.EASY));   // 11 easy, 31 in total

        manager.delete(firstIdOf(QuestionLevel.EASY));

        assertEquals(30, repository.count());
        assertEquals(10, (int) manager.countByLevel().get(QuestionLevel.EASY));
    }

    @Test
    void deleteOfAQuestionThatDoesNotExistIsRejected() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();

        QuestionStorageException error = assertThrows(QuestionStorageException.class,
                () -> manager.delete(999));

        assertEquals("There is no question number 999", error.getMessage());
    }

    @Test
    void countByLevelCountsEveryLevel() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();
        manager.add(question("A new medium question?", QuestionLevel.MEDIUM));

        Map<QuestionLevel, Integer> counts = manager.countByLevel();

        assertEquals(10, (int) counts.get(QuestionLevel.EASY));
        assertEquals(11, (int) counts.get(QuestionLevel.MEDIUM));
        assertEquals(10, (int) counts.get(QuestionLevel.HARD));
    }

    @Test
    void editKeepsTheIdOfTheQuestion() throws Exception {
        QuestionManager manager = managerWithTheBundledQuestions();
        int id = firstIdOf(QuestionLevel.HARD);
        Question changed = question("A changed hard question?", QuestionLevel.HARD);

        manager.edit(id, changed);

        StoredQuestion stored = repository.findByLevel(QuestionLevel.HARD).get(0);
        assertEquals(id, stored.id());
        assertEquals(changed, stored.question());
    }
}
