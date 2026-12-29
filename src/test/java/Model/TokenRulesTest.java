package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the tokens of a finished game (bonus, FR-T-01 proposed). */
class TokenRulesTest {

    @ParameterizedTest(name = "{0}: place {1} of {2} gets {3}")
    @CsvSource({
        "EASY,1,4,70", "EASY,2,4,50", "EASY,3,4,30", "EASY,4,4,10",
        "EASY,1,3,50", "EASY,1,2,30", "EASY,2,2,10",
        "MEDIUM,1,4,140", "MEDIUM,2,2,20",
        "HARD,1,4,210", "HARD,4,4,30"
    })
    void aPlaceGivesItsTokens(Difficulty level, int place, int players, int tokens) {
        assertEquals(tokens, TokenRules.earned(level, place, players));
    }

    @Test
    void aBetterPlaceAlwaysGivesMore() {
        for (Difficulty level : Difficulty.values()) {
            for (int place = 2; place <= 4; place++) {
                assertTrue(TokenRules.earned(level, place - 1, 4) > TokenRules.earned(level, place, 4));
            }
        }
    }

    @Test
    void theComputerGetsNothingButCountsAsAPlayerBehind() {
        assertEquals(List.of(100, 0, 20),
                TokenRules.forGame(Difficulty.MEDIUM, List.of("Dana", "Computer 2", "Omar")));
    }

    @Test
    void aNameThatIsTwiceInAGameGetsTheBetterPlaceOnly() {
        assertEquals(List.of(30, 0), TokenRules.forGame(Difficulty.EASY, List.of("Dana", " dana")));
    }

    @Test
    void aPlaceThatDoesNotExistIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> TokenRules.earned(Difficulty.EASY, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> TokenRules.earned(Difficulty.EASY, 3, 2));
    }
}
