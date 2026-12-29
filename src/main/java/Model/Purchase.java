package Model;

/**
 * A character that a player bought in the {@link TokenShop} (bonus, FR-T-02 proposed).
 *
 * @param playerName who bought it
 * @param character  what was bought; never the pawn, which is free
 * @param price      the tokens that were paid; it stays the same if the price changes later
 * @param inUse      true if the player's pieces look like this now
 */
public record Purchase(String playerName, PieceCharacter character, int price, boolean inUse) {

    public Purchase {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("a purchase needs a player");
        }
        if (character == null || character == PieceCharacter.PAWN) {
            throw new IllegalArgumentException("only a character that costs tokens can be bought");
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must be 0 or more: " + price);
        }
        playerName = playerName.trim();
    }

    /** @return true if this player bought it; capital and small letters are the same */
    public boolean isOf(String name) {
        return name != null && playerName.equalsIgnoreCase(name.trim());
    }

    /** @return the same purchase, in use or not */
    Purchase withInUse(boolean now) {
        return new Purchase(playerName, character, price, now);
    }
}
