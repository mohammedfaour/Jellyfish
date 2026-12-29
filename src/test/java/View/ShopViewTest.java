package View;

import Model.Difficulty;
import Model.GameHistory;
import Model.PieceCharacter;
import Model.PurchaseFile;
import Model.TokenShop;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the shop screen (bonus, FR-T-02 proposed). */
class ShopViewTest {

    @TempDir
    Path folder;

    private final ShopView view = new ShopView();
    private TokenShop shop;

    @BeforeEach
    void playTwoGames() throws IOException {
        GameHistory history = new GameHistory(folder.resolve("history.csv"));
        for (int i = 0; i < 2; i++) { // Dana 180, Omar 60
            history.save(Difficulty.HARD, List.of("Dana", "Omar"), LocalDateTime.of(2026, 12, 30, 20, i),
                    Duration.ofMinutes(9));
        }
        shop = new TokenShop(history, new PurchaseFile(folder.resolve(PurchaseFile.FILE_NAME)));
        shop.open();
    }

    @Test
    void aButtonSaysWhatThePlayerCanDo() throws IOException {
        shop.buy("Dana", PieceCharacter.CAT); // 120 left
        view.showShop(shop, "Dana");

        assertEquals("120 tokens", view.getBalanceText());
        assertButton(PieceCharacter.PAWN, "Use", true);
        assertButton(PieceCharacter.CAT, "In use", false);
        assertButton(PieceCharacter.NINJA, "Buy", true);
        assertButton(PieceCharacter.KING, "380 more needed", false);
    }

    private void assertButton(PieceCharacter character, String text, boolean enabled) {
        JButton button = view.getButton(character);
        assertEquals(text, button.getText());
        assertEquals(enabled, button.isEnabled(), character + ": " + text);
        assertEquals(character.getDisplayName() + ": " + text, button.getAccessibleContext().getAccessibleName());
    }

    @Test
    void everyButtonTellsWhichCharacterWasPressed() {
        view.showShop(shop, "Dana");
        List<PieceCharacter> pressed = new ArrayList<>();
        view.setCharacterListener(pressed::add);

        view.getButton(PieceCharacter.PIRATE).doClick(0);
        view.getButton(PieceCharacter.CAT).doClick(0);

        assertEquals(List.of(PieceCharacter.PIRATE, PieceCharacter.CAT), pressed);
    }

    @Test
    void onlyTheUserChoosesAPlayer() {
        List<String> chosen = new ArrayList<>();
        view.addPlayerListener(chosen::add);
        view.setPlayers(List.of("Dana", "Omar"), "Omar");
        assertEquals("Omar", view.getPlayer());
        assertEquals(List.of(), chosen, "filling the list is not a choice");

        view.choosePlayer("Dana");

        assertEquals(List.of("Dana"), chosen);
    }

    @Test
    void theLongestButtonTextFitsInEveryTheme() {
        view.setSize(980, 655); // the room inside the window
        layOut(view);
        String before = ThemeManager.get().current().id();
        try {
            for (Theme theme : ThemeManager.get().themes()) {
                ThemeManager.get().select(theme.id());
                JButton button = view.getButton(PieceCharacter.KING);
                FontMetrics metrics = button.getFontMetrics(button.getFont());
                assertTrue(metrics.stringWidth("500 more needed") + 16 <= button.getWidth(), theme.id());
            }
        } finally {
            ThemeManager.get().select(before);
        }
    }

    private static void layOut(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container inside) {
                layOut(inside);
            }
        }
    }
}
