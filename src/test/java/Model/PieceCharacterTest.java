package Model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the characters and their prices (bonus, FR-T-03 proposed). */
class PieceCharacterTest {

    @Test
    void onlyThePawnIsFreeAndThePricesRise() {
        PieceCharacter[] all = PieceCharacter.values();
        assertEquals(PieceCharacter.PAWN, all[0]);
        assertEquals(0, all[0].getPrice());
        for (int i = 1; i < all.length; i++) {
            assertTrue(all[i].getPrice() > all[i - 1].getPrice(), all[i].getDisplayName());
        }
    }

    @Test
    void oneWonGameOfFourPlayersBuysTheFirstCharacter() {
        assertTrue(TokenRules.earned(Difficulty.EASY, 1, 4) >= PieceCharacter.CAT.getPrice());
    }

    @Test
    void theNameInTheFileLeadsBackToTheCharacter() {
        for (PieceCharacter character : PieceCharacter.values()) {
            assertEquals(character, PieceCharacter.fromId(character.id()));
        }
        assertEquals(PieceCharacter.CAT, PieceCharacter.fromId(" Cat "));
        assertThrows(IllegalArgumentException.class, () -> PieceCharacter.fromId("dragon"));
    }
}
