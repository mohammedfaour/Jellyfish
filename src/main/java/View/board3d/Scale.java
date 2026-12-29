package View.board3d;

import java.util.stream.IntStream;

/**
 * Makes a small picture bigger, smoothly, straight in the pixel arrays (bonus). It is much
 * faster than letting Java2D scale an image, and it uses every processor core, so the
 * pictures drawn at fewer pixels while the camera moves cost little to show.
 */
public final class Scale {

    private Scale() {
    }

    /**
     * Fills {@code dst} (dw x dh) with {@code src} (sw x sh) made bigger with bilinear smoothing.
     *
     * @param over true: {@code src} has see-through parts (alpha) and is laid over what
     *             {@code dst} already shows; false: it replaces it (opaque)
     */
    public static void up(int[] src, int sw, int sh, int[] dst, int dw, int dh, boolean over) {
        if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) {
            return;
        }
        if (!over) {
            upOpaque(src, sw, sh, dst, dw, dh);
            return;
        }
        // where each screen column falls in the small picture, in 1/256 steps
        int[] x0 = new int[dw];
        int[] fx = new int[dw];
        for (int x = 0; x < dw; x++) {
            double u = (x + 0.5) * sw / dw - 0.5;
            u = Math.max(0, Math.min(sw - 1.0, u));
            x0[x] = (int) u;
            fx[x] = (int) ((u - x0[x]) * 256);
        }
        IntStream.range(0, dh).parallel().forEach(y -> {
            double v = (y + 0.5) * sh / dh - 0.5;
            v = Math.max(0, Math.min(sh - 1.0, v));
            int y0 = (int) v;
            int fy = (int) ((v - y0) * 256);
            int y1 = Math.min(sh - 1, y0 + 1);
            int rowA = y0 * sw, rowB = y1 * sw, out = y * dw;
            for (int x = 0; x < dw; x++) {
                int xa = x0[x], xb = Math.min(sw - 1, xa + 1), f = fx[x];
                int c00 = src[rowA + xa], c10 = src[rowA + xb], c01 = src[rowB + xa], c11 = src[rowB + xb];
                if (over && (c00 | c10 | c01 | c11) >>> 24 == 0) {
                    continue;     // nothing of the picture here
                }
                int c = over ? mix(c00, c10, c01, c11, f, fy) : mixRgb(c00, c10, c01, c11, f, fy);
                if (over) {
                    int a = c >>> 24;
                    if (a < 255) {
                        int d = dst[out + x];
                        int r = (((c >> 16) & 255) * a + ((d >> 16) & 255) * (255 - a)) / 255;
                        int g = (((c >> 8) & 255) * a + ((d >> 8) & 255) * (255 - a)) / 255;
                        int b = ((c & 255) * a + (d & 255) * (255 - a)) / 255;
                        c = 0xff000000 | (r << 16) | (g << 8) | b;
                    }
                }
                dst[out + x] = c | 0xff000000;
            }
        });
    }

    /**
     * Opaque pictures: each row of the small picture is stretched across once and kept, so
     * the screen rows that fall between the same two rows only blend those two.
     */
    private static void upOpaque(int[] src, int sw, int sh, int[] dst, int dw, int dh) {
        int[] x0 = new int[dw];
        int[] fx = new int[dw];
        for (int x = 0; x < dw; x++) {
            double u = Math.max(0, Math.min(sw - 1.0, (x + 0.5) * sw / dw - 0.5));
            x0[x] = (int) u;
            fx[x] = (int) ((u - x0[x]) * 256);
        }
        int band = 24;
        IntStream.range(0, (dh + band - 1) / band).parallel().forEach(b -> {
            int[] rowA = new int[dw];
            int[] rowB = new int[dw];
            int haveA = -1, haveB = -1;
            for (int y = b * band, end = Math.min(dh, y + band); y < end; y++) {
                double v = Math.max(0, Math.min(sh - 1.0, (y + 0.5) * sh / dh - 0.5));
                int y0 = (int) v, y1 = Math.min(sh - 1, y0 + 1);
                int fy = (int) ((v - y0) * 256);
                if (haveA != y0) {
                    if (haveB == y0) {          // the lower row of before is the upper row now
                        int[] t = rowA;
                        rowA = rowB;
                        rowB = t;
                        haveA = y0;
                        haveB = -1;
                    } else {
                        stretch(src, y0 * sw, sw, x0, fx, rowA);
                        haveA = y0;
                    }
                }
                if (haveB != y1) {
                    stretch(src, y1 * sw, sw, x0, fx, rowB);
                    haveB = y1;
                }
                int out = y * dw;
                if (fy == 0) {
                    for (int x = 0; x < dw; x++) {
                        dst[out + x] = rowA[x];
                    }
                } else {
                    for (int x = 0; x < dw; x++) {
                        dst[out + x] = lerp(rowA[x], rowB[x], fy);
                    }
                }
            }
        });
    }

    private static void stretch(int[] src, int start, int sw, int[] x0, int[] fx, int[] out) {
        for (int x = 0; x < out.length; x++) {
            int xa = x0[x];
            int xb = xa + 1 < sw ? xa + 1 : xa;
            out[x] = lerp(src[start + xa], src[start + xb], fx[x]);
        }
    }

    /** Blends two opaque colours, f/256 of the way from a to b (red and blue together, then green). */
    private static int lerp(int a, int b, int f) {
        int g = 256 - f;
        int rb = (((a & 0xff00ff) * g + (b & 0xff00ff) * f) >>> 8) & 0xff00ff;
        int gg = (((a & 0xff00) * g + (b & 0xff00) * f) >>> 8) & 0xff00;
        return 0xff000000 | rb | gg;
    }

    /** The same for opaque pixels: red and blue, then green, two channels at a time. */
    private static int mixRgb(int c00, int c10, int c01, int c11, int fx, int fy) {
        int rbTop = lerp2(c00 & 0xff00ff, c10 & 0xff00ff, fx);
        int rbBottom = lerp2(c01 & 0xff00ff, c11 & 0xff00ff, fx);
        int gTop = lerp2((c00 >> 8) & 0xff, (c10 >> 8) & 0xff, fx);
        int gBottom = lerp2((c01 >> 8) & 0xff, (c11 >> 8) & 0xff, fx);
        return (lerp2(rbTop, rbBottom, fy) & 0xff00ff) | ((lerp2(gTop, gBottom, fy) & 0xff) << 8);
    }

    /** a + (b - a) * f / 256 for two 8-bit channels packed 16 bits apart (each stays under 256). */
    private static int lerp2(int a, int b, int f) {
        int lo = ((a & 0xff) * (256 - f) + (b & 0xff) * f) >> 8;
        int hi = (((a >> 16) & 0xff) * (256 - f) + ((b >> 16) & 0xff) * f) >> 8;
        return lo | (hi << 16);
    }

    private static int mix(int c00, int c10, int c01, int c11, int fx, int fy) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = ((c00 >>> shift) & 255) * (256 - fx) + ((c10 >>> shift) & 255) * fx;
            int b = ((c01 >>> shift) & 255) * (256 - fx) + ((c11 >>> shift) & 255) * fx;
            out |= (((a * (256 - fy) + b * fy) >> 16) & 255) << shift;
        }
        return out;
    }
}
