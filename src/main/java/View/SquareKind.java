package View;

/**
 * What kind of square a theme is asked to draw (FR-UI-09). The board view works this out
 * from the Model's square, so a theme never needs to know the Model's square classes.
 */
public enum SquareKind {
    /** An ordinary route square. */
    REGULAR,
    /** A protection square: a piece on it cannot be captured. */
    PROTECTION,
    /** The Start square of a colour. */
    START,
    /** The Arrow square of a colour, where its pieces turn into their home path. */
    ARROW,
    /** A square of a colour's home path. */
    HOME,
    /** A Question square (Easy, Medium or Hard). */
    QUESTION,
    /** A Surprise square. */
    SURPRISE
}
