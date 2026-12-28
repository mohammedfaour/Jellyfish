package View.board3d;

import java.util.stream.IntStream;

/**
 * Lays a flat picture onto the screen as a plane seen by the camera (bonus): for every
 * screen pixel, the ray from the camera meets the plane, and the picture's colour there is
 * read (bilinear) and blended in. Used for the table top and the board.
 */
public final class Warp {

    private Warp() {
    }

    /**
     * @param dst     screen pixels (RGB), width x height of the camera
     * @param planeZ  height of the plane
     * @param tex     the picture (ARGB), texW x texH
     * @param minX    table x of the picture's left edge
     * @param minY    table y of the picture's top edge
     * @param size    width (= height) of the picture in table units
     * @param fog     fade into the dark room with distance
     * @param fogRgb  colour of the dark room
     */
    public static void plane(int[] dst, Camera3D cam, double planeZ, int[] tex, int texW, int texH,
                             double minX, double minY, double size, boolean fog, int fogRgb) {
        int w = cam.width;
        int[] range = rows(cam, planeZ, minX, minY, size);
        if (range == null) {
            return;
        }
        int fr = (fogRgb >> 16) & 255, fgc = (fogRgb >> 8) & 255, fb = fogRgb & 255;
        double f = cam.focal * cam.height / 2.0, cx = cam.width / 2.0, cy = cam.height / 2.0;
        double h = planeZ - cam.pz;
        double su = texW / size, sv = texH / size;
        IntStream.range(range[0], range[1]).parallel().forEach(y -> {
            double v = -(y + 0.5 - cy) / f;
            // the ray's direction is linear in x along a row: d = d0 + x * dd
            double u0 = (0.5 - cx) / f, du = 1 / f;
            double dx0 = cam.fx + cam.rx * u0 + cam.ux * v, ddx = cam.rx * du;
            double dy0 = cam.fy + cam.ry * u0 + cam.uy * v, ddy = cam.ry * du;
            double dz0 = cam.fz + cam.rz * u0 + cam.uz * v, ddz = cam.rz * du;
            int row = y * w;
            for (int x = 0; x < w; x++) {
                double dz = dz0 + ddz * x;
                if (dz * h <= 0) {
                    continue;                  // the plane is not in front of the camera here
                }
                double t = h / dz;
                double dxx = dx0 + ddx * x, dyy = dy0 + ddy * x;
                double tu = ((cam.px + dxx * t) - minX) * su - 0.5, tv = ((cam.py + dyy * t) - minY) * sv - 0.5;
                if (tu < -1 || tv < -1 || tu >= texW || tv >= texH) {
                    continue;
                }
                int c = sample(tex, texW, texH, tu, tv);
                int a = c >>> 24;
                if (a == 0) {
                    continue;
                }
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                if (fog) {
                    double dist = t * Math.sqrt(dxx * dxx + dyy * dyy + dz * dz);
                    if (dist > 4.0) {
                        double k = Shader.smooth(4.0, 8.0, dist);
                        r = (int) (r + (fr - r) * k);
                        g = (int) (g + (fgc - g) * k);
                        b = (int) (b + (fb - b) * k);
                    }
                }
                if (a < 255) {
                    int d = dst[row + x];
                    r = (r * a + ((d >> 16) & 255) * (255 - a)) / 255;
                    g = (g * a + ((d >> 8) & 255) * (255 - a)) / 255;
                    b = (b * a + (d & 255) * (255 - a)) / 255;
                }
                dst[row + x] = (r << 16) | (g << 8) | b;
            }
        });
    }

    /** Bilinear read with 8-bit weights; outside the picture counts as clear. */
    private static int sample(int[] tex, int w, int h, double u, double v) {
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

    private static int[] rows(Camera3D cam, double z, double minX, double minY, double size) {
        double[] p = new double[3];
        double top = 1e9, bottom = -1e9;
        boolean any = false;
        int n = 24;
        for (int i = 0; i <= n; i++) {
            for (int side = 0; side < 4; side++) {
                double t = (double) i / n;
                double x = side == 0 ? minX + t * size : side == 1 ? minX + size : side == 2 ? minX + (1 - t) * size : minX;
                double y = side == 0 ? minY : side == 1 ? minY + t * size : side == 2 ? minY + size : minY + (1 - t) * size;
                cam.project(x, y, z, p);
                if (p[2] <= 0.01) {
                    return new int[] {0, cam.height};   // part of it is behind the camera: all rows
                }
                top = Math.min(top, p[1]);
                bottom = Math.max(bottom, p[1]);
                any = true;
            }
        }
        if (!any) {
            return null;
        }
        int a = (int) Math.max(0, Math.floor(top) - 1), b = (int) Math.min(cam.height, Math.ceil(bottom) + 1);
        return a < b ? new int[] {a, b} : null;
    }

    private static int at(int[] tex, int w, int h, int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) {
            return 0;
        }
        return tex[y * w + x];
    }
}
