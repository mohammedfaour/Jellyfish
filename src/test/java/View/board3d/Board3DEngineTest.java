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
        Sprite s = Sprite.render(new PieceScenes.Piece(0.5, 0.03, 0.02, PieceScenes.TURBAN), cam, 300, 0.06, 0, 0.2);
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

    @Test
    void farAwayTheBoardIsReadFromASmallerSmoothCopy() {
        int n = 64;
        int[] checker = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                checker[y * n + x] = ((x + y) % 2 == 0) ? 0xffffffff : 0xff000000;
            }
        }
        MipTexture mip = new MipTexture(checker, n, n);
        int near = mip.sample(10.0, 10.0, 1.0);
        int far = mip.sample(10.0, 10.0, 8.0);
        int grey = (far >> 16) & 255;
        assertTrue(near == 0xffffffff || near == 0xff000000, "close up: the real squares");
        assertTrue(grey > 100 && grey < 155, "far away: their average, not a flickering black or white (" + grey + ")");
    }

    @Test
    void thePlaceAroundTheTableGoesAllTheWayRound() {
        for (int theme : new int[] {Backdrop.HOUSE, Backdrop.FOREST, Backdrop.BEACH}) {
            Backdrop b = Backdrop.make(theme);
            int[] screen = new int[160 * 90];
            b.draw(screen, new Camera3D(theme * 120.0, 30, 3.6, 2.3, 160, 90), 1.0);
            int filled = 0;
            for (int c : screen) {
                if ((c >>> 24) != 0) {
                    filled++;
                }
            }
            assertEquals(screen.length, filled, "every pixel sees the place around the table");
        }
    }

    @Test
    void thePeopleHaveHandsOnTheTable() {
        People.Person p = new People.Person(180, new double[] {0.3, 0.2, 0.05}, new double[] {0.5, 0.3, 0.2},
                new double[] {0.03, 0.02, 0.01}, 0.1);
        People people = new People(java.util.List.of(p), People.KURTA, false);
        Shader.Hit hit = new Shader.Hit();
        double[] seat = p.seatXY();
        // the person sits at Yellow's side (y < 0), looking at the middle of the table
        assertTrue(seat[1] < -3, "Yellow's side");
        double chest = people.map(seat[0], seat[1] + 0.2, TableScene.TABLE_Z + 0.9, hit);
        assertTrue(chest < 0, "the body is there");
        assertEquals(People.M_CLOTHES, hit.material);
        // the right hand lies on the table near the person, towards the middle
        boolean hand = false;
        for (double dx = -1; dx <= 1 && !hand; dx += 0.02) {
            for (double dy = 0.8; dy <= 1.6 && !hand; dy += 0.02) {
                people.map(seat[0] + dx, seat[1] + dy, TableScene.TABLE_Z + 0.1, hit);
                hand = hit.d < 0 && hit.material == People.M_SKIN;
            }
        }
        assertTrue(hand, "a hand on the table");
    }

    @Test
    void eachHatSitsOnTheHead() {
        Shader.Hit hit = new Shader.Hit();
        new PieceScenes.Piece(0.5, 0.03, 0.02, PieceScenes.TURBAN).map(0, 0, 0.165, hit);
        assertTrue(hit.d < 0 && hit.material == PieceScenes.M_CLOTH, "the turban's cloth");
        new PieceScenes.Piece(0.5, 0.03, 0.02, PieceScenes.KASA).map(0.04, 0, 0.162, hit);
        assertTrue(hit.d < 0, "the straw cone is wider than the head");
        new PieceScenes.Piece(0.5, 0.03, 0.02, PieceScenes.SUN_HAT).map(0.05, 0, 0.154, hit);
        assertTrue(hit.d < 0 && hit.material == PieceScenes.M_STRAW, "the sun hat's brim");
        new PieceScenes.Piece(0.5, 0.03, 0.02, PieceScenes.NO_HAT).map(0, 0, 0.175, hit);
        assertTrue(hit.d > 0, "no hat before the piece finishes");
    }

    @Test
    void theFastAngleIsAsGoodAsJavasToFarLessThanAPixel() {
        java.util.Random r = new java.util.Random(3);
        double worst = 0;
        for (int i = 0; i < 200_000; i++) {
            double x = r.nextGaussian(), y = r.nextGaussian();
            worst = Math.max(worst, Math.abs(Backdrop.atan2(y, x) - Math.atan2(y, x)));
        }
        // one pixel of the 4096-pixel panorama is 2 pi / 4096 = 0.0015 radians
        org.junit.jupiter.api.Assertions.assertTrue(worst < 0.0001, "worst " + worst);
    }

    @Test
    void makingAPictureBiggerKeepsItsColoursAndItsOrder() {
        int[] src = {0xff000000, 0xff808080, 0xffffffff, 0xff404040};   // 2 x 2
        int[] dst = new int[8 * 8];
        Scale.up(src, 2, 2, dst, 8, 8, false);
        org.junit.jupiter.api.Assertions.assertEquals(0xff000000, dst[0], "the corner keeps its colour");
        org.junit.jupiter.api.Assertions.assertEquals(0xff808080, dst[7], "the other corner too");
        for (int x = 1; x < 8; x++) {
            org.junit.jupiter.api.Assertions.assertTrue((dst[x] & 255) >= (dst[x - 1] & 255), "smooth from dark to light");
        }
        int[] one = new int[16];
        java.util.Arrays.fill(one, 0xff336699);
        int[] big = new int[40 * 30];
        Scale.up(one, 4, 4, big, 40, 30, false);
        for (int c : big) {
            org.junit.jupiter.api.Assertions.assertEquals(0xff336699, c, "one colour stays one colour");
        }
        int[] glass = {0x00000000, 0x00000000, 0x00000000, 0x00000000};
        int[] under = new int[4 * 4];
        java.util.Arrays.fill(under, 0xff112233);
        Scale.up(glass, 2, 2, under, 4, 4, true);
        org.junit.jupiter.api.Assertions.assertEquals(0xff112233, under[5], "see-through leaves what is under it");
    }
}
