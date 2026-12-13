package Model;

/**
 * A Question Manager operation was refused because no administrator is logged in
 * (SRS FR-A-12, QUAL-03). Nothing was read or changed.
 * <p>
 * It is a {@link QuestionStorageException}, so the Question Manager screen shows its
 * message like any other refused change.
 */
public class AdminAccessException extends QuestionStorageException {

    private static final long serialVersionUID = 1L;

    /** The message the screen shows. */
    public static final String MESSAGE =
            "You are not logged in as the administrator. Go back to the menu and log in again";

    public AdminAccessException() {
        super(MESSAGE);
    }
}
