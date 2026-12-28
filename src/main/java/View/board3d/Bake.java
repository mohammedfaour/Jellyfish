package View.board3d;

import java.util.stream.IntStream;

/**
 * Light worked out once and kept as pictures (bonus), so the table can be shown many times a
 * second: the board's light seen from above, split into light to be coloured by the board's
 * picture and light added as it is; and the finished table top around the board.
 */
public final class Bake {

    private Bake() {
    }

    /** The board's light, {@code size} x {@code size} texels over x, y from -1 to 1. */
    public static final class BoardLight {
        public final int size;
        final float[] diffuse;     // rgb per texel, multiplied by the board picture
        final float[] direct;      // rgb per texel, added
        final float[] alpha;       // 0 outside the board's rounded outline
        final float[] bowl;        // 1 inside a castle bowl (plain colour there)
        final int[] finished;      // the bevel's final colour (ARGB), 0 where the picture is used

        BoardLight(int size) {
            this.size = size;
            diffuse = new float[size * size * 3];
            direct = new float[size * size * 3];
            alpha = new float[size * size];
            bowl = new float[size * size];
            finished = new int[size * size];
        }
    }

    /** Lights the board from above. Takes a few seconds; call it away from the screen's thread. */
    public static BoardLight board(TableScene scene, int size) {
        BoardLight out = new BoardLight(size);
        double texel = 2.0 / size;
        double[] view = Shader.normalise(0, 0.35, 1);
        IntStream.range(0, size).parallel().forEach(j -> {
            Shader.Work work = new Shader.Work();
            Shader.Hit hit = new Shader.Hit();
            double[] diffuse = new double[3], direct = new double[3];
            for (int i = 0; i < size; i++) {
                int k = j * size + i;
                double x = -1 + (i + 0.5) * texel, y = -1 + (j + 0.5) * texel;
                double d2 = Shader.roundRect(x, y, 1, 1, TableScene.CORNER);
                double a = Shader.clamp(0.5 - d2 / texel, 0, 1);
                if (a <= 0) {
                    continue;
                }
                double t = Shader.march(scene, x, y, 0.05, 0, 0, -1, 0, 0.2, hit);
                if (t < 0) {
                    continue;
                }
                double z = 0.05 - t;
                scene.map(x, y, z, hit);
                int mat = hit.material;
                Shader.light(scene, x, y, z, view[0], view[1], view[2], mat, 0, false, true, work, diffuse, direct);
                out.alpha[k] = (float) a;
                if (mat == TableScene.M_BOARD) {
                    out.diffuse[k * 3] = (float) diffuse[0];
                    out.diffuse[k * 3 + 1] = (float) diffuse[1];
                    out.diffuse[k * 3 + 2] = (float) diffuse[2];
                    out.direct[k * 3] = (float) direct[0];
                    out.direct[k * 3 + 1] = (float) direct[1];
                    out.direct[k * 3 + 2] = (float) direct[2];
                    out.bowl[k] = (float) scene.bowlAmount(x, y);
                } else {
                    double cr = work.sRed() * diffuse[0] + direct[0];
                    double cg = work.sGreen() * diffuse[1] + direct[1];
                    double cb = work.sBlue() * diffuse[2] + direct[2];
                    out.finished[k] = 0xff000000 | (Shader.toSrgb(cr) << 16) | (Shader.toSrgb(cg) << 8) | Shader.toSrgb(cb);
                }
            }
        });
        return out;
    }

    /**
     * Colours the lit board with the theme's picture of the board.
     *
     * @param picture ARGB, the same size as the light; the board's look in the theme
     * @param bowlRgb linear colour of the inside of the castle bowls
     * @return ARGB, ready to be placed on the table
     */
    public static int[] colour(BoardLight light, int[] picture, double[] bowlRgb) {
        int n = light.size * light.size;
        int[] out = new int[n];
        IntStream.range(0, light.size).parallel().forEach(j -> {
            for (int i = 0; i < light.size; i++) {
                int k = j * light.size + i;
                float a = light.alpha[k];
                if (a <= 0) {
                    continue;
                }
                int ia = Math.round(a * 255);
                if (light.finished[k] != 0) {
                    out[k] = (ia << 24) | (light.finished[k] & 0xffffff);
                    continue;
                }
                int p = picture[k];
                double r = Shader.toLinear((p >> 16) & 255), g = Shader.toLinear((p >> 8) & 255), b = Shader.toLinear(p & 255);
                double bw = light.bowl[k];
                if (bw > 0) {
                    double fl = 0.92 + 0.16 * Shader.fbm(i * 0.37, j * 0.37, 1);
                    r += (bowlRgb[0] * fl - r) * bw;
                    g += (bowlRgb[1] * fl - g) * bw;
                    b += (bowlRgb[2] * fl - b) * bw;
                }
                double cr = r * light.diffuse[k * 3] + light.direct[k * 3];
                double cg = g * light.diffuse[k * 3 + 1] + light.direct[k * 3 + 1];
                double cb = b * light.diffuse[k * 3 + 2] + light.direct[k * 3 + 2];
                out[k] = (ia << 24) | (Shader.toSrgb(cr) << 16) | (Shader.toSrgb(cg) << 8) | Shader.toSrgb(cb);
            }
        });
        return out;
    }

    /** Half the width of the table picture, in table units. */
    public static final double TABLE_HALF = 6.0;

    /** The table top around the board, lit, with the board's shadow (ARGB, size x size). */
    public static int[] table(TableScene scene, int size) {
        int[] out = new int[size * size];
        double texel = 2 * TABLE_HALF / size;
        IntStream.range(0, size).parallel().forEach(j -> {
            Shader.Work work = new Shader.Work();
            double[] diffuse = new double[3], direct = new double[3];
            for (int i = 0; i < size; i++) {
                double x = -TABLE_HALF + (i + 0.5) * texel, y = -TABLE_HALF + (j + 0.5) * texel;
                double z = TableScene.TABLE_Z;
                // the view direction changes little; use one from above and in front
                Shader.light(scene, x, y, z + 0.00001, 0, 0.5, 0.866, TableScene.M_TABLE, 0, false, true,
                        work, diffuse, direct);
                double cr = work.sRed() * diffuse[0] + direct[0];
                double cg = work.sGreen() * diffuse[1] + direct[1];
                double cb = work.sBlue() * diffuse[2] + direct[2];
                out[j * size + i] = 0xff000000 | (Shader.toSrgb(cr) << 16) | (Shader.toSrgb(cg) << 8) | Shader.toSrgb(cb);
            }
        });
        return out;
    }
}
