package Model;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The shop where players change tokens for characters (bonus, FR-T-02 proposed).
 * <p>
 * <b>Tokens are counted, not saved.</b> What a player earned comes from the saved games
 * ({@link TokenRules}), and what the player spent comes from the purchases. So the games that
 * were played before there was a shop count too, and the two files can never disagree about
 * the number of tokens.
 * <p>
 * The same name in capital or small letters is one player, as in the {@link Leaderboard}, and
 * the names of computer players are left out in the same way.
 */
public final class TokenShop {

    /** What a player can do with a character now. */
    public enum Offer {
        /** The player's pieces look like this. */
        IN_USE,
        /** The player has it and can use it. */
        OWNED,
        /** The player has enough tokens to buy it. */
        CAN_BUY,
        /** The player needs more tokens. */
        TOO_EXPENSIVE
    }

    private final GameHistory history;
    private final PurchaseFile file;

    /** The players by name in small letters, the last game first; and what each one earned. */
    private final Map<String, String> names = new LinkedHashMap<>();
    private final Map<String, Integer> earned = new LinkedHashMap<>();
    private List<Purchase> purchases = List.of();

    /**
     * @param history the saved games
     * @param file    the purchases
     */
    public TokenShop(GameHistory history, PurchaseFile file) {
        if (history == null || file == null) {
            throw new IllegalArgumentException("history and file must not be null");
        }
        this.history = history;
        this.file = file;
    }

    /**
     * Counts the tokens again: a game may have just been saved.
     *
     * @throws IOException if one of the files cannot be read
     */
    public void open() throws IOException {
        List<GameRecord> games = new ArrayList<>(history.read().records());
        List<Purchase> bought = file.read();
        Collections.reverse(games);
        names.clear();
        earned.clear();
        for (GameRecord game : games) {
            List<String> inThisGame = new ArrayList<>();
            for (int i = 0; i < game.placeNames().size(); i++) {
                String name = game.placeNames().get(i).trim();
                // a row written by hand may name a player twice: only the better place counts
                if (!Leaderboard.isComputerName(name) && !inThisGame.contains(key(name))) {
                    inThisGame.add(key(name));
                    names.putIfAbsent(key(name), name);
                    earned.merge(key(name),
                            TokenRules.earned(game.difficulty(), i + 1, game.placeNames().size()), Integer::sum);
                }
            }
        }
        for (Purchase purchase : bought) {
            names.putIfAbsent(key(purchase.playerName()), purchase.playerName());
        }
        purchases = bought;
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** @return every player with tokens or characters, the players of the last game first */
    public List<String> getPlayers() {
        return List.copyOf(names.values());
    }

    /** @return the tokens the player can spend; 0 if saved games were deleted after a purchase */
    public int balance(String player) {
        int spent = purchases.stream().filter(p -> p.isOf(player)).mapToInt(Purchase::price).sum();
        return Math.max(0, earned.getOrDefault(key(player), 0) - spent);
    }

    /** @return what the player's pieces look like; the pawn if nothing else is in use */
    public PieceCharacter inUse(String player) {
        return purchases.stream().filter(p -> p.isOf(player) && p.inUse()).map(Purchase::character)
                .findFirst().orElse(PieceCharacter.PAWN);
    }

    private boolean owns(String player, PieceCharacter character) {
        return character == PieceCharacter.PAWN
                || purchases.stream().anyMatch(p -> p.isOf(player) && p.character() == character);
    }

    /** @return what the player can do with the character now */
    public Offer offer(String player, PieceCharacter character) {
        if (inUse(player) == character) {
            return Offer.IN_USE;
        }
        if (owns(player, character)) {
            return Offer.OWNED;
        }
        return missing(player, character) == 0 ? Offer.CAN_BUY : Offer.TOO_EXPENSIVE;
    }

    /** @return how many more tokens the player needs to buy the character */
    public int missing(String player, PieceCharacter character) {
        return Math.max(0, character.getPrice() - balance(player));
    }

    /**
     * Buys a character and puts it on the player's pieces.
     *
     * @throws IllegalStateException if the player has it already or has too few tokens
     * @throws IOException           if the purchase cannot be saved; then nothing was bought
     */
    public void buy(String player, PieceCharacter character) throws IOException {
        if (offer(player, character) != Offer.CAN_BUY) {
            throw new IllegalStateException(player + " cannot buy " + character);
        }
        List<Purchase> after = new ArrayList<>(purchases);
        after.add(new Purchase(player, character, character.getPrice(), false));
        save(putOn(after, player, character));
    }

    /**
     * Puts a character that the player has on the player's pieces.
     *
     * @throws IllegalStateException if the player does not have it
     * @throws IOException           if the choice cannot be saved; then nothing was changed
     */
    public void use(String player, PieceCharacter character) throws IOException {
        if (!owns(player, character)) {
            throw new IllegalStateException(player + " does not have " + character);
        }
        save(putOn(purchases, player, character));
    }

    private static List<Purchase> putOn(List<Purchase> all, String player, PieceCharacter character) {
        return all.stream().map(p -> p.isOf(player) ? p.withInUse(p.character() == character) : p).toList();
    }

    private void save(List<Purchase> after) throws IOException {
        file.write(after);
        purchases = after; // only once it is in the file
    }

    /**
     * @param config a game that is about to start
     * @return the character of each colour that a person plays; the computer plays with pawns
     */
    public Map<PlayerColor, PieceCharacter> charactersFor(GameConfig config) {
        Map<PlayerColor, PieceCharacter> characters = new EnumMap<>(PlayerColor.class);
        for (int i = 0; i < config.getPlayerCount(); i++) {
            if (!config.getPlayerTypes().get(i).isComputer()) {
                characters.put(config.getPlayerColors().get(i), inUse(config.getPlayerNames().get(i)));
            }
        }
        return characters;
    }
}
