package View.board3d;

/**
 * A picture kept at several sizes, each half the one before (a "mipmap"), so a far part of
 * the table can be read from a smaller copy (bonus). Without it, far squares shimmer and
 * their lines look jagged, because one screen pixel would cover many picture pixels but read
 * only one of them.
 */
public final class MipTexture {

    final int[][] levels;
    final int[] widths;
    final int[] heights;

    /** @param argb the full-size picture, width x height */
    public MipTexture(int[] argb, int width, int height) {
        int n = 1;
        for (int w = width, h = height; w > 8 && h > 8; w /= 2, h /= 2) {
            n++;
        }
        levels = new int[n][];
        widths = new int[n];
        heights = new int[n];
        levels[0] = argb;
        widths[0] = width;
        heights[0] = height;
        for (int i = 1; i < n; i++) {
            int pw = widths[i - 1], ph = heights[i - 1];
            int w = Math.max(1, pw / 2), h = Math.max(1, ph / 2);
            int[] prev = levels[i - 1], next = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int a = prev[(2 * y) * pw + 2 * x], b = prev[(2 * y) * pw + Math.min(pw - 1, 2 * x + 1)];
                    int c = prev[Math.min(ph - 1, 2 * y + 1) * pw + 2 * x];
                    int d = prev[Math.min(ph - 1, 2 * y + 1) * pw + Math.min(pw - 1, 2 * x + 1)];
                    next[y * w + x] = average(a, b, c, d);
                }
            }
            levels[i] = next;
            widths[i] = w;
            heights[i] = h;
        }
    }

    /** Average of four colours, weighted by their opacity so clear pixels do not darken edges. */
    private static int average(int a, int b, int c, int d) {
        int aa = a >>> 24, ab = b >>> 24, ac = c >>> 24, ad = d >>> 24;
        int sum = aa + ab + ac + ad;
        if (sum == 0) {
            return 0;
        }
        int r = (((a >> 16) & 255) * aa + ((b >> 16) & 255) * ab + ((c >> 16) & 255) * ac + ((d >> 16) & 255) * ad) / sum;
        int g = (((a >> 8) & 255) * aa + ((b >> 8) & 255) * ab + ((c >> 8) & 255) * ac + ((d >> 8) & 255) * ad) / sum;
        int bl = ((a & 255) * aa + (b & 255) * ab + (c & 255) * ac + (d & 255) * ad) / sum;
        return ((sum / 4) << 24) | (r << 16) | (g << 8) | bl;
    }

    public int width() {
        return widths[0];
    }

    public int height() {
        return heights[0];
    }

    /**
     * Reads the picture at (u, v) in full-size pixels, from the copies that fit a screen pixel
     * covering {@code footprint} full-size pixels (blending the two nearest sizes).
     */
    int sample(double u, double v, double footprint) {
        if (footprint <= 1.0) {
            return bilinear(0, u, v);
        }
        double level = Math.log(footprint) / Math.log(2);
        int l0 = (int) Math.floor(level);
        if (l0 >= levels.length - 1) {
            return bilinear(levels.length - 1, u / (1 << (levels.length - 1)), v / (1 << (levels.length - 1)));
        }
        double f = level - l0;
        int c0 = bilinear(l0, scaled(u, l0), scaled(v, l0));
        int c1 = bilinear(l0 + 1, scaled(u, l0 + 1), scaled(v, l0 + 1));
        return mix(c0, c1, (int) (f * 256));
    }

    /** Like {@link #sample} but from the single nearest copy (faster, for frames in motion). */
    int sampleFast(double u, double v, double footprint) {
        if (footprint <= 1.4) {
            return bilinear(0, u, v);
        }
        int l = (int) Math.min(levels.length - 1, Math.round(Math.log(footprint) / Math.log(2)));
        return bilinear(l, scaled(u, l), scaled(v, l));
    }

    private static double scaled(double u, int level) {
        return (u + 0.5) / (1 << level) - 0.5;
    }

    private static int mix(int a, int b, int f) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = (a >>> shift) & 255, y = (b >>> shift) & 255;
            out |= ((x * (256 - f) + y * f) >> 8) << shift;
        }
        return out;
    }

    private int bilinear(int level, double u, double v) {
        int[] tex = levels[level];
        int w = widths[level], h = heights[level];
        int x0 = (int) Math.floor(u), y0 = (int) Math.floor(v);
        int fx = (int) ((u - x0) * 256), fy = (int) ((v - y0) * 256);
        int c00, c10, c01, c11;
        if (x0 >= 0 && y0 >= 0 && x0 + 1 < w && y0 + 1 < h) {
            int i = y0 * w + x0;
            c00 = tex[i];
            c10 = tex[i + 1];
            c01 = tex[i + w];
            c11 = tex[i + w + 1];
        } else {
            c00 = at(tex, w, h, x0, y0);
            c10 = at(tex, w, h, x0 + 1, y0);
            c01 = at(tex, w, h, x0, y0 + 1);
            c11 = at(tex, w, h, x0 + 1, y0 + 1);
        }
        if (c00 == c10 && c00 == c01 && c00 == c11) {
            return c00;
        }
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = ((c00 >>> shift) & 255) * (256 - fx) + ((c10 >>> shift) & 255) * fx;
            int b = ((c01 >>> shift) & 255) * (256 - fx) + ((c11 >>> shift) & 255) * fx;
            out |= (((a * (256 - fy) + b * fy) >> 16) & 255) << shift;
        }
        return out;
    }

    private static int at(int[] tex, int w, int h, int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) {
            return 0;
        }
        return tex[y * w + x];
    }
}
