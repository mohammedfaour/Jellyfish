package Model;

import java.util.Random;

/**
 * Where a new game gets its questions (FR-Q-01, Iteration 3): from the questions database.
 * <p>
 * The first time, the database is created and filled with the bundled questions file
 * ({@link QuestionRepository#createIfMissing()}). After that, every new game reads the
 * questions that are saved in the database, so a question the administrator adds, edits or
 * deletes in the Question Manager (FR-A-07..09) is used from the next game on.
 * <p>
 * If the database cannot be read, or it has no questions of a level, the game is not stopped:
 * it uses the questions packaged in the JAR, the database file is left as it is for recovery,
 * and the problem is reported (DATA-06).
 */
public final class QuestionSource {

    /**
     * The questions of a new game.
     *
     * @param bank         the questions to ask
     * @param fromDatabase true if they come from the database; false if the packaged
     *                     questions are used because the database could not be read
     * @param problem      why the database could not be used, or {@code null} if it was used
     */
    public record Loaded(QuestionBank bank, boolean fromDatabase, String problem) {

        public Loaded {
            if (bank == null) {
                throw new IllegalArgumentException("bank must not be null");
            }
            if (fromDatabase != (problem == null)) {
                throw new IllegalArgumentException("a problem is given only when the database "
                        + "was not used");
            }
        }
    }

    private final QuestionRepository repository;

    /** @param repository the questions database of the game */
    public QuestionSource(QuestionRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("repository must not be null");
        }
        this.repository = repository;
    }

    /**
     * Loads the questions of a new game from the database, creating it the first time.
     *
     * @param random random source for choosing questions during the game
     * @return the questions, and whether they come from the database
     * @throws IllegalStateException if the database cannot be used and the packaged questions
     *                               file is missing or broken too
     */
    public Loaded load(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        try {
            repository.createIfMissing();
            return new Loaded(repository.loadBank(random), true, null);
        } catch (QuestionStorageException | IllegalArgumentException e) {
            // IllegalArgumentException: the saved questions do not make a valid bank, for
            // example a level has no questions left. DATA-06: use the packaged questions.
            return new Loaded(QuestionLoader.loadDefault(random), false, e.getMessage());
        }
    }
}
