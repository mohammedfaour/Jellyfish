package View.board3d;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sea around the 3D table in the Jellyfish theme (bonus, FR-UI-09). */
class ReefTest {

    @Test
    void theReefGoesAllTheWayRoundAndIsBlue() {
        int[] pixels = Backdrop.make(Backdrop.REEF).pixels;
        int row = (int) Backdrop.rowOf(4.6) * Backdrop.W;
        for (int x = 0; x < Backdrop.W; x += 64) {
            int c = pixels[row + x];
            assertTrue((c & 255) > 60 && (c & 255) > (c >> 16 & 255), "column " + x);
        }
    }
}
