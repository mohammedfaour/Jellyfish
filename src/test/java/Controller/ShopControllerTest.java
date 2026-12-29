package Controller;

import Model.Difficulty;
import Model.GameConfig;
import Model.GameHistory;
import Model.PieceCharacter;
import Model.PlayerColor;
import Model.PlayerType;
import Model.PurchaseFile;
import Model.TokenShop;
import View.ShopView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for buying and using characters on the shop screen (bonus, FR-T-02 proposed). */
class ShopControllerTest {

    @TempDir
    Path folder;

    private final ShopView view = new ShopView();
    private final List<String> questions = new ArrayList<>();
    private boolean answer = true;
    private int sounds;
    private int backs;
    private GameHistory history;
    private PurchaseFile file;
    private ShopController controller;

    @BeforeEach
    void createController() {
        history = new GameHistory(folder.resolve("history.csv"));
        file = new PurchaseFile(folder.resolve(PurchaseFile.FILE_NAME));
        controller = new ShopController(view, new TokenShop(history, file), question -> {
            questions.add(question);
            return answer;
        }, () -> sounds++);
    }

    private void play(Difficulty level, String... places) throws IOException {
        history.save(level, List.of(places), LocalDateTime.of(2026, 12, 30, 20, 0), Duration.ofMinutes(9));
    }

    private void press(PieceCharacter character) {
        view.getButton(character).doClick(0);
    }

    @Test
    void theShopOpensForTheWinnerOfTheLastGame() throws IOException {
        play(Difficulty.EASY, "Dana", "Omar");
        play(Difficulty.EASY, "Omar", "Dana");
        controller.open(() -> { });

        assertEquals("Omar", view.getPlayer());
        assertEquals("40 tokens", view.getBalanceText());
        assertTrue(view.getNote().startsWith("Finish a game"), view.getNote());
    }

    @Test
    void aCharacterIsBoughtAfterTheQuestion() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar"); // 90
        controller.open(() -> { });

        press(PieceCharacter.CAT);

        assertEquals(List.of("Buy the Cat for 60 tokens?\nDana has 90 tokens."), questions);
        assertEquals("30 tokens", view.getBalanceText());
        assertEquals("In use", view.getButton(PieceCharacter.CAT).getText());
        assertEquals("Dana bought the Cat. It is on the board in Dana's next game.", view.getNote());
        assertEquals(1, sounds);
        assertEquals(1, file.read().size());
    }

    @Test
    void withoutAYesNothingIsBought() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        answer = false;
        controller.open(() -> { });

        press(PieceCharacter.CAT);

        assertEquals("90 tokens", view.getBalanceText());
        assertEquals("Buy", view.getButton(PieceCharacter.CAT).getText());
        assertEquals(0, sounds);
        assertEquals(List.of(), file.read());
    }

    @Test
    void changingToACharacterThatIsOwnedAsksNothing() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        controller.open(() -> { });
        press(PieceCharacter.CAT);

        press(PieceCharacter.PAWN);

        assertEquals(1, questions.size());
        assertEquals("Use", view.getButton(PieceCharacter.CAT).getText());
        assertEquals("Dana plays the next game with the Pawn.", view.getNote());
        assertEquals("30 tokens", view.getBalanceText());
    }

    @Test
    void anotherPlayerHasTheirOwnTokensAndCharacters() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        controller.open(() -> { });
        press(PieceCharacter.CAT);

        view.choosePlayer("Omar");

        assertEquals("30 tokens", view.getBalanceText());
        assertEquals("30 more needed", view.getButton(PieceCharacter.CAT).getText());
        assertTrue(view.getNote().startsWith("Finish a game"), "the note about Dana is gone");
    }

    @Test
    void aPurchaseThatCannotBeSavedIsTold() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        controller.open(() -> { });
        Files.createDirectory(folder.resolve(PurchaseFile.FILE_NAME + ".new")); // blocks writing

        press(PieceCharacter.CAT);

        assertEquals("This could not be saved, so nothing was changed.", view.getNote());
        assertEquals("90 tokens", view.getBalanceText());
        assertEquals(0, sounds);
    }

    @Test
    void withoutGamesTheShopSaysHowToGetTokens() {
        controller.open(() -> { });

        assertTrue(view.getMessage().contains("Nobody has tokens yet"), view.getMessage());
    }

    @Test
    void aFileThatCannotBeReadClosesTheShopButNotTheGame() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        Files.writeString(folder.resolve(PurchaseFile.FILE_NAME), "my,own,notes\n");
        controller.open(() -> { });

        assertTrue(view.getMessage().contains("could not be read"), view.getMessage());
        assertEquals(Map.of(), controller.charactersFor(gameOf("Dana", "Omar")));
    }

    private static GameConfig gameOf(String red, String blue) {
        return new GameConfig(Difficulty.EASY, List.of(red, blue), List.of(PlayerColor.RED, PlayerColor.BLUE),
                List.of(PlayerType.HUMAN, PlayerType.HUMAN));
    }

    @Test
    void theNextGameIsPlayedWithTheCharacter() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        controller.open(() -> { });
        press(PieceCharacter.CAT);

        assertEquals(Map.of(PlayerColor.RED, PieceCharacter.PAWN, PlayerColor.BLUE, PieceCharacter.CAT),
                controller.charactersFor(gameOf("Omar", "dana")));
    }

    @Test
    void backReturnsToTheScreenTheShopWasOpenedFrom() throws IOException {
        play(Difficulty.HARD, "Dana", "Omar");
        controller.open(() -> backs++);
        controller.open(() -> backs += 10);

        view.pressBack();

        assertEquals(10, backs);
        assertFalse(view.getMessage().contains("closed"));
    }
}
