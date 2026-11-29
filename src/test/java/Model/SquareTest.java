package Model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the square classes (SRS FR-B-07, FR-B-08, FR-B-09). */
class SquareTest {

    @Test
    void onlyStartProtectionAndHomeSquaresProtectPieces() {
        assertFalse(new RegularSquare(5).isProtected());
        assertTrue(new StartSquare(0, PlayerColor.RED).isProtected());
        assertTrue(new ProtectionSquare(8).isProtected());
        assertFalse(new ArrowSquare(50, PlayerColor.RED).isProtected());
        assertTrue(new HomeSquare(3, PlayerColor.RED).isProtected());
    }

    @Test
    void eachSquareReportsItsType() {
        assertEquals(SquareType.REGULAR, new RegularSquare(5).getType());
        assertEquals(SquareType.START, new StartSquare(0, PlayerColor.RED).getType());
        assertEquals(SquareType.PROTECTION, new ProtectionSquare(8).getType());
        assertEquals(SquareType.ARROW, new ArrowSquare(50, PlayerColor.RED).getType());
        assertEquals(SquareType.HOME, new HomeSquare(1, PlayerColor.RED).getType());
    }

    @Test
    void specialSquaresHaveDistinctSymbols() {
        assertEquals("#", new StartSquare(0, PlayerColor.RED).getSymbol());
        assertEquals("★", new ProtectionSquare(8).getSymbol());
        assertEquals("→", new ArrowSquare(50, PlayerColor.RED).getSymbol());
        assertEquals("", new RegularSquare(5).getSymbol());
    }

    @Test
    void arrowRedirectsOnlyPiecesOfItsOwnColour() {
        ArrowSquare redArrow = new ArrowSquare(50, PlayerColor.RED);
        assertTrue(redArrow.redirects(PlayerColor.RED));
        assertFalse(redArrow.redirects(PlayerColor.GREEN));
        assertFalse(redArrow.redirects(PlayerColor.YELLOW));
        assertFalse(redArrow.redirects(PlayerColor.BLUE));
    }

    @Test
    void onlyTheSixthHomeSquareIsTheFinish() {
        for (int step = 1; step <= 5; step++) {
            assertFalse(new HomeSquare(step, PlayerColor.BLUE).isFinish());
        }
        assertTrue(new HomeSquare(6, PlayerColor.BLUE).isFinish());
    }

    @Test
    void questionSquareIsNotProtectedButSurpriseSquareIs() {
        assertFalse(new QuestionSquare(7, QuestionLevel.EASY).isProtected());
        assertTrue(new SurpriseSquare(9).isProtected());
    }

    @Test
    void questionAndSurpriseSquaresReportTheirTypeAndSymbol() {
        assertEquals(SquareType.QUESTION, new QuestionSquare(7, QuestionLevel.HARD).getType());
        assertEquals("?", new QuestionSquare(7, QuestionLevel.HARD).getSymbol());
        assertEquals(SquareType.SURPRISE, new SurpriseSquare(9).getType());
        assertEquals("!", new SurpriseSquare(9).getSymbol());
    }

    @Test
    void questionSquareKeepsItsLevelAndColour() {
        assertEquals(QuestionLevel.EASY, new QuestionSquare(1, QuestionLevel.EASY).getLevel());
        assertEquals("green", QuestionLevel.EASY.getColorName());
        assertEquals("yellow", QuestionLevel.MEDIUM.getColorName());
        assertEquals("red", QuestionLevel.HARD.getColorName());
    }

    @Test
    void invalidSquaresAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionSquare(3, null));
        assertThrows(IllegalArgumentException.class, () -> new SurpriseSquare(-1));
        assertThrows(IllegalArgumentException.class, () -> new RegularSquare(-1));
        assertThrows(IllegalArgumentException.class, () -> new HomeSquare(0, PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new HomeSquare(7, PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> new StartSquare(0, null));
        assertThrows(IllegalArgumentException.class, () -> new ArrowSquare(50, null));
    }
}
