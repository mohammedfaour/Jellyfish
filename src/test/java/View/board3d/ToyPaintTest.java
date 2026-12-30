package View.board3d;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Tests for the paint of the 3D characters (bonus, FR-T-03 proposed). */
class ToyPaintTest {

    private static final ToyPaint RED = new ToyPaint(0.8, 0.1, 0.0);
    private static final ToyPaint WHITE = new ToyPaint(1, 1, 1);

    @Test
    void aSurfaceGetsTheColourAndTheFinish() {
        Shader.Surface s = new Shader.Surface();
        s.metal = true;

        RED.shiny(0.2, 0.06).coat(s);

        assertEquals(0.8, s.r);
        assertEquals(0.1, s.g);
        assertEquals(0.0, s.b);
        assertEquals(0.2, s.rough);
        assertEquals(0.06, s.spec);
        assertFalse(s.metal, "what was there before is painted over");
    }

    @Test
    void aMixIsBetweenTheTwoColours() {
        ToyPaint mix = RED.mixedWith(WHITE, 0.25);

        assertEquals(0.85, mix.r, 1e-9);
        assertEquals(0.325, mix.g, 1e-9);
        assertEquals(0.25, mix.b, 1e-9);
    }

    @Test
    void stripesTakeTurnsFromTheBottomUp() {
        ToyPaint stripes = RED.striped(WHITE, 0.01);

        assertEquals(RED.r, stripes.at(0, 0.005).r);
        assertSame(WHITE, stripes.at(0, 0.015));
        assertEquals(RED.r, stripes.at(0, 0.025).r);
        assertSame(WHITE, stripes.at(0.03, 0.015), "a stripe goes all the way across");
    }

    @Test
    void aCrossHasTwoArmsAndLeavesTheCorners() {
        ToyPaint cross = WHITE.crossed(RED, 0.06);

        assertSame(RED, cross.at(0, 0.09), "the arm up");
        assertSame(RED, cross.at(-0.03, 0.06), "the arm to the side");
        assertEquals(WHITE.g, cross.at(0.03, 0.09).g, "a corner");
    }

    @Test
    void aPaintNeverChanges() {
        RED.striped(WHITE, 0.01);
        RED.shiny(0, 1);

        assertSame(RED, RED.at(0, 0.015));
        Shader.Surface s = new Shader.Surface();
        RED.coat(s);
        assertEquals(0.45, s.rough);
    }
}
