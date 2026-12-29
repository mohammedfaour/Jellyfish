package Model;

import Model.TokenShop.Offer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for counting tokens and buying characters (bonus, FR-T-02 proposed). */
class TokenShopTest {

    @TempDir
    Path folder;

    private GameHistory history;
    private PurchaseFile file;
    private TokenShop shop;

    @BeforeEach
    void createShop() {
        history = new GameHistory(folder.resolve("history.csv"));
        file = new PurchaseFile(folder.resolve(PurchaseFile.FILE_NAME));
        shop = new TokenShop(history, file);
    }

    private void play(Difficulty level, String... places) throws IOException {
        history.save(level, List.of(places), LocalDateTime.of(2026, 12, 30, 20, 0), Duration.ofMinutes(9));
    }

    @Test
    void theTokensOfAllTheSavedGamesAreAdded() throws IOException {
        play(Difficulty.EASY, "Dana", "Omar", "Lina", "Yousef"); // 70 50 30 10
        play(Difficulty.HARD, "omar", "Dana");                   // 90 30
        shop.open();

        assertEquals(100, shop.balance("Dana"));
        assertEquals(140, shop.balance("OMAR"));
        assertEquals(10, shop.balance("Yousef"));
        assertEquals(0, shop.balance("Nobody"));
    }

    @Test
    void thePlayersOfTheLastGameComeFirstWithoutTheComputer() throws IOException {
        play(Difficulty.EASY, "Dana", "Omar");
        play(Difficulty.EASY, "Lina", "Computer 2", "dana");
        shop.open();

        assertEquals(List.of("Lina", "dana", "Omar"), shop.getPlayers());
        assertEquals(50, shop.balance("Lina"), "the computer counts as a player behind");
        assertEquals(0, shop.balance("Computer 2"));
    }

    @Test
    void aNameThatIsTwiceInAGameIsCountedOnce() throws IOException {
        play(Difficulty.EASY, "Dana", "dana"); // only possible in a row written by hand
        shop.open();

        assertEquals(30, shop.balance("Dana"));
    }

    @Test
    void aBoughtCharacterCostsItsPriceAndIsUsedAtOnce() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar"); // Dana 90
        shop.open();
        assertEquals(Offer.IN_USE, shop.offer("Dana", PieceCharacter.PAWN));
        assertEquals(Offer.CAN_BUY, shop.offer("Dana", PieceCharacter.CAT));
        assertEquals(Offer.TOO_EXPENSIVE, shop.offer("Dana", PieceCharacter.NINJA));
        assertEquals(10, shop.missing("Dana", PieceCharacter.NINJA));

        shop.buy("Dana", PieceCharacter.CAT);

        assertEquals(30, shop.balance("Dana"));
        assertEquals(PieceCharacter.CAT, shop.inUse("dana"));
        assertEquals(Offer.IN_USE, shop.offer("Dana", PieceCharacter.CAT));
        assertEquals(Offer.OWNED, shop.offer("Dana", PieceCharacter.PAWN));
        assertEquals(PieceCharacter.PAWN, shop.inUse("Omar"), "only for the player who bought it");
        TokenShop later = new TokenShop(history, file);
        later.open();
        assertEquals(30, later.balance("Dana"));
        assertEquals(PieceCharacter.CAT, later.inUse("Dana"));
    }

    @Test
    void onlyOneCharacterIsInUse() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar", "Lina", "Yousef"); // 210
        shop.open();
        shop.buy("Dana", PieceCharacter.CAT);
        shop.buy("Dana", PieceCharacter.NINJA);
        assertEquals(PieceCharacter.NINJA, shop.inUse("Dana"));

        shop.use("Dana", PieceCharacter.CAT);
        assertEquals(PieceCharacter.CAT, shop.inUse("Dana"));
        assertEquals(Offer.OWNED, shop.offer("Dana", PieceCharacter.NINJA));

        shop.use("Dana", PieceCharacter.PAWN);
        assertEquals(PieceCharacter.PAWN, shop.inUse("Dana"));
        assertEquals(50, shop.balance("Dana"), "changing costs nothing");
    }

    @Test
    void nobodyBuysTwiceOrWithoutTokens() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        shop.open();
        shop.buy("Dana", PieceCharacter.CAT);

        assertThrows(IllegalStateException.class, () -> shop.buy("Dana", PieceCharacter.CAT));
        assertThrows(IllegalStateException.class, () -> shop.buy("Omar", PieceCharacter.KING));
        assertThrows(IllegalStateException.class, () -> shop.use("Omar", PieceCharacter.CAT));
        assertEquals(1, file.read().size());
    }

    @Test
    void aPurchaseThatCannotBeSavedDidNotHappen() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        shop.open();
        Files.createDirectory(folder.resolve(PurchaseFile.FILE_NAME + ".new")); // blocks writing

        assertThrows(IOException.class, () -> shop.buy("Dana", PieceCharacter.CAT));

        assertEquals(90, shop.balance("Dana"));
        assertEquals(PieceCharacter.PAWN, shop.inUse("Dana"));
    }

    @Test
    void withoutTheOldGamesTheCharactersStay() throws IOException {
        file.write(List.of(new Purchase("Dana", PieceCharacter.ROBOT, 200, true)));
        shop.open();

        assertEquals(List.of("Dana"), shop.getPlayers());
        assertEquals(0, shop.balance("Dana"), "never below 0");
        assertEquals(PieceCharacter.ROBOT, shop.inUse("Dana"));
    }

    @Test
    void aGameGetsTheCharactersOfThePeopleInIt() throws IOException {
        file.write(List.of(new Purchase("Dana", PieceCharacter.CAT, 60, true),
                new Purchase("Bot", PieceCharacter.KING, 500, true)));
        shop.open();
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("DANA", "Omar", "Bot"),
                List.of(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN),
                List.of(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.COMPUTER_SMART));

        assertEquals(Map.of(PlayerColor.BLUE, PieceCharacter.CAT, PlayerColor.RED, PieceCharacter.PAWN),
                shop.charactersFor(config));
    }

    @Test
    void theFilesAreNeeded() {
        assertThrows(IllegalArgumentException.class, () -> new TokenShop(null, file));
        assertThrows(IllegalArgumentException.class, () -> new TokenShop(history, null));
    }
}
