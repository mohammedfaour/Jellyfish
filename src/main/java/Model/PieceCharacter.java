package Model;

import java.util.Locale;

/**
 * What a player's four pieces look like (bonus, FR-T-03 proposed). The plain pawn is free;
 * the others are bought with tokens in the {@link TokenShop}. A character changes only the
 * picture: the pieces keep the player's colour (FR-UI-07) and the rules stay the same.
 */
public enum PieceCharacter {

    PAWN("Pawn", 0),
    CAT("Cat", 60),
    NINJA("Ninja", 100),
    PIRATE("Pirate", 150),
    ROBOT("Robot", 200),
    KNIGHT("Knight", 250),
    WIZARD("Wizard", 300),
    KING("King", 500);

    private final String displayName;
    private final int price;

    PieceCharacter(String displayName, int price) {
        this.displayName = displayName;
        this.price = price;
    }

    /** @return the name shown in the shop, for example "Cat" */
    public String getDisplayName() {
        return displayName;
    }

    /** @return the price in tokens; 0 for the pawn, which every player has */
    public int getPrice() {
        return price;
    }

    /** @return the name in the file, for example "cat" */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @throws IllegalArgumentException if no character has this name */
    static PieceCharacter fromId(String id) {
        return valueOf(id.trim().toUpperCase(Locale.ROOT));
    }
}
