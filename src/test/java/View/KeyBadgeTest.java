package View;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the numbers on the pieces for the keyboard (bonus, FR-UI-13 proposed). */
class KeyBadgeTest {

    private static double gap(Ellipse2D a, Ellipse2D b) {
        return Math.hypot(a.getCenterX() - b.getCenterX(), a.getCenterY() - b.getCenterY())
                - (a.getWidth() + b.getWidth()) / 2;
    }

    /** Regression: on a Double Block of the 3D table one number covered the other. */
    @Test
    void theNumbersOfADoubleBlockDoNotCoverEachOther() {
        Ellipse2D.Double back = new Ellipse2D.Double(100, 90, 14, 14);
        Ellipse2D.Double front = new Ellipse2D.Double(96, 100, 14, 14);

        KeyBadge.keepApart(List.of(back, front));

        assertEquals(96, front.x, "the one in front keeps its place");
        assertEquals(90, back.y, "the other one only goes to the side");
        assertTrue(gap(front, back) > -0.1, "gap " + gap(front, back));
    }

    @Test
    void fourPiecesInAnyPlacesKeepFourReadableNumbers() {
        Random random = new Random(3);
        for (int round = 0; round < 500; round++) {
            List<Ellipse2D.Double> places = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                places.add(new Ellipse2D.Double(random.nextInt(40), random.nextInt(40), 14, 14));
            }
            KeyBadge.keepApart(places);
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < i; j++) {
                    assertTrue(gap(places.get(i), places.get(j)) > -0.1, "round " + round);
                }
            }
        }
    }

    @Test
    void numbersThatHaveRoomStayWhereTheyAre() {
        Ellipse2D.Double left = new Ellipse2D.Double(10, 10, 16, 16);
        Ellipse2D.Double right = new Ellipse2D.Double(27, 10, 16, 16);

        KeyBadge.keepApart(List.of(left, right));

        assertEquals(10, left.x);
        assertEquals(27, right.x);
    }

    @Test
    void theSolidPartLeavesOutTheSeeThroughEdge() {
        BufferedImage picture = new BufferedImage(60, 90, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(20, 30, 15, 40);
        g.dispose();

        assertEquals(new Rectangle(20, 30, 15, 40), KeyBadge.solidPart(picture));
    }
}
