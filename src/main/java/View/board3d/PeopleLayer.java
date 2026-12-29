package View.board3d;

import java.util.stream.IntStream;

/**
 * Draws the people at the table, as seen from one side, into a see-through picture (bonus):
 * their colours where they are, and the soft shadows of their arms and hands on the table
 * around them. It is drawn once for each side the camera stops at, then laid over the table.
 */
public final class PeopleLayer {

    private PeopleLayer() {
    }

    /**
     * @param people the people, with the table top (for their shadows)
     * @param cam    the camera, at the size of the picture to make
     * @return ARGB, cam.width x cam.height
     */
    public static int[] render(People people, Camera3D cam, double[][] seats) {
        int w = cam.width, h = cam.height;
        int[] out = new int[w * h];
        double f = cam.focal * h / 2.0, cx = w / 2.0, cy = h / 2.0;
        double[] toCamera = cam.towardsCamera();
        IntStream.range(0, h).parallel().forEach(y -> {
            Shader.Work work = new Shader.Work();
            Shader.Hit hit = new Shader.Hit();
            double[] diffuse = new double[3], direct = new double[3], n = new double[3];
            for (int x = 0; x < w; x++) {
                double u = (x + 0.5 - cx) / f, v = -(y + 0.5 - cy) / f;
                double dx = cam.fx + cam.rx * u + cam.ux * v, dy = cam.fy + cam.ry * u + cam.uy * v, dz = cam.fz + cam.rz * u + cam.uz * v;
                double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= l;
                dy /= l;
                dz /= l;
                double t = 0.3, closest = 1e9, tc = t;
                int closestMat = 0;
                boolean found = false;
                for (int k = 0; k < 260 && t < 16; k++) {
                    double d = people.map(cam.px + dx * t, cam.py + dy * t, cam.pz + dz * t, hit);
                    if (hit.material != People.M_TABLE && d < closest) {
                        closest = d;
                        tc = t;
                        closestMat = hit.material;
                    }
                    if (d < 0.0004 * Math.max(t, 1)) {
                        found = true;
                        break;
                    }
                    t += d * 0.9;
                }
                double pixel = t / f;
                if (found && hit.material == People.M_TABLE) {
                    // the table: only the people's shadow, and only near a seat
                    double px = cam.px + dx * t, py = cam.py + dy * t, pz = cam.pz + dz * t;
                    // only the shadow right around the person (their hands and arms), never on the board
                    double reach = 0;
                    for (double[] s : seats) {
                        reach = Math.max(reach, Shader.smooth(2.05, 1.55, Math.hypot(px - s[0], py - s[1])));
                    }
                    reach *= Shader.smooth(0.0, 0.25, Shader.roundRect(px, py, 1.0, 1.0, TableScene.CORNER));
                    if (reach <= 0) {
                        continue;
                    }
                    double lx = Shader.LAMP[0] - px, ly = Shader.LAMP[1] - py, lz = Shader.LAMP[2] - pz;
                    double ll = Math.sqrt(lx * lx + ly * ly + lz * lz);
                    double sh = Shader.softShadow(people, px, py, pz + 0.002, lx / ll, ly / ll, lz / ll, 10, hit);
                    n[0] = 0;
                    n[1] = 0;
                    n[2] = 1;
                    double occ = Shader.occlusion(people, px, py, pz, n, hit);
                    double dark = Math.min(1, (1 - sh) * 0.45 + (1 - occ) * 0.6) * reach;
                    if (dark > 0.01) {
                        out[y * w + x] = ((int) (dark * 255) << 24);
                    }
                    continue;
                }
                double alpha = found ? 1 : Shader.clamp(0.5 - closest / pixel, 0, 1);
                if (alpha <= 0 || (!found && closestMat == 0)) {
                    continue;
                }
                if (!found) {
                    t = tc;
                }
                double px = cam.px + dx * t, py = cam.py + dy * t, pz = cam.pz + dz * t;
                people.map(px, py, pz, hit);
                if (hit.material == People.M_TABLE) {
                    continue;
                }
                Shader.light(people, px, py, pz, toCamera[0], toCamera[1], toCamera[2], hit.material, hit.id, false, true,
                        work, diffuse, direct);
                double r = work.sRed() * diffuse[0] + direct[0];
                double g = work.sGreen() * diffuse[1] + direct[1];
                double b = work.sBlue() * diffuse[2] + direct[2];
                out[y * w + x] = ((int) Math.round(alpha * 255) << 24) | (Shader.toSrgb(r) << 16) | (Shader.toSrgb(g) << 8)
                        | Shader.toSrgb(b);
            }
        });
        return out;
    }

    /** A soft blur (three box passes) for the depth of field of the people behind the board. */
    public static void blur(int[] argb, int w, int h, int radius) {
        if (radius <= 0) {
            return;
        }
        int[] tmp = new int[argb.length];
        for (int pass = 0; pass < 2; pass++) {
            boxPass(argb, tmp, w, h, radius, true);
            boxPass(tmp, argb, w, h, radius, false);
        }
    }

    private static void boxPass(int[] src, int[] dst, int w, int h, int r, boolean horizontal) {
        int lines = horizontal ? h : w, len = horizontal ? w : h;
        IntStream.range(0, lines).parallel().forEach(line -> {
            long sa = 0, sr = 0, sg = 0, sb = 0;
            int count = 0;
            for (int i = -r; i <= r; i++) {
                int k = Math.max(0, Math.min(len - 1, i));
                int c = src[horizontal ? line * w + k : k * w + line];
                int a = c >>> 24;
                sa += a;
                sr += ((c >> 16) & 255) * a;
                sg += ((c >> 8) & 255) * a;
                sb += (c & 255) * a;
                count++;
            }
            for (int i = 0; i < len; i++) {
                int idx = horizontal ? line * w + i : i * w + line;
                int a = (int) (sa / count);
                dst[idx] = sa == 0 ? 0 : (a << 24) | ((int) (sr / sa) << 16) | ((int) (sg / sa) << 8) | (int) (sb / sa);
                int out = Math.max(0, Math.min(len - 1, i - r)), in = Math.max(0, Math.min(len - 1, i + r + 1));
                int co = src[horizontal ? line * w + out : out * w + line], ci = src[horizontal ? line * w + in : in * w + line];
                int ao = co >>> 24, ai = ci >>> 24;
                sa += ai - ao;
                sr += ((ci >> 16) & 255) * ai - ((co >> 16) & 255) * ao;
                sg += ((ci >> 8) & 255) * ai - ((co >> 8) & 255) * ao;
                sb += (ci & 255) * ai - (co & 255) * ao;
            }
        });
    }
}
