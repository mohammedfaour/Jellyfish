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
     * Colours the lit board with the theme's picture of the board. The picture can be larger
     * than the light (the light changes slowly, the picture has fine lines and letters), so
     * the light is read between its texels.
     *
     * @param picture ARGB, size x size; the board's look in the theme
     * @param bowlRgb linear colour of the inside of the castle bowls
     * @return ARGB, size x size, ready to be placed on the table
     */
    public static int[] colour(BoardLight light, int[] picture, int size, double[] bowlRgb) {
        int[] out = new int[size * size];
        int ls = light.size;
        double scale = (double) ls / size;
        IntStream.range(0, size).parallel().forEach(j -> {
            for (int i = 0; i < size; i++) {
                double lu = (i + 0.5) * scale - 0.5, lv = (j + 0.5) * scale - 0.5;
                int x0 = (int) Math.floor(lu), y0 = (int) Math.floor(lv);
                double fx = lu - x0, fy = lv - y0;
                int xa = Math.max(0, Math.min(ls - 1, x0)), xb = Math.max(0, Math.min(ls - 1, x0 + 1));
                int ya = Math.max(0, Math.min(ls - 1, y0)), yb = Math.max(0, Math.min(ls - 1, y0 + 1));
                int k00 = ya * ls + xa, k10 = ya * ls + xb, k01 = yb * ls + xa, k11 = yb * ls + xb;
                double w00 = (1 - fx) * (1 - fy), w10 = fx * (1 - fy), w01 = (1 - fx) * fy, w11 = fx * fy;
                // the outline: the light's coverage, sharpened to this picture's size
                double a = light.alpha[k00] * w00 + light.alpha[k10] * w10 + light.alpha[k01] * w01 + light.alpha[k11] * w11;
                double x = -1 + (i + 0.5) * 2.0 / size, y = -1 + (j + 0.5) * 2.0 / size;
                double d2 = Shader.roundRect(x, y, 1, 1, TableScene.CORNER);
                a = Math.min(a > 0 ? 1 : 0, Shader.clamp(0.5 - d2 / (2.0 / size), 0, 1));
                if (a <= 0) {
                    continue;
                }
                int ia = (int) Math.round(a * 255);
                int fin = nearestFinished(light, k00, k10, k01, k11, fx, fy);
                if (fin != 0) {
                    out[j * size + i] = (ia << 24) | (fin & 0xffffff);
                    continue;
                }
                int p = picture[j * size + i];
                double r = Shader.toLinear((p >> 16) & 255), g = Shader.toLinear((p >> 8) & 255), b = Shader.toLinear(p & 255);
                double bw = light.bowl[k00] * w00 + light.bowl[k10] * w10 + light.bowl[k01] * w01 + light.bowl[k11] * w11;
                if (bw > 0) {
                    double fl = 0.92 + 0.16 * Shader.fbm(i * 0.37 * scale, j * 0.37 * scale, 1);
                    r += (bowlRgb[0] * fl - r) * bw;
                    g += (bowlRgb[1] * fl - g) * bw;
                    b += (bowlRgb[2] * fl - b) * bw;
                }
                double[] dif = new double[3], dir = new double[3];
                for (int c = 0; c < 3; c++) {
                    dif[c] = light.diffuse[k00 * 3 + c] * w00 + light.diffuse[k10 * 3 + c] * w10
                            + light.diffuse[k01 * 3 + c] * w01 + light.diffuse[k11 * 3 + c] * w11;
                    dir[c] = light.direct[k00 * 3 + c] * w00 + light.direct[k10 * 3 + c] * w10
                            + light.direct[k01 * 3 + c] * w01 + light.direct[k11 * 3 + c] * w11;
                }
                double cr = r * dif[0] + dir[0], cg = g * dif[1] + dir[1], cb = b * dif[2] + dir[2];
                out[j * size + i] = (ia << 24) | (Shader.toSrgb(cr) << 16) | (Shader.toSrgb(cg) << 8) | Shader.toSrgb(cb);
            }
        });
        return out;
    }

    /** The bevel's colour if this point is on the bevel (the nearest light texel says so), else 0. */
    private static int nearestFinished(BoardLight light, int k00, int k10, int k01, int k11, double fx, double fy) {
        int k = fx < 0.5 ? (fy < 0.5 ? k00 : k01) : (fy < 0.5 ? k10 : k11);
        return light.finished[k];
    }

    /** Half the width of the table top, in table units; the table picture covers a bit more. */
    public static final double TABLE_TOP = 3.1;
    /** Half the width of the table picture, in table units. */
    public static final double TABLE_HALF = 3.2;

    /**
     * The table top, lit, with the board's shadow (ARGB, size x size; clear outside the table).
     * The light changes slowly and is worked out on a coarse grid; the wood's grain is drawn at
     * full size.
     */
    public static int[] table(TableScene scene, int size) {
        int ls = 320;
        float[] dif = new float[ls * ls * 3], dir = new float[ls * ls * 3];
        double lt = 2 * TABLE_HALF / ls;
        IntStream.range(0, ls).parallel().forEach(j -> {
            Shader.Work work = new Shader.Work();
            double[] diffuse = new double[3], direct = new double[3];
            for (int i = 0; i < ls; i++) {
                double x = -TABLE_HALF + (i + 0.5) * lt, y = -TABLE_HALF + (j + 0.5) * lt;
                Shader.light(scene, x, y, TableScene.TABLE_Z + 0.00001, 0, 0.5, 0.866, TableScene.M_TABLE, 0, false, true,
                        work, diffuse, direct);
                int k = (j * ls + i) * 3;
                for (int c = 0; c < 3; c++) {
                    dif[k + c] = (float) diffuse[c];
                    dir[k + c] = (float) direct[c];
                }
            }
        });
        int[] out = new int[size * size];
        double texel = 2 * TABLE_HALF / size;
        IntStream.range(0, size).parallel().forEach(j -> {
            double[] wood = new double[4];
            Shader.Surface s = new Shader.Surface();
            for (int i = 0; i < size; i++) {
                double x = -TABLE_HALF + (i + 0.5) * texel, y = -TABLE_HALF + (j + 0.5) * texel;
                double edge = Shader.roundRect(x, y, TABLE_TOP, TABLE_TOP, 0.12);
                double a = Shader.clamp(0.5 - edge / texel, 0, 1);
                if (a <= 0) {
                    continue;
                }
                scene.material(TableScene.M_TABLE, 0, x, y, TableScene.TABLE_Z, s);
                double lu = (x + TABLE_HALF) / lt - 0.5, lv = (y + TABLE_HALF) / lt - 0.5;
                int x0 = (int) Math.floor(lu), y0 = (int) Math.floor(lv);
                double fx = lu - x0, fy = lv - y0;
                int xa = Math.max(0, Math.min(ls - 1, x0)), xb = Math.max(0, Math.min(ls - 1, x0 + 1));
                int ya = Math.max(0, Math.min(ls - 1, y0)), yb = Math.max(0, Math.min(ls - 1, y0 + 1));
                double[] col = {s.r, s.g, s.b};
                int rgb = 0;
                for (int c = 0; c < 3; c++) {
                    double d = dif[(ya * ls + xa) * 3 + c] * (1 - fx) * (1 - fy) + dif[(ya * ls + xb) * 3 + c] * fx * (1 - fy)
                            + dif[(yb * ls + xa) * 3 + c] * (1 - fx) * fy + dif[(yb * ls + xb) * 3 + c] * fx * fy;
                    double e = dir[(ya * ls + xa) * 3 + c] * (1 - fx) * (1 - fy) + dir[(ya * ls + xb) * 3 + c] * fx * (1 - fy)
                            + dir[(yb * ls + xa) * 3 + c] * (1 - fx) * fy + dir[(yb * ls + xb) * 3 + c] * fx * fy;
                    // a darker, worn line along the edge of the table
                    double rim = 1 - 0.35 * Shader.smooth(-0.06, 0, edge);
                    rgb = (rgb << 8) | Shader.toSrgb((col[c] * d + e) * rim);
                }
                out[j * size + i] = ((int) Math.round(a * 255) << 24) | rgb;
            }
        });
        return out;
    }
}
