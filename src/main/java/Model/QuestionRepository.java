package Model;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The questions of the game, saved in a local SQLite database file (FR-Q-01, Iteration 3).
 * <p>
 * The file is {@value #FILE_NAME}, next to the runnable JAR (like the game history). No
 * database server is needed: the SQLite engine is a library inside the JAR. The table is
 * described in {@code src/main/resources/db/schema.sql}.
 * <p>
 * {@link #createIfMissing()} creates the table the first time and fills it with the
 * questions of the bundled file {@code questions_Jellyfish.xlsx}. After that, the game reads
 * its questions from the database ({@link #loadBank(Random)}), and the Question Manager adds,
 * edits and deletes them (FR-A-06..11).
 * <p>
 * Every statement uses {@link PreparedStatement} parameters, never text glued into the SQL,
 * so a question that contains quotes is saved as it is and cannot change the SQL.
 * A connection is opened for each call and closed at its end, so the file is never left open.
 */
public final class QuestionRepository {

    /** The database file of the running program. */
    public static final String FILE_NAME = "questions.db";

    /** The table definition, inside the JAR. */
    static final String SCHEMA_RESOURCE = "/db/schema.sql";

    private static final String COLUMNS =
            "id, text, answer1, answer2, answer3, answer4, correct, level, explanation";

    private final Path file;

    /**
     * @param file the SQLite database file; it is created by {@link #createIfMissing()}
     * @throws IllegalArgumentException if file is null
     */
    public QuestionRepository(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        this.file = file;
    }

    /**
     * The database file of the running program: next to the runnable JAR, so the questions
     * stay with the game whatever folder it was started from. When the program does not run
     * from a JAR (in the IDE), the working folder is used. Same rule as
     * {@link GameHistory#defaultFile()}.
     *
     * @return where the questions are kept
     */
    public static Path defaultFile() {
        CodeSource source = QuestionRepository.class.getProtectionDomain().getCodeSource();
        URL location = source == null ? null : source.getLocation();
        if (location != null) {
            try {
                Path jar = Path.of(location.toURI());
                if (Files.isRegularFile(jar)) {
                    return jar.resolveSibling(FILE_NAME);
                }
            } catch (URISyntaxException | IllegalArgumentException e) {
                // not a plain file location: fall back to the working folder
            }
        }
        return Path.of(System.getProperty("user.dir"), FILE_NAME);
    }

    /** @return the database file of this repository */
    public Path getFile() {
        return file;
    }

    // ------------------------------------------------------------------ setting up

    /**
     * Creates the table if it does not exist yet. If the table is empty, it is filled with
     * the questions of the bundled questions file, so the first run of the game already has
     * all the questions. The questions of a table that already has questions are never
     * changed (DATA-06).
     * <p>
     * A database made by an older version of the game has no explanation column: the column
     * is added, and a question that has no explanation yet gets the explanation of the
     * bundled question with the same text, if there is one. Nothing else changes.
     *
     * @return how many questions were imported (0 if the table already had questions)
     * @throws QuestionStorageException if the file cannot be created or read
     */
    public int createIfMissing() throws QuestionStorageException {
        try (Connection connection = open()) {
            for (String statement : readSchema()) {
                try (Statement sql = connection.createStatement()) {
                    sql.execute(statement);
                }
            }
            addExplanationColumnIfMissing(connection);
        } catch (SQLException e) {
            throw new QuestionStorageException("Cannot create the questions database "
                    + file + ": " + e.getMessage(), e);
        }
        if (count() > 0) {
            addMissingExplanations(bundledQuestions());
            return 0;
        }
        return importAll(bundledQuestions());
    }

    /** Adds the explanation column to a table made before explanations existed. */
    private static void addExplanationColumnIfMissing(Connection connection) throws SQLException {
        try (Statement sql = connection.createStatement();
             ResultSet columns = sql.executeQuery("PRAGMA table_info(questions)")) {
            while (columns.next()) {
                if ("explanation".equalsIgnoreCase(columns.getString("name"))) {
                    return;
                }
            }
        }
        try (Statement sql = connection.createStatement()) {
            sql.execute("ALTER TABLE questions ADD COLUMN explanation TEXT");
        }
    }

    /**
     * Gives every saved question that has no explanation the explanation of the question
     * with the same text (in any letter case) in the given list. Questions that already
     * have an explanation, and questions added by the administrator, are not changed.
     *
     * @param source the questions to take the explanations from
     * @return how many questions got an explanation
     * @throws QuestionStorageException if the database cannot be changed
     */
    public int addMissingExplanations(List<Question> source) throws QuestionStorageException {
        if (source == null) {
            throw new IllegalArgumentException("source must not be null");
        }
        String sql = "UPDATE questions SET explanation = ? WHERE text = ? "
                + "AND (explanation IS NULL OR trim(explanation) = '')";
        int changed = 0;
        try (Connection connection = open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            for (Question question : source) {
                if (question.hasExplanation()) {
                    update.setString(1, question.getExplanation());
                    update.setString(2, question.getText()); // the column compares without case
                    changed += update.executeUpdate();
                }
            }
            return changed;
        } catch (SQLException e) {
            throw storageError("Cannot add the explanations", e);
        }
    }

    /**
     * Adds every question in one transaction: either all of them are saved, or none
     * (for example when two of them have the same text).
     *
     * @param questions the questions to add
     * @return how many were added
     * @throws QuestionStorageException if one of them cannot be saved; nothing is saved then
     */
    public int importAll(List<Question> questions) throws QuestionStorageException {
        if (questions == null) {
            throw new IllegalArgumentException("questions must not be null");
        }
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
                for (Question question : questions) {
                    bind(insert, question);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
            return questions.size();
        } catch (SQLException e) {
            throw storageError("Cannot import the questions", e);
        }
    }

    // ------------------------------------------------------------------ reading

    /**
     * @return every saved question, by id
     * @throws QuestionStorageException if the database cannot be read, or a saved row is
     *                                  not a valid question
     */
    public List<StoredQuestion> findAll() throws QuestionStorageException {
        return query("SELECT " + COLUMNS + " FROM questions ORDER BY id", null);
    }

    /**
     * @param level the level asked for
     * @return the saved questions of this level, by id
     * @throws QuestionStorageException if the database cannot be read, or a saved row is
     *                                  not a valid question
     */
    public List<StoredQuestion> findByLevel(QuestionLevel level) throws QuestionStorageException {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
        return query("SELECT " + COLUMNS + " FROM questions WHERE level = ? ORDER BY id",
                level.name());
    }

    /**
     * @return how many questions are saved
     * @throws QuestionStorageException if the database cannot be read
     */
    public int count() throws QuestionStorageException {
        try (Connection connection = open();
             Statement sql = connection.createStatement();
             ResultSet rows = sql.executeQuery("SELECT COUNT(*) FROM questions")) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException e) {
            throw storageError("Cannot count the questions", e);
        }
    }

    /**
     * The questions of a new game (FR-Q-01). The game picks a random question of a
     * square's level from this bank (FR-Q-03).
     *
     * @param random random source for choosing questions
     * @return all saved questions
     * @throws QuestionStorageException if the database cannot be read
     */
    public QuestionBank loadBank(Random random) throws QuestionStorageException {
        List<Question> questions = new ArrayList<>();
        for (StoredQuestion stored : findAll()) {
            questions.add(stored.question());
        }
        return new QuestionBank(questions, random);
    }

    // ------------------------------------------------------------------ changing

    private static final String INSERT = "INSERT INTO questions "
            + "(text, answer1, answer2, answer3, answer4, correct, level, explanation) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    /**
     * Saves a new question (FR-A-07).
     *
     * @param question the question to add
     * @return the saved question with the id the database gave it
     * @throws QuestionStorageException if it cannot be saved, for example because a question
     *                                  with the same text already exists
     */
    public StoredQuestion add(Question question) throws QuestionStorageException {
        if (question == null) {
            throw new IllegalArgumentException("question must not be null");
        }
        try (Connection connection = open()) {
            try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
                bind(insert, question);
                insert.executeUpdate();
            }
            try (Statement sql = connection.createStatement();
                 ResultSet key = sql.executeQuery("SELECT last_insert_rowid()")) {
                key.next();
                return new StoredQuestion(key.getInt(1), question);
            }
        } catch (SQLException e) {
            throw storageError("Cannot add the question", e);
        }
    }

    /**
     * Replaces a saved question (FR-A-08).
     *
     * @param id       the id of the question to change
     * @param question its new content
     * @throws QuestionStorageException if there is no question with this id, or the new
     *                                  content cannot be saved (for example the same text
     *                                  as another question)
     */
    public void update(int id, Question question) throws QuestionStorageException {
        if (question == null) {
            throw new IllegalArgumentException("question must not be null");
        }
        String sql = "UPDATE questions SET text = ?, answer1 = ?, answer2 = ?, answer3 = ?, "
                + "answer4 = ?, correct = ?, level = ?, explanation = ? WHERE id = ?";
        try (Connection connection = open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            bind(update, question);
            update.setInt(9, id);
            if (update.executeUpdate() == 0) {
                throw new QuestionStorageException("There is no question number " + id);
            }
        } catch (SQLException e) {
            throw storageError("Cannot change question number " + id, e);
        }
    }

    /**
     * Deletes a saved question (FR-A-09).
     *
     * @param id the id of the question to delete
     * @return true if it was deleted, false if there was no question with this id
     * @throws QuestionStorageException if the database cannot be changed
     */
    public boolean delete(int id) throws QuestionStorageException {
        try (Connection connection = open();
             PreparedStatement delete = connection.prepareStatement(
                     "DELETE FROM questions WHERE id = ?")) {
            delete.setInt(1, id);
            return delete.executeUpdate() > 0;
        } catch (SQLException e) {
            throw storageError("Cannot delete question number " + id, e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private Connection open() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
    }

    /** Fills the 8 parameters of an INSERT or UPDATE, in the order of {@link #INSERT}. */
    private static void bind(PreparedStatement statement, Question question) throws SQLException {
        statement.setString(1, question.getText());
        List<String> options = question.getOptions();
        for (int i = 0; i < Question.OPTION_COUNT; i++) {
            statement.setString(2 + i, options.get(i));
        }
        statement.setInt(6, question.getCorrectIndex() + 1); // the table counts answers 1-4
        statement.setString(7, question.getLevel().name());
        statement.setString(8, question.hasExplanation() ? question.getExplanation() : null);
    }

    private List<StoredQuestion> query(String sql, String parameter) throws QuestionStorageException {
        try (Connection connection = open();
             PreparedStatement select = connection.prepareStatement(sql)) {
            if (parameter != null) {
                select.setString(1, parameter);
            }
            try (ResultSet rows = select.executeQuery()) {
                List<StoredQuestion> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(toStoredQuestion(rows));
                }
                return result;
            }
        } catch (SQLException e) {
            throw storageError("Cannot read the questions", e);
        }
    }

    /** One row of the table as a question; a row that breaks the rules is reported, not skipped. */
    private static StoredQuestion toStoredQuestion(ResultSet row)
            throws SQLException, QuestionStorageException {
        int id = row.getInt("id");
        try {
            List<String> options = List.of(row.getString("answer1"), row.getString("answer2"),
                    row.getString("answer3"), row.getString("answer4"));
            Question question = new Question(row.getString("text"), options,
                    row.getInt("correct") - 1, QuestionLevel.valueOf(row.getString("level")),
                    row.getString("explanation"));
            return new StoredQuestion(id, question);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new QuestionStorageException("Question number " + id
                    + " in the database is not valid: " + e.getMessage(), e);
        }
    }

    private QuestionStorageException storageError(String what, SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        if (message.contains("UNIQUE constraint failed: questions.text")) {
            return new QuestionStorageException(
                    "A question with the same text already exists", e);
        }
        return new QuestionStorageException(what + ": " + message, e);
    }

    private static List<String> readSchema() throws QuestionStorageException {
        try (InputStream in = QuestionRepository.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new QuestionStorageException("Table definition not found: " + SCHEMA_RESOURCE);
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            List<String> statements = new ArrayList<>();
            for (String part : text.split(";")) {
                if (!part.isBlank()) {
                    statements.add(part.trim());
                }
            }
            return statements;
        } catch (IOException e) {
            if (e instanceof QuestionStorageException storage) {
                throw storage;
            }
            throw new QuestionStorageException("Cannot read the table definition", e);
        }
    }

    private static List<Question> bundledQuestions() throws QuestionStorageException {
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            if (in == null) {
                throw new QuestionStorageException("Questions file not found: "
                        + QuestionLoader.RESOURCE);
            }
            return QuestionLoader.read(in);
        } catch (IllegalArgumentException e) {
            throw new QuestionStorageException("Bad questions file: " + e.getMessage(), e);
        } catch (IOException e) {
            if (e instanceof QuestionStorageException storage) {
                throw storage;
            }
            throw new QuestionStorageException("Cannot read the questions file", e);
        }
    }
}
