package View;

import Model.Difficulty;
import Model.PlayerColor;
import Model.WinnerSummary;
import Model.WinnerSummary.Medal;
import Model.WinnerSummary.Place;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The results screen opens with fireworks for the winner (bonus). */
class ResultsViewTest {

    @Test
    void theResultsOpenWithFireworks() throws Exception {
        WinnerSummary summary = new WinnerSummary(List.of(
                new Place(1, "Mohamad", PlayerColor.RED, 4, Medal.GOLD),
                new Place(2, "Amjad", PlayerColor.GREEN, 2, Medal.SILVER)),
                Difficulty.EASY, 320, OptionalInt.empty());
        ResultsView[] view = new ResultsView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new ResultsView();
            view[0].setSize(1000, 700);
            view[0].showResults(summary);
            BufferedImage img = new BufferedImage(1000, 700, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            view[0].paint(g);           // the fireworks are drawn over the screen without an error
            g.dispose();
        });
        assertTrue(view[0].hasFireworks());
    }

    @Test
    void fireworksLastAFewSecondsAndEnd() {
        Fireworks f = new Fireworks(4, 3, new java.awt.Color[] {java.awt.Color.RED}, 1);
        assertTrue(f.length() > 4 && f.length() < 10);
        BufferedImage img = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        f.paint(g, 400, 300, 2.0);
        g.dispose();
        boolean lit = false;
        for (int y = 0; y < 300 && !lit; y += 2) {
            for (int x = 0; x < 400 && !lit; x += 2) {
                lit = (img.getRGB(x, y) & 0xffffff) != 0;
            }
        }
        assertTrue(lit, "something is drawn in the sky");
    }
}
