package Model;

/**
 * Who plays for a player (bonus): a person, or the computer at one of two levels.
 * The computer's choices are made by a {@link ComputerStrategy}.
 */
public enum PlayerType {
    /** A person clicks Roll Dice, chooses the pieces and answers the questions. */
    HUMAN("Human"),
    /** The computer chooses at random among the legal moves; it answers half the questions right. */
    COMPUTER_EASY("Computer (easy)"),
    /** The computer chooses the best move by simple rules; it answers most questions right. */
    COMPUTER_SMART("Computer (smart)");

    private final String displayName;

    PlayerType(String displayName) {
        this.displayName = displayName;
    }

    /** @return the name shown on the setup screen, for example "Computer (smart)" */
    public String getDisplayName() {
        return displayName;
    }

    /** @return true for both computer levels */
    public boolean isComputer() {
        return this != HUMAN;
    }
}
