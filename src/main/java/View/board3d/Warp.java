package View.board3d;

import java.util.stream.IntStream;

/**
 * Lays a flat picture onto the screen as a plane seen by the camera (bonus): for every
 * screen pixel, the ray from the camera meets the plane, and the picture's colour there is
 * read and blended in. Far away one screen pixel covers many picture pixels, so the colour is
 * read from a smaller copy of the picture ({@link MipTexture}): lines stay smooth instead of
 * jagged and nothing shimmers while the camera turns.
 */
public final class Warp {

    private Warp() {
    }

    /**
     * @param dst    screen pixels (RGB), width x height of the camera
     * @param planeZ height of the plane
     * @param tex    the picture
     * @param minX   table x of the picture's left edge
     * @param minY   table y of the picture's top edge
     * @param size   width (= height) of the picture in table units
     * @param fog    fade into the dark room with distance
     * @param fogRgb colour of the dark room
     */
    public static void plane(int[] dst, Camera3D cam, double planeZ, MipTexture tex,
                             double minX, double minY, double size, boolean fog, int fogRgb) {
        plane(dst, cam, planeZ, tex, minX, minY, size, fog, fogRgb, false);
    }

    /** @param fast read one copy of the picture instead of blending two (while the camera moves) */
    public static void plane(int[] dst, Camera3D cam, double planeZ, MipTexture tex,
                             double minX, double minY, double size, boolean fog, int fogRgb, boolean fast) {
        int w = cam.width;
        int[] range = rows(cam, planeZ, minX, minY, size);
        if (range == null) {
            return;
        }
        int texW = tex.width(), texH = tex.height();
        int fr = (fogRgb >> 16) & 255, fgc = (fogRgb >> 8) & 255, fb = fogRgb & 255;
        double f = cam.focal * cam.height / 2.0, cx = cam.width / 2.0, cy = cam.height / 2.0;
        double h = planeZ - cam.pz;
        double su = texW / size, sv = texH / size;
        IntStream.range(range[0], range[1]).parallel().forEach(y -> {
            double v = -(y + 0.5 - cy) / f, v1 = -(y + 1.5 - cy) / f;
            double u0 = (0.5 - cx) / f, du = 1 / f;
            double dx0 = cam.fx + cam.rx * u0 + cam.ux * v, ddx = cam.rx * du;
            double dy0 = cam.fy + cam.ry * u0 + cam.uy * v, ddy = cam.ry * du;
            double dz0 = cam.fz + cam.rz * u0 + cam.uz * v, ddz = cam.rz * du;
            // the same for the next row, to know how much picture one pixel covers
            double ex0 = cam.fx + cam.rx * u0 + cam.ux * v1;
            double ey0 = cam.fy + cam.ry * u0 + cam.uy * v1;
            double ez0 = cam.fz + cam.rz * u0 + cam.uz * v1;
            int row = y * w;
            double prevU = Double.NaN, prevV = Double.NaN;
            for (int x = 0; x < w; x++) {
                double dz = dz0 + ddz * x;
                if (dz * h <= 0) {
                    prevU = Double.NaN;
                    continue;
                }
                double t = h / dz;
                double dxx = dx0 + ddx * x, dyy = dy0 + ddy * x;
                double tu = ((cam.px + dxx * t) - minX) * su - 0.5, tv = ((cam.py + dyy * t) - minY) * sv - 0.5;
                double nextU, nextV;
                if (Double.isNaN(prevU)) {
                    double dzn = dz + ddz, tn = h / dzn;
                    nextU = ((cam.px + (dxx + ddx) * tn) - minX) * su - 0.5;
                    nextV = ((cam.py + (dyy + ddy) * tn) - minY) * sv - 0.5;
                } else {
                    nextU = 2 * tu - prevU;
                    nextV = 2 * tv - prevV;
                }
                double ez = ez0 + ddz * x;
                double footY = 1e9;
                if (ez * h > 0) {
                    double te = h / ez;
                    double uu = ((cam.px + (ex0 + ddx * x) * te) - minX) * su - 0.5;
                    double vv = ((cam.py + (ey0 + ddy * x) * te) - minY) * sv - 0.5;
                    footY = Math.sqrt((uu - tu) * (uu - tu) + (vv - tv) * (vv - tv));
                }
                double foot = Math.max(Math.sqrt((nextU - tu) * (nextU - tu) + (nextV - tv) * (nextV - tv)), Math.min(footY, 1e6));
                prevU = tu;
                prevV = tv;
                if (tu < -2 || tv < -2 || tu >= texW + 1 || tv >= texH + 1) {
                    continue;
                }
                int c = fast ? tex.sampleFast(tu, tv, foot) : tex.sample(tu, tv, foot);
                int a = c >>> 24;
                if (a == 0) {
                    continue;
                }
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                if (fog) {
                    double dist = t * Math.sqrt(dxx * dxx + dyy * dyy + dz * dz);
                    if (dist > 4.0) {
                        double k = Shader.smooth(4.0, 9.0, dist);
                        r = (int) (r + (fr - r) * k);
                        g = (int) (g + (fgc - g) * k);
                        b = (int) (b + (fb - b) * k);
                    }
                }
                int outA = 255;
                if (a < 255) {
                    int d = dst[row + x];
                    int da = d >>> 24;
                    r = (r * a + ((d >> 16) & 255) * (255 - a)) / 255;
                    g = (g * a + ((d >> 8) & 255) * (255 - a)) / 255;
                    b = (b * a + (d & 255) * (255 - a)) / 255;
                    outA = a + da * (255 - a) / 255;   // for pictures with see-through parts
                }
                dst[row + x] = (outA << 24) | (r << 16) | (g << 8) | b;
            }
        });
    }

    private static int[] rows(Camera3D cam, double z, double minX, double minY, double size) {
        double[] p = new double[3];
        double top = 1e9, bottom = -1e9;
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
            }
        }
        int a = (int) Math.max(0, Math.floor(top) - 1), b = (int) Math.min(cam.height, Math.ceil(bottom) + 1);
        return a < b ? new int[] {a, b} : null;
    }
}
