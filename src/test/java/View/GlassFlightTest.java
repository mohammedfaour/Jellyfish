package View;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The glass that flies to the castle at the end of a capture film (bonus, FR-TT-04 proposed). */
class GlassFlightTest {

    private static final Rectangle HOME = new Rectangle(400, 300, 30, 30);
    private final List<Rectangle> drawn = new ArrayList<>();
    private final GlassFlight flight = new GlassFlight(new Point2D.Double(100, 80), HOME, Color.BLUE,
            new Random(3), (g, place) -> drawn.add(place));

    private BufferedImage paint(double seconds) {
        BufferedImage image = new BufferedImage(500, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        flight.paint(g, seconds);
        g.dispose();
        return image;
    }

    @Test
    void everyPieceStartsAtTheSquareAndEndsInsideItsPlaceInTheCastle() {
        for (int i = 0; i < flight.pieces(); i++) {
            double[] first = flight.position(i, 0);
            assertEquals(100, first[0], 0.001);
            assertEquals(80, first[1], 0.001);
            double[] last = flight.position(i, GlassFlight.ARRIVED);
            assertEquals(1, last[2], 0.001);
            assertTrue(HOME.contains(last[0], last[1]), "piece " + i);
        }
    }

    @Test
    void thePawnIsDrawnOnlyWhenTheGlassArrives() {
        paint(0.5);
        assertTrue(drawn.isEmpty());
        paint(GlassFlight.ARRIVED);
        assertEquals(List.of(HOME), drawn);
    }

    @Test
    void atTheEndOnlyThePawnIsLeftAndTheBoardIsBrightAgain() {
        BufferedImage end = paint(GlassFlight.SECONDS);
        for (int x = 0; x < 500; x += 3) {
            for (int y = 0; y < 400; y += 3) {
                assertEquals(0, end.getRGB(x, y) & 0xFFFFFF, x + ", " + y);
            }
        }
        assertEquals(0, GlassFlight.dimmed(GlassFlight.SECONDS), 0.001);
        assertEquals(0.5, GlassFlight.dimmed(0), 0.001);
    }
}
