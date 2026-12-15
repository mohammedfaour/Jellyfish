package View;

/**
 * The short sounds of the game (FR-UI-11, proposed). The files are inside the JAR
 * ({@code /sounds/...}); they were made for this game, so there is no copyright problem.
 */
public enum Sound {
    /** The dice are rolled. */
    DICE("dice.wav"),
    /** A piece moves. */
    MOVE("move.wav"),
    /** A piece captures an opponent's piece, which goes back to its castle. */
    CAPTURE("capture.wav"),
    /** A question was answered correctly. */
    CORRECT("correct.wav"),
    /** A question was answered wrongly: an "oops" sound. */
    WRONG("wrong.wav"),
    /** A Surprise square was reached. */
    SURPRISE("surprise.wav"),
    /** The game is over. */
    WIN("win.wav");

    private final String file;

    Sound(String file) {
        this.file = file;
    }

    /** @return the file name inside {@code /sounds/} */
    public String getFile() {
        return file;
    }
}
