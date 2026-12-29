package View;

import Model.Difficulty;
import Model.PlayerColor;
import Model.WinnerSummary;
import Model.WinnerSummary.Medal;
import Model.WinnerSummary.Place;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the tokens on the results screen (bonus, FR-T-01 proposed). */
class ResultsTokensTest {

    @Test
    void theResultsShowTheTokensOfThePeopleOnly() {
        ResultsView results = new ResultsView();
        results.showResults(new WinnerSummary(List.of(
                new Place(1, "Dana", PlayerColor.RED, 4, Medal.GOLD),
                new Place(2, "Computer 2", PlayerColor.BLUE, 1, Medal.NONE)),
                Difficulty.MEDIUM, 75, OptionalInt.of(3)));

        results.showTokens(List.of(60, 0), List.of(240, 0));

        List<String> texts = new ArrayList<>();
        collectTexts(results, texts);
        assertTrue(texts.contains("+60  (now 240)"), texts.toString());
        assertFalse(texts.stream().anyMatch(text -> text.startsWith("+0")), texts.toString());
    }

    private static void collectTexts(Container container, List<String> texts) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null) {
                texts.add(label.getText());
            }
            if (child instanceof Container inside) {
                collectTexts(inside, texts);
            }
        }
    }
}
