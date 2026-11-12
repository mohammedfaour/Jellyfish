package Model;

/**
 * The four player colours. The order is the clockwise order of the castles on the
 * board (Red bottom-left, Green top-left, Yellow top-right, Blue bottom-right),
 * which is also the order in which their Start squares appear on the shared route.
 */
public enum PlayerColor {
    RED("Red"),
    GREEN("Green"),
    YELLOW("Yellow"),
    BLUE("Blue");

    private final String displayName;

    PlayerColor(String displayName) {
        this.displayName = displayName;
    }

    /** @return the name shown to players, e.g. "Red". */
    public String getDisplayName() {
        return displayName;
    }
}
