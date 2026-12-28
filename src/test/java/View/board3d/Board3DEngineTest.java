package View.board3d;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The 3D table's engine (bonus): the camera, the thrown dice, the pictures of the pieces. */
class Board3DEngineTest {

    @Test
    void aScreenPointLeadsBackToTheSamePlaceOnTheTable() {
        Camera3D cam = Camera3D.fitting(90, 37, 2.4, 1280, 720);
        double[] screen = new double[3], table = new double[3];
        for (double[] p : new double[][] {{0, 0}, {0.5, -0.3}, {-0.8, 0.9}}) {
            cam.project(p[0], p[1], 0, screen);
            assertTrue(cam.onPlane(screen[0], screen[1], 0, table));
            assertEquals(p[0], table[0], 1e-6);
            assertEquals(p[1], table[1], 1e-6);
        }
    }

    @Test
    void theWholeBoardIsOnTheScreenFromEverySide() {
        for (double theta : new double[] {0, 90, 180, 270}) {
            Camera3D cam = Camera3D.fitting(theta, 37, 2.4, 1000, 700);
            double[] p = new double[3];
            for (double x : new double[] {-1, 1}) {
                for (double y : new double[] {-1, 1}) {
                    cam.project(x, y, 0, p);
                    assertTrue(p[0] >= 0 && p[0] <= 1000 && p[1] >= 0 && p[1] <= 700, "corner off the screen at " + theta);
                }
            }
        }
    }

    @Test
    void theCameraLooksFromThePlayersSide() {
        double[] red = new Camera3D(0, 37, 3, 2.4, 100, 100).towardsCamera();
        double[] green = new Camera3D(90, 37, 3, 2.4, 100, 100).towardsCamera();
        assertTrue(red[1] > 0.5, "Red sits on the +y side");
        assertTrue(green[0] < -0.5, "Green sits on the -x side");
    }

    @Test
    void aThrownDieStopsFlatOnTheTableWithTheRolledNumberOnTop() {
        for (int value = 1; value <= 6; value++) {
            DieThrow d = new DieThrow(new double[] {1.5, 1.3, 0.6}, new double[] {-0.5, -1.2, 1.1},
                    new double[] {12, -8, 6}, value, 2.2, 40 + value);
            double[] rot = d.rotations.get(d.rotations.size() - 1);
            double[] pos = d.positions.get(d.positions.size() - 1);
            int top = -1;
            for (int f = 0; f < 6; f++) {
                double up = rot[6 + f / 2] * (f % 2 == 1 ? -1 : 1);
                if (up > 0.99) {
                    top = f;
                }
            }
            assertTrue(top >= 0, "a face lies flat on the table");
            assertEquals(value, d.faces[top], "the rolled number is on top");
            assertEquals(TableScene.TABLE_Z + PieceScenes.DIE_HALF, pos[2], 1e-9, "it rests on the table");
            for (int pair = 0; pair < 3; pair++) {
                assertEquals(7, d.faces[pair * 2] + d.faces[pair * 2 + 1], "opposite faces add up to 7");
            }
            assertTrue(d.stopped(3.0));
        }
    }

    @Test
    void aPictureOfAPieceHasThePieceInItAndAClearBackground() {
        Camera3D cam = new Camera3D(0, 41, 3.4, 2.4, 100, 100);
        Sprite s = Sprite.render(new PieceScenes.Piece(0.5, 0.03, 0.02, true), cam, 300, 0.06, 0, 0.2);
        int w = s.image.getWidth(), h = s.image.getHeight();
        assertEquals(0, s.image.getRGB(0, 0) >>> 24, "corner is transparent");
        int middle = s.image.getRGB((int) s.anchorX, (int) (s.anchorY - 0.08 * 300));
        assertEquals(255, middle >>> 24, "the body is solid");
        assertTrue(((middle >> 16) & 255) > ((middle >> 8) & 255), "a red piece looks red");
        assertTrue(s.anchorX > 0 && s.anchorX < w && s.anchorY > 0 && s.anchorY <= h);
    }

    @Test
    void theBoardIsRaisedOnItsSquaresAndHollowInTheCastles() {
        boolean[][] tiles = new boolean[15][15];
        tiles[0][6] = true;
        TableScene scene = new TableScene(15, 116 / 900.0, (30 - 900) / 900.0, tiles, new int[][] {{0, 0}, {9, 0}, {0, 9}, {9, 9}},
                6, new int[] {6, 6}, new double[0][], 0);
        double cell = 116 / 900.0, origin = (30 - 900) / 900.0;
        double tileTop = scene.relief(origin + 6.5 * cell, origin + 0.5 * cell);
        double bowl = scene.relief(origin + 3 * cell, origin + 3 * cell);
        assertTrue(tileTop > 0.003, "a square stands out");
        assertTrue(bowl < -0.015, "the castle has a bowl");
        assertEquals(1.0, scene.bowlAmount(origin + 3 * cell, origin + 3 * cell), 1e-9);
    }
}
