package Model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static Model.PlayerColor.BLUE;
import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static Model.PlayerColor.YELLOW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link GameConfig} (SRS FR-G-01..03). */
class GameConfigTest {

    private static String check(List<String> names, List<PlayerColor> colors) {
        return GameConfig.validate(Difficulty.EASY, names, colors);
    }

    @Test
    void validSetupIsAcceptedAndKeptInTurnOrder() {
        GameConfig config = new GameConfig(Difficulty.EASY,
                List.of("Dana", "Omar", "Lina"), List.of(BLUE, RED, GREEN));

        assertEquals(Difficulty.EASY, config.getDifficulty());
        assertEquals(3, config.getPlayerCount());
        assertEquals(List.of("Dana", "Omar", "Lina"), config.getPlayerNames());
        assertEquals(List.of(BLUE, RED, GREEN), config.getPlayerColors());
    }

    @Test
    void twoToFourPlayersAreAllowed() {
        assertEquals("A game needs 2 to 4 players.", check(List.of("Dana"), List.of(RED)));
        assertNull(check(List.of("A", "B"), List.of(RED, GREEN)));
        assertNull(check(List.of("A", "B", "C", "D"), List.of(RED, GREEN, YELLOW, BLUE)));
        assertEquals("A game needs 2 to 4 players.",
                check(List.of("A", "B", "C", "D", "E"), List.of(RED, GREEN, YELLOW, BLUE, RED)));
    }

    @Test
    void everyPlayerNeedsAName() {
        assertEquals("Player 2: please enter a name.",
                check(List.of("Dana", ""), List.of(RED, GREEN)));
        assertEquals("Player 1: please enter a name.",
                check(List.of("   ", "Omar"), List.of(RED, GREEN)));
        assertEquals("Player 2: please enter a name.",
                check(Arrays.asList("Dana", null), List.of(RED, GREEN)));
    }

    @Test
    void namesCanHaveAtMostFifteenCharacters() {
        String fifteen = "A".repeat(GameConfig.MAX_NAME_LENGTH);
        assertNull(check(List.of(fifteen, "Omar"), List.of(RED, GREEN)));
        assertEquals("Player 1: the name can have at most 15 characters.",
                check(List.of(fifteen + "A", "Omar"), List.of(RED, GREEN)));
    }

    @Test
    void namesAreTrimmedBeforeCheckingAndStoring() {
        String fifteen = "A".repeat(GameConfig.MAX_NAME_LENGTH);
        assertNull(check(List.of("  " + fifteen + "  ", "Omar"), List.of(RED, GREEN)));

        GameConfig config = new GameConfig(Difficulty.EASY,
                List.of("  Dana ", "Omar"), List.of(RED, GREEN));
        assertEquals(List.of("Dana", "Omar"), config.getPlayerNames());
    }

    @Test
    void namesMustBeDifferentIgnoringCase() {
        assertEquals("Each player needs a different name (\"dana\" is used twice).",
                check(List.of("Dana", "dana"), List.of(RED, GREEN)));
        assertEquals("Each player needs a different name (\"Dana\" is used twice).",
                check(List.of("Dana", " Dana "), List.of(RED, GREEN)));
    }

    @Test
    void coloursMustBeDifferent() {
        assertEquals("Each player needs a different colour.",
                check(List.of("Dana", "Omar"), List.of(RED, RED)));
    }

    @Test
    void missingOrMismatchedInputIsRejected() {
        assertEquals("Please choose a difficulty.",
                GameConfig.validate(null, List.of("A", "B"), List.of(RED, GREEN)));
        assertEquals("Each player needs a name and a colour.", check(null, List.of(RED, GREEN)));
        assertEquals("Each player needs a name and a colour.", check(List.of("A", "B"), null));
        assertEquals("Each player needs a name and a colour.",
                check(List.of("A", "B", "C"), List.of(RED, GREEN)));
        assertEquals("Each player needs a name and a colour.",
                check(List.of("A", "B"), Arrays.asList(RED, null)));
    }

    @Test
    void constructorRejectsInvalidSetupWithTheSameMessage() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"), List.of(RED, RED)));
        assertEquals("Each player needs a different colour.", e.getMessage());
    }

    @Test
    void configCannotBeChangedFromOutside() {
        List<String> names = new ArrayList<>(List.of("Dana", "Omar"));
        List<PlayerColor> colors = new ArrayList<>(List.of(RED, GREEN));
        GameConfig config = new GameConfig(Difficulty.EASY, names, colors);

        names.set(0, "Changed");
        colors.set(0, BLUE);
        assertEquals("Dana", config.getPlayerNames().get(0));
        assertEquals(RED, config.getPlayerColors().get(0));
        assertThrows(UnsupportedOperationException.class, () -> config.getPlayerNames().clear());
        assertThrows(UnsupportedOperationException.class, () -> config.getPlayerColors().clear());
    }
}
