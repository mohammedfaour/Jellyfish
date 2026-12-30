package View.board3d;

import View.board3d.Figure.Box;
import View.board3d.Figure.Disc;
import View.board3d.Figure.Egg;
import View.board3d.Figure.Part;
import View.board3d.Figure.Ring;
import View.board3d.Figure.Rod;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the figures that the 3D characters are made of (bonus, FR-T-03 proposed). */
class FigureTest {

    private static final ToyPaint RED = new ToyPaint(1, 0, 0);
    private static final ToyPaint BLUE = new ToyPaint(0, 0, 1);

    private static double distance(Shader.Sdf figure, double x, double y, double z) {
        return figure.map(x, y, z, new Shader.Hit());
    }

    private static Figure of(Part part) {
        Figure f = new Figure(0);
        f.add(part, RED);
        return f;
    }

    @Test
    void everyShapeHasItsSizeAtItsPlace() {
        assertEquals(0.02, distance(of(new Egg(0.1, 0, 0, 0.03, 0.03, 0.03)), 0.15, 0, 0), 1e-9);
        assertEquals(0.02, distance(of(new Disc(0, 0, 0.1, 0.05, 0.01, 0.002)), 0, 0, 0.13), 1e-9);
        assertEquals(0.02, distance(of(new Box(0, 0.1, 0, 0.01, 0.02, 0.03, 0.002)), 0, 0.14, 0), 1e-9);
        assertEquals(0.02, distance(of(new Ring(0, 0, 0, 0.05, 0.01)), 0.08, 0, 0), 1e-9);
        assertEquals(0.02, distance(of(new Rod(0, 0, 0, 0, 0, 0.1, 0.01, 0.01)), 0, 0, 0.13), 1e-9);
    }

    @Test
    void insideAShapeTheDistanceIsNegative() {
        assertTrue(distance(of(new Egg(0, 0, 0.1, 0.03, 0.02, 0.01)), 0, 0, 0.1) < 0);
        assertTrue(distance(of(new Rod(0, 0, 0, 0.1, 0, 0, 0.01, 0.002)), 0.05, 0, 0) < 0);
        assertTrue(distance(of(new Ring(0, 0, 0, 0.05, 0.01)), 0, 0, 0) > 0, "a ring has a hole");
    }

    @Test
    void aRodCanBeThickAtOneEndAndThinAtTheOther() {
        Figure cone = of(new Rod(0, 0, 0, 0, 0, 0.1, 0.03, 0.002));

        assertTrue(distance(cone, 0.02, 0, 0.005) < 0, "wide at the bottom");
        assertTrue(distance(cone, 0.02, 0, 0.095) > 0, "narrow at the top");
    }

    /** The front is where the camera stands: Red's side at 0 degrees, then on round the table. */
    @Test
    void theFrontIsTurnedToTheCamera() {
        for (double theta : new double[] {0, 45, 90, 180, 292.5}) {
            Figure f = new Figure(theta);
            f.add(new Egg(0, 0.05, 0.1, 0.01, 0.01, 0.01), RED);
            Camera3D camera = new Camera3D(theta, 34, 3.4, 2.3, 100, 100);
            double length = Math.hypot(camera.px, camera.py);

            double nose = distance(f, camera.px / length * 0.05, camera.py / length * 0.05, 0.1);

            assertEquals(-0.01, nose, 1e-9, "the nose from " + theta + " degrees");
        }
    }

    @Test
    void theNearestPartGivesThePaint() {
        Figure f = new Figure(0);
        f.add(new Egg(-0.05, 0, 0, 0.02, 0.02, 0.02), RED);
        f.add(new Egg(0.05, 0, 0, 0.02, 0.02, 0.02), BLUE);
        Shader.Hit hit = new Shader.Hit();
        Shader.Surface s = new Shader.Surface();

        f.map(0.031, 0, 0, hit);
        f.material(hit.material, hit.id, 0.031, 0, 0, s);
        assertEquals(1, s.b);

        f.map(-0.031, 0, 0, hit);
        f.material(hit.material, hit.id, -0.031, 0, 0, s);
        assertEquals(1, s.r);
    }

    /** Parts that are far away are left out to save time; the answer must stay the same. */
    @Test
    void leavingOutFarPartsNeverChangesTheDistance() {
        Supplier<Part[]> parts = () -> new Part[] {
            new Disc(0, 0, 0.007, 0.054, 0.007, 0.003), new Rod(0, 0, 0.034, 0, 0, 0.082, 0.036, 0.021),
            new Egg(0, 0, 0.115, 0.037, 0.034, 0.033), new Box(0, 0.03, 0.12, 0.01, 0.002, 0.005, 0.001),
            new Ring(0, 0, 0.08, 0.023, 0.009), new Rod(0.03, -0.01, 0.13, 0.056, -0.014, 0.143, 0.0055, 0.0032)};
        Figure all = new Figure(30);
        for (Part part : parts.get()) {
            all.add(part, RED);
        }
        Random random = new Random(1);
        for (int i = 0; i < 20_000; i++) {
            double x = random.nextDouble() * 0.3 - 0.15, y = random.nextDouble() * 0.3 - 0.15, z = random.nextDouble() * 0.3;
            double least = Double.MAX_VALUE;
            for (Part part : parts.get()) {
                Figure one = new Figure(30);
                one.add(part, RED);
                least = Math.min(least, distance(one, x, y, z));
            }
            assertEquals(least, distance(all, x, y, z), 1e-12);
        }
    }
}
