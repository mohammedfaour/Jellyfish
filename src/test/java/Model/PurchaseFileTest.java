package Model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the file of the bought characters (bonus, FR-T-02 proposed). */
class PurchaseFileTest {

    @TempDir
    Path folder;

    private Path path;
    private PurchaseFile file;

    @BeforeEach
    void createFile() {
        path = folder.resolve(PurchaseFile.FILE_NAME);
        file = new PurchaseFile(path);
    }

    @Test
    void whatIsSavedIsReadBack() throws IOException {
        List<Purchase> purchases = List.of(new Purchase("Dana", PieceCharacter.CAT, 60, false),
                new Purchase("Smith, \"Jo\"", PieceCharacter.KING, 500, true),
                new Purchase("דנה", PieceCharacter.ROBOT, 200, true));

        file.write(purchases);

        assertEquals(purchases, file.read());
        assertEquals("player,character,price,in_use", Files.readAllLines(path).get(0));
    }

    @Test
    void aMissingFileMeansNothingWasBought() throws IOException {
        assertEquals(List.of(), file.read());
        assertFalse(Files.exists(path));
    }

    @Test
    void aBadRowIsLeftOut() throws IOException {
        Files.writeString(path, PurchaseFile.HEADER + "\n"
                + "Dana,cat,60,yes\nDana,dragon,60,no\nDana,ninja,much,no\nDana,pawn,0,no\n"
                + "Dana,robot,-5,no\n,cat,60,no\nDana,cat\nOmar,king,500,no\n");

        assertEquals(List.of(new Purchase("Dana", PieceCharacter.CAT, 60, true),
                new Purchase("Omar", PieceCharacter.KING, 500, false)), file.read());
    }

    @Test
    void aFileWithAnotherHeaderIsNeverChanged() throws IOException {
        Files.writeString(path, "my,own,notes\n");

        assertThrows(IOException.class, () -> file.read());
        assertEquals("my,own,notes\n", Files.readString(path));
    }

    @Test
    void theFileIsNextToTheGameHistory() {
        assertEquals(GameHistory.defaultFile().getParent(), PurchaseFile.defaultFile().getParent());
        assertTrue(PurchaseFile.defaultFile().endsWith("player_characters.csv"));
        assertThrows(IllegalArgumentException.class, () -> new PurchaseFile(null));
    }

    @Test
    void aPurchaseNeedsAPlayerAndACharacterThatCostsTokens() {
        assertThrows(IllegalArgumentException.class, () -> new Purchase(" ", PieceCharacter.CAT, 60, false));
        assertThrows(IllegalArgumentException.class, () -> new Purchase("Dana", null, 60, false));
        assertThrows(IllegalArgumentException.class, () -> new Purchase("Dana", PieceCharacter.PAWN, 0, false));
        assertTrue(new Purchase("Dana ", PieceCharacter.CAT, 60, false).isOf(" dana"));
        assertFalse(new Purchase("Dana", PieceCharacter.CAT, 60, false).isOf("Omar"));
    }
}
