package Model;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The history file exists but does not start with the course header, so it is not a game
 * history this program may add to (SRS DATA-02, DATA-06). The file is left exactly as it
 * is; the user is told about it instead.
 */
public class InvalidHistoryFileException extends IOException {

    private static final long serialVersionUID = 1L;

    private final transient Path file;

    /**
     * @param file  the history file
     * @param found the first line that was found instead of the header
     */
    public InvalidHistoryFileException(Path file, String found) {
        super("The game history file " + file + " does not start with the course header, "
                + "so it was not changed. First line found: \"" + shorten(found) + "\"");
        this.file = file;
    }

    /** @return the history file that was not changed */
    public Path getFile() {
        return file;
    }

    private static String shorten(String text) {
        return text.length() <= 80 ? text : text.substring(0, 77) + "...";
    }
}
