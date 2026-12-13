package Model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The rules of the Question Manager screen (FR-A-06..11). The screen asks this class to
 * show, add, edit and delete questions; this class checks the rules and uses
 * {@link QuestionRepository} to change the database.
 * <p>
 * The content of a question (not blank, four different answers, one correct answer, a
 * level) is checked by {@link Question} before it reaches this class; a duplicate text is
 * rejected by the database (FR-A-10). This class adds the rule that the game must always
 * keep enough questions (FR-A-09): at least {@value QuestionBank#MIN_TOTAL} in total and
 * {@value QuestionBank#MIN_PER_LEVEL} of every level.
 * <p>
 * Every method first asks the {@link AdminCheck} whether the administrator is logged in,
 * so a question can be viewed or changed only during an administrator session, checked on
 * each operation and not only when the screen opens (FR-A-01, FR-A-12, QUAL-03). A refused
 * operation throws {@link AdminAccessException} and reads or changes nothing.
 */
public final class QuestionManager {

    private final QuestionRepository repository;
    private final AdminCheck adminCheck;

    /**
     * @param repository the questions database
     * @param adminCheck asked before every operation; the real program passes its
     *                   {@link AdminAuth}
     * @throws IllegalArgumentException if an argument is null
     */
    public QuestionManager(QuestionRepository repository, AdminCheck adminCheck) {
        if (repository == null || adminCheck == null) {
            throw new IllegalArgumentException("repository and adminCheck must not be null");
        }
        this.repository = repository;
        this.adminCheck = adminCheck;
    }

    /**
     * FR-A-06: every question with its id, text, answers, correct answer and level.
     *
     * @return all saved questions, by id
     * @throws QuestionStorageException if the database cannot be read
     */
    public List<StoredQuestion> allQuestions() throws QuestionStorageException {
        adminCheck.requireAdmin();
        return repository.findAll();
    }

    /**
     * @return how many questions every level has, for the screen's summary line
     * @throws QuestionStorageException if the database cannot be read
     */
    public Map<QuestionLevel, Integer> countByLevel() throws QuestionStorageException {
        adminCheck.requireAdmin();
        Map<QuestionLevel, Integer> counts = new EnumMap<>(QuestionLevel.class);
        for (QuestionLevel level : QuestionLevel.values()) {
            counts.put(level, 0);
        }
        for (StoredQuestion stored : repository.findAll()) {
            counts.merge(stored.question().getLevel(), 1, Integer::sum);
        }
        return counts;
    }

    /**
     * FR-A-07: saves a new question.
     *
     * @param question the new question (already checked by {@link Question})
     * @return the saved question with its new id
     * @throws QuestionStorageException if it cannot be saved, for example the same text
     *                                  as another question (FR-A-10)
     */
    public StoredQuestion add(Question question) throws QuestionStorageException {
        adminCheck.requireAdmin();
        return repository.add(question);
    }

    /**
     * FR-A-08: changes a question; its id stays the same. A rejected change leaves the
     * saved question as it was (FR-A-10).
     *
     * @param id       the id of the question
     * @param question its new content (already checked by {@link Question})
     * @throws QuestionStorageException if there is no such question or the change is rejected
     */
    public void edit(int id, Question question) throws QuestionStorageException {
        adminCheck.requireAdmin();
        repository.update(id, question);
    }

    /**
     * FR-A-09: deletes a question, only if the game still has enough questions afterwards.
     * The screen asks the administrator to confirm before calling this method.
     *
     * @param id the id of the question to delete
     * @throws QuestionStorageException if there is no such question, or deleting it would
     *                                  leave too few questions; nothing is deleted then
     */
    public void delete(int id) throws QuestionStorageException {
        adminCheck.requireAdmin();
        List<StoredQuestion> all = repository.findAll();
        QuestionLevel level = null;
        int sameLevel = 0;
        for (StoredQuestion stored : all) {
            if (stored.id() == id) {
                level = stored.question().getLevel();
            }
        }
        if (level == null) {
            throw new QuestionStorageException("There is no question number " + id);
        }
        for (StoredQuestion stored : all) {
            if (stored.question().getLevel() == level) {
                sameLevel++;
            }
        }
        if (all.size() - 1 < QuestionBank.MIN_TOTAL) {
            throw new QuestionStorageException("Cannot delete: the game needs at least "
                    + QuestionBank.MIN_TOTAL + " questions. Add a question first.");
        }
        if (sameLevel - 1 < QuestionBank.MIN_PER_LEVEL) {
            throw new QuestionStorageException("Cannot delete: the game needs at least "
                    + QuestionBank.MIN_PER_LEVEL + " " + level.getDisplayName()
                    + " questions. Add another " + level.getDisplayName() + " question first.");
        }
        repository.delete(id);
    }
}
