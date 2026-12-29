package View;

import View.AnswerButton.Mark;
import org.junit.jupiter.api.Test;

import java.awt.Font;
import java.awt.FontMetrics;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the options and the texts of the review screen (bonus, FR-Q-10 proposed). */
class AnswerButtonTest {

    private static final String LONG = "The data and the main logic are kept on the server, so updates, backups "
            + "and security are managed in one place";

    private final AnswerButton button = new AnswerButton(1);
    private final FontMetrics metrics = button.getFontMetrics(new Font(Font.SANS_SERIF, Font.PLAIN, 15));

    @Test
    void aLongTextContinuesOnTheNextLineAndNoWordIsLost() {
        List<String> lines = WrappedText.wrap(LONG, metrics, 200);

        assertTrue(lines.size() > 1);
        assertEquals(LONG, String.join(" ", lines));
        for (String line : lines) {
            assertTrue(metrics.stringWidth(line) <= 200, line);
        }
    }

    @Test
    void aLineBreakInTheTextIsKept() {
        assertEquals(List.of("first", "second line"), WrappedText.wrap("first\nsecond line", metrics, 500));
    }

    @Test
    void aWordWiderThanTheLineIsCut() {
        List<String> lines = WrappedText.wrap("WWWWWWWWWWWWWWWWWWWW", metrics, 60);

        assertTrue(lines.size() > 1);
        assertEquals("WWWWWWWWWWWWWWWWWWWW", String.join("", lines));
    }

    @Test
    void anOptionIsHigherWhenItsTextNeedsMoreLines() {
        button.show("short", Mark.NONE, "", true);
        int low = button.heightFor(300);
        button.show(LONG, Mark.NONE, "", true);

        assertTrue(button.heightFor(300) > low);
        assertTrue(button.heightFor(300) > button.heightFor(1200));
    }

    @Test
    void screenReadersHearTheLetterTheTextAndTheNote() {
        button.show("no", Mark.RIGHT, "Right answer", false);

        assertEquals("B. no (Right answer)", button.getAccessibleContext().getAccessibleName());
        assertFalse(button.isEnabled());
        button.show("no", Mark.NONE, "", true);
        assertEquals("B. no", button.getAccessibleContext().getAccessibleName());
        assertTrue(button.isEnabled());
    }

    @Test
    void everyMarkIsDrawn() {
        for (Mark mark : Mark.values()) {
            button.show(LONG, mark, mark == Mark.NONE ? "" : "note", mark == Mark.NONE);
            assertTrue(PodiumPanelTest.draws(button, 400, 60));
            assertTrue(PodiumPanelTest.draws(button, 60, 20));
        }
    }

    @Test
    void anEmptyTextNeedsNoRoom() {
        WrappedText text = new WrappedText(Font.PLAIN, 15, true);
        assertEquals(0, text.heightFor(300));
        text.setText("one");
        assertTrue(text.heightFor(300) > 0);
        assertTrue(PodiumPanelTest.draws(text, 300, 40));
    }
}
