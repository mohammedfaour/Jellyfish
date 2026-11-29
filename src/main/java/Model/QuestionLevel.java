package Model;

/**
 * Difficulty of a question, and of the Question square that asks it (SRS FR-B-07, FR-B-09).
 * Each level has its own square colour on the board.
 */
public enum QuestionLevel {
    EASY("Easy", "green"),
    MEDIUM("Medium", "yellow"),
    HARD("Hard", "red");

    private final String displayName;
    private final String colorName;

    QuestionLevel(String displayName, String colorName) {
        this.displayName = displayName;
        this.colorName = colorName;
    }

    /** @return the name shown to players, e.g. "Easy" */
    public String getDisplayName() {
        return displayName;
    }

    /** @return the colour of this level's Question squares: green, yellow or red */
    public String getColorName() {
        return colorName;
    }
}
