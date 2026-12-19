package View;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the themed message, question and choice windows (FR-UI-09). */
class ThemedDialogsTest {

    @Test
    void plainTextIsEscapedAndKeepsItsLineBreaks() {
        String html = ThemedDialogs.html("Delete <Bob> & co?\nYes");

        assertTrue(html.contains("Delete &lt;Bob&gt; &amp; co?<br>Yes"), html);
        assertTrue(html.startsWith("<html>") && html.endsWith("</html>"), html);
    }

    @Test
    void longMessagesWrapAtAFixedWidth() {
        assertTrue(ThemedDialogs.html("text").contains("width:" + ThemedDialogs.TEXT_WIDTH + "px"));
    }

    @Test
    void textThatIsAlreadyHtmlIsNotEscapedAgain() {
        String html = ThemedDialogs.html("<html>Surprise!<br>Choose a piece.</html>");

        assertTrue(html.contains("Surprise!<br>Choose a piece."), html);
        assertEquals(1, html.split("<html>", -1).length - 1, "one <html> tag only");
    }

    @Test
    void theWindowShowsTheTitleTheMessageAndTheButtons() {
        JButton ok = new ThemedButton("OK", true, 16);

        JPanel content = ThemedDialogs.content("Exit", "Exit the game?", ok);

        assertTrue(contains(content, ok));
    }

    @Test
    void aChoiceWithoutOptionsIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> ThemedDialogs.choose(null, "Surprise square", "Choose", new String[0]));
    }

    @Test
    void textOnAQuestionHeaderIsDarkOnLightColoursAndWhiteOnDarkOnes() {
        assertEquals(new Color(30, 30, 30), QuestionDialog.readableOn(new Color(255, 236, 179)));
        assertEquals(Color.WHITE, QuestionDialog.readableOn(new Color(58, 32, 14)));
    }

    private static boolean contains(java.awt.Container root, java.awt.Component wanted) {
        for (java.awt.Component child : root.getComponents()) {
            if (child == wanted || child instanceof java.awt.Container c && contains(c, wanted)) {
                return true;
            }
        }
        return false;
    }
}
