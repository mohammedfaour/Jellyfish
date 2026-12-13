package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * A new game reads its questions from the questions database (FR-Q-01, FR-A-07..09), and
 * falls back to the packaged questions if the database cannot be used (DATA-06).
 * Developer: Muhammad Daher.
 */
class QuestionSourceTest {

    @TempDir
    Path folder;

    private QuestionRepository repository() {
        return new QuestionRepository(folder.resolve("questions.db"));
    }

    private static Question question(String text, QuestionLevel level) {
        return new Question(text, List.of("first", "second", "third", "fourth"), 0, level);
    }

    @Test
    void theFirstGameCreatesTheDatabaseAndUsesItsQuestions() throws QuestionStorageException {
        QuestionRepository repository = repository();
        assertFalse(Files.exists(repository.getFile()));

        QuestionSource.Loaded loaded = new QuestionSource(repository).load(new Random(1));

        assertTrue(loaded.fromDatabase());
        assertNull(loaded.problem());
        assertTrue(Files.exists(repository.getFile()));
        assertTrue(repository.count() > 0);
        assertEquals(repository.count(), loaded.bank().size());
        assertTrue(loaded.bank().meetsMinimum());
    }

    @Test
    void aQuestionAddedInTheQuestionManagerIsInTheNextGame() throws QuestionStorageException {
        QuestionRepository repository = repository();
        repository.createIfMissing();
        Question added = question("Which test looks at the code's control flow graph?",
                QuestionLevel.MEDIUM);
        repository.add(added);

        QuestionSource.Loaded loaded = new QuestionSource(repository).load(new Random(1));

        assertTrue(loaded.bank().getQuestions(QuestionLevel.MEDIUM).contains(added));
    }

    @Test
    void aDeletedQuestionIsNotInTheNextGame() throws QuestionStorageException {
        QuestionRepository repository = repository();
        repository.createIfMissing();
        StoredQuestion deleted = repository.findAll().get(0);
        repository.delete(deleted.id());

        QuestionSource.Loaded loaded = new QuestionSource(repository).load(new Random(1));

        assertFalse(loaded.bank().getQuestions(deleted.question().getLevel())
                .contains(deleted.question()));
        assertEquals(repository.count(), loaded.bank().size());
    }

    @Test
    void anEditedQuestionIsAskedWithItsNewText() throws QuestionStorageException {
        QuestionRepository repository = repository();
        repository.createIfMissing();
        StoredQuestion old = repository.findAll().get(0);
        Question edited = question("An edited question about maintenance?", old.question().getLevel());
        repository.update(old.id(), edited);

        List<Question> level = new QuestionSource(repository).load(new Random(1)).bank()
                .getQuestions(old.question().getLevel());

        assertTrue(level.contains(edited));
        assertFalse(level.contains(old.question()));
    }

    @Test
    void aDatabaseThatHasQuestionsIsNotFilledAgain() throws QuestionStorageException {
        QuestionRepository repository = repository();
        QuestionSource source = new QuestionSource(repository);
        source.load(new Random(1));
        int afterFirstGame = repository.count();

        source.load(new Random(2));

        assertEquals(afterFirstGame, repository.count());
    }

    @Test
    void aGameAsksOnlyTheQuestionsThatAreInTheDatabase() throws QuestionStorageException {
        // Replace every question by one question of our own per level.
        QuestionRepository repository = repository();
        repository.createIfMissing();
        for (StoredQuestion stored : repository.findAll()) {
            repository.delete(stored.id());
        }
        List<Question> own = List.of(question("Own easy question?", QuestionLevel.EASY),
                question("Own medium question?", QuestionLevel.MEDIUM),
                question("Own hard question?", QuestionLevel.HARD));
        for (Question question : own) {
            repository.add(question);
        }
        Random random = new Random(4);
        QuestionSource.Loaded loaded = new QuestionSource(repository).load(random);
        GameConfig config = new GameConfig(Difficulty.MEDIUM, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.GREEN));
        Game game = new Game(config, DiceFactory.forDifficulty(Difficulty.MEDIUM).createDice(random),
                random, loaded.bank());
        Random choices = new Random(9);

        for (int step = 0; step < 100_000 && !game.isOver(); step++) {
            switch (game.getPhase()) {
                case WAITING_FOR_ROLL -> game.roll();
                case WAITING_FOR_MOVE -> {
                    List<Piece> legal = game.getLegalMoves();
                    game.move(legal.get(choices.nextInt(legal.size())));
                }
                case WAITING_FOR_ANSWER -> {
                    assertTrue(own.contains(game.getAskedQuestion().question()),
                            "asked: " + game.getAskedQuestion().question().getText());
                    return; // the question came from the database
                }
                case WAITING_FOR_SURPRISE_TARGET -> {
                    List<Piece> targets = game.getSurpriseTargets();
                    game.chooseSurpriseTarget(targets.get(choices.nextInt(targets.size())));
                }
                default -> fail("unexpected phase " + game.getPhase());
            }
        }
        fail("no question was asked in a whole Medium game");
    }

    @Test
    void aFileThatIsNotADatabaseIsKeptAndThePackagedQuestionsAreUsed() throws IOException {
        Path file = folder.resolve("questions.db");
        String content = "this is not an SQLite database";
        Files.writeString(file, content, StandardCharsets.UTF_8);

        QuestionSource.Loaded loaded = new QuestionSource(new QuestionRepository(file))
                .load(new Random(1));

        assertFalse(loaded.fromDatabase());
        assertFalse(loaded.problem().isBlank());
        assertTrue(loaded.bank().meetsMinimum(), "the packaged questions are used (DATA-06)");
        assertEquals(content, Files.readString(file, StandardCharsets.UTF_8),
                "the damaged file is kept for recovery (DATA-06)");
    }

    @Test
    void aLevelWithoutQuestionsInTheDatabaseFallsBackToThePackagedQuestions()
            throws QuestionStorageException {
        QuestionRepository repository = repository();
        repository.createIfMissing();
        for (StoredQuestion stored : repository.findByLevel(QuestionLevel.HARD)) {
            repository.delete(stored.id());
        }
        int left = repository.count();

        QuestionSource.Loaded loaded = new QuestionSource(repository).load(new Random(1));

        assertFalse(loaded.fromDatabase());
        assertFalse(loaded.bank().getQuestions(QuestionLevel.HARD).isEmpty());
        assertEquals(left, repository.count(), "the database is not changed");
    }

    @Test
    void theDatabaseQuestionsAreTheBundledOnesBeforeAnyChange() throws QuestionStorageException {
        QuestionSource.Loaded loaded = new QuestionSource(repository()).load(new Random(1));
        QuestionBank bundled = QuestionLoader.loadDefault(new Random(1));

        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(Set.copyOf(bundled.getQuestions(level)),
                    Set.copyOf(loaded.bank().getQuestions(level)), level.name());
        }
    }

    @Test
    void missingArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionSource(null));
        assertThrows(IllegalArgumentException.class, () -> new QuestionSource(repository()).load(null));
        QuestionBank bank = QuestionLoader.loadDefault(new Random(1));
        assertThrows(IllegalArgumentException.class, () -> new QuestionSource.Loaded(null, true, null));
        assertThrows(IllegalArgumentException.class, () -> new QuestionSource.Loaded(bank, true, "x"));
        assertThrows(IllegalArgumentException.class, () -> new QuestionSource.Loaded(bank, false, null));
    }
}
