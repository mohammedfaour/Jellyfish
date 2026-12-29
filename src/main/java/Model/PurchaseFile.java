package Model;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The characters that the players bought (bonus, FR-T-02 proposed), kept in a CSV file next
 * to the {@link GameHistory}. The tokens themselves are not in it: they are counted from the
 * saved games, see {@link TokenShop}.
 */
public final class PurchaseFile {

    /** Name of the file. */
    public static final String FILE_NAME = "player_characters.csv";

    static final String HEADER = "player,character,price,in_use";
    private static final int COLUMNS = 4;

    private final CsvTable table;

    /** @param file the CSV file; the first purchase creates it */
    public PurchaseFile(Path file) {
        table = new CsvTable(file, HEADER);
    }

    /** @return the file of the running game, in the folder of the game history */
    public static Path defaultFile() {
        return GameHistory.defaultFile().resolveSibling(FILE_NAME);
    }

    /**
     * @return the purchases, the oldest first; rows that cannot be read are left out
     * @throws IOException if the file cannot be read or has another header
     */
    public List<Purchase> read() throws IOException {
        List<Purchase> purchases = new ArrayList<>();
        for (List<String> row : table.read()) {
            try {
                purchases.add(parse(row));
            } catch (IllegalArgumentException e) {
                // a row changed by hand: the other purchases still count
            }
        }
        return purchases;
    }

    void write(List<Purchase> purchases) throws IOException {
        table.write(purchases.stream().map(PurchaseFile::format).toList());
    }

    static String format(Purchase purchase) {
        return HistoryCsv.join(List.of(purchase.playerName(), purchase.character().id(),
                String.valueOf(purchase.price()), purchase.inUse() ? "yes" : "no"));
    }

    /** @throws IllegalArgumentException if the values are not a purchase */
    static Purchase parse(List<String> values) {
        if (values.size() != COLUMNS) {
            throw new IllegalArgumentException("has " + values.size() + " values instead of " + COLUMNS);
        }
        return new Purchase(values.get(0), PieceCharacter.fromId(values.get(1)),
                Integer.parseInt(values.get(2).trim()), values.get(3).trim().equalsIgnoreCase("yes"));
    }
}
