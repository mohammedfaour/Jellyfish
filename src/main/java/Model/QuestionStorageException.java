package Model;

import java.io.IOException;

/**
 * The questions database could not be read or changed: the file cannot be opened, a
 * saved row is not a valid question, or a change breaks a rule of the table (for example
 * the same question text twice). The data is never overwritten silently (DATA-06); the
 * message says what went wrong, so a screen can show it to the player.
 */
public class QuestionStorageException extends IOException {

    private static final long serialVersionUID = 1L;

    /** @param message what went wrong, in words a player understands */
    public QuestionStorageException(String message) {
        super(message);
    }

    /**
     * @param message what went wrong, in words a player understands
     * @param cause   the database error behind it
     */
    public QuestionStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
