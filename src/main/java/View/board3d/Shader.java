package View.board3d;

/**
 * The light of the 3D table (bonus): a warm lamp above the table with soft shadows, a cool
 * window light from the side, the room's light from above, reflections of the room in
 * glossy surfaces, and ambient occlusion in corners and gaps.
 * <p>
 * Everything works on a signed distance field ({@link Sdf}): a function that says how far a
 * point is from the nearest surface. Rays move forward by that distance until they touch a
 * surface ("ray marching"). The same code lights the table, the pieces and the dice, so they
 * all look like they stand in one room.
 * <p>
 * Colours are linear (not sRGB) until {@link #toSrgb} at the end.
 */
public final class Shader {

    /** Where the lamp hangs, in table units (the board is 2 x 2, centred at the origin). */
    public static final double[] LAMP = {-1.4, 1.9, 3.6};
    private static final double[] LAMP_COLOUR = {1.0 * 3.3, 0.86 * 3.3, 0.68 * 3.3};
    private static final double[] WINDOW = normalise(-0.9, -0.35, 0.45);

    private Shader() {
    }

    /** What a ray touched. */
    public static final class Hit {
        public double d;
        public int material;
        public int id;
    }

    /** A signed distance field with materials. */
    public interface Sdf {
        /**
         * @param hit gets the distance, the material and the object number
         * @return the distance from (x, y, z) to the nearest surface
         */
        double map(double x, double y, double z, Hit hit);

        /** @return the surface colour (linear RGB) and finish at a point of this material */
        void material(int material, int id, double x, double y, double z, Surface out);
    }

    /** The finish of a surface at one point. */
    public static final class Surface {
        public double r, g, b;
        public double rough = 0.5;
        public double spec = 0.04;
        public boolean metal;
        /** Multiplies the lamp: 1 under the lamp, less at the edge of its light. */
        public double pool = 1;
        /** Small change of the normal (wood fibres), added to x and y. */
        public double bumpX, bumpY;
    }

    static double[] normalise(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / l, y / l, z / l};
    }

    static double clamp(double x, double a, double b) {
        return x < a ? a : x > b ? b : x;
    }

    static double smooth(double a, double b, double x) {
        double t = clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Distance along the ray to the first surface, or -1 if nothing is hit before maxT. */
    public static double march(Sdf sdf, double ox, double oy, double oz, double dx, double dy, double dz,
                               double t0, double maxT, Hit hit) {
        double t = t0;
        for (int i = 0; i < 300 && t < maxT; i++) {
            double d = sdf.map(ox + dx * t, oy + dy * t, oz + dz * t, hit);
            if (d < 0.00012 * Math.max(t, 1)) {
                return t;
            }
            t += d * 0.9;
        }
        return -1;
    }

    /** Surface normal by four samples of the field (tetrahedron). */
    public static void normal(Sdf sdf, double x, double y, double z, double[] n, Hit tmp) {
        double e = 0.00035;
        double a = sdf.map(x + e, y - e, z - e, tmp);
        double b = sdf.map(x - e, y - e, z + e, tmp);
        double c = sdf.map(x - e, y + e, z - e, tmp);
        double d = sdf.map(x + e, y + e, z + e, tmp);
        double nx = a - b - c + d, ny = -a - b + c + d, nz = -a + b - c + d;
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        n[0] = nx / l;
        n[1] = ny / l;
        n[2] = nz / l;
    }

    /** 0 (in shadow) to 1 (lit), with soft edges. */
    public static double softShadow(Sdf sdf, double ox, double oy, double oz, double dx, double dy, double dz,
                                    double k, Hit tmp) {
        double res = 1, t = 0.006;
        for (int i = 0; i < 110 && t < 3.0; i++) {
            double h = sdf.map(ox + dx * t, oy + dy * t, oz + dz * t, tmp);
            if (h < 0.0002) {
                return 0;
            }
            res = Math.min(res, k * h / t);
            t += clamp(h, 0.002, 0.06);
        }
        return smooth(0, 1, clamp(res, 0, 1));
    }

    /** 1 = open, less in corners and gaps. */
    public static double occlusion(Sdf sdf, double x, double y, double z, double[] n, Hit tmp) {
        double occ = 0, sc = 1;
        for (int i = 1; i <= 6; i++) {
            double hr = 0.006 * i * i * 0.5 + 0.002;
            double d = sdf.map(x + n[0] * hr, y + n[1] * hr, z + n[2] * hr, tmp);
            occ += (hr - d) * sc;
            sc *= 0.78;
        }
        return clamp(1 - 9.0 * occ, 0, 1);
    }

    /** The room seen in a reflection: dark, a bright lamp above, a soft window to the left. */
    static void environment(double dx, double dy, double dz, double[] out) {
        double up = clamp(dz * 0.5 + 0.5, 0, 1);
        out[0] = 0.035 + (0.10 - 0.035) * up;
        out[1] = 0.03 + (0.09 - 0.03) * up;
        out[2] = 0.028 + (0.085 - 0.028) * up;
        double[] lamp = normalise(-0.35, 0.45, 0.82);
        double l = Math.pow(clamp(dx * lamp[0] + dy * lamp[1] + dz * lamp[2], 0, 1), 220);
        out[0] += 6.0 * l;
        out[1] += 5.2 * l;
        out[2] += 4.2 * l;
        double w = smooth(0.82, 0.95, dx * WINDOW[0] + dy * WINDOW[1] + dz * WINDOW[2]);
        out[0] += 0.55 * w;
        out[1] += 0.62 * w;
        out[2] += 0.75 * w;
    }

    /** Scratch space for one thread. */
    public static final class Work {
        final Hit hit = new Hit();
        final Hit tmp = new Hit();
        final double[] n = new double[3];
        final double[] env = new double[3];
        final Surface s = new Surface();

        double sRed() {
            return s.r;
        }

        double sGreen() {
            return s.g;
        }

        double sBlue() {
            return s.b;
        }
    }

    /**
     * The light that leaves a surface point towards the viewer, split in two parts so the
     * table can be lit once and coloured later: {@code diffuse} must still be multiplied by
     * the surface colour, {@code direct} is added as it is (reflections, highlights).
     *
     * @param lampFar true: the lamp is a far light in direction {@link #LAMP} (pieces drawn
     *                alone); false: the lamp is at {@link #LAMP} with a pool of light
     */
    public static void light(Sdf sdf, double px, double py, double pz, double vx, double vy, double vz,
                             int material, int id, boolean lampFar, boolean shadows, Work w,
                             double[] diffuse, double[] direct) {
        double[] n = w.n;
        normal(sdf, px, py, pz, n, w.tmp);
        Surface s = w.s;
        s.rough = 0.5;
        s.spec = 0.04;
        s.metal = false;
        s.pool = 1;
        s.bumpX = 0;
        s.bumpY = 0;
        sdf.material(material, id, px, py, pz, s);
        if (s.bumpX != 0 || s.bumpY != 0) {
            n[0] += s.bumpX;
            n[1] += s.bumpY;
            double l = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            n[0] /= l;
            n[1] /= l;
            n[2] /= l;
        }
        double occ = occlusion(sdf, px, py, pz, n, w.tmp);

        double lx, ly, lz;
        if (lampFar) {
            double[] d = normalise(LAMP[0], LAMP[1], LAMP[2]);
            lx = d[0];
            ly = d[1];
            lz = d[2];
        } else {
            lx = LAMP[0] - px;
            ly = LAMP[1] - py;
            lz = LAMP[2] - pz;
            double l = Math.sqrt(lx * lx + ly * ly + lz * lz);
            lx /= l;
            ly /= l;
            lz /= l;
        }
        double sh = shadows ? softShadow(sdf, px + n[0] * 0.0012, py + n[1] * 0.0012, pz + n[2] * 0.0012,
                lx, ly, lz, 14.0, w.tmp) : 1;
        double ndl = clamp(n[0] * lx + n[1] * ly + n[2] * lz, 0, 1);
        double hx = lx + vx, hy = ly + vy, hz = lz + vz;
        double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
        hx /= hl;
        hy /= hl;
        hz /= hl;
        double ndh = clamp(n[0] * hx + n[1] * hy + n[2] * hz, 0, 1);
        double ndv = clamp(n[0] * vx + n[1] * vy + n[2] * vz, 0.0001, 1);
        double a = s.rough * s.rough, a2 = a * a;
        double dn = ndh * ndh * (a2 - 1) + 1;
        double dd = a2 / (Math.PI * dn * dn);
        double kk = (s.rough + 1) * (s.rough + 1) / 8;
        double gs = ndl / (ndl * (1 - kk) + kk) * ndv / (ndv * (1 - kk) + kk);
        double f0r = s.metal ? s.r : s.spec, f0g = s.metal ? s.g : s.spec, f0b = s.metal ? s.b : s.spec;
        double fh = Math.pow(1 - clamp(hx * vx + hy * vy + hz * vz, 0, 1), 5);
        double fr = f0r + (1 - f0r) * fh, fg = f0g + (1 - f0g) * fh, fb = f0b + (1 - f0b) * fh;
        double specTerm = dd * gs / Math.max(4 * ndl * ndv, 0.001);
        double kd = s.metal ? 0 : 1;
        double lamp = ndl * sh * s.pool;

        double win = clamp(n[0] * WINDOW[0] + n[1] * WINDOW[1] + n[2] * WINDOW[2], 0, 1) * (0.4 + 0.6 * occ);
        double sky = (0.5 + 0.5 * n[2]) * occ;
        double bounce = (0.5 - 0.5 * n[2]) * occ;
        // diffuse light, to be multiplied by the surface colour
        diffuse[0] = kd * ((1 - fr) / Math.PI * LAMP_COLOUR[0] * lamp + 0.16 * win + 0.10 * sky + 0.05 * bounce);
        diffuse[1] = kd * ((1 - fg) / Math.PI * LAMP_COLOUR[1] * lamp + 0.19 * win + 0.095 * sky + 0.028 * bounce);
        diffuse[2] = kd * ((1 - fb) / Math.PI * LAMP_COLOUR[2] * lamp + 0.25 * win + 0.09 * sky + 0.014 * bounce);
        // highlights and reflections
        double rx = -vx - n[0] * 2 * (-vx * n[0] - vy * n[1] - vz * n[2]);
        double ry = -vy - n[1] * 2 * (-vx * n[0] - vy * n[1] - vz * n[2]);
        double rz = -vz - n[2] * 2 * (-vx * n[0] - vy * n[1] - vz * n[2]);
        environment(rx, ry, rz, w.env);
        double frs = Math.pow(1 - ndv, 5) * (1 - s.rough);
        double refl = occ * (1 - s.rough * 0.85);
        direct[0] = fr * specTerm * LAMP_COLOUR[0] * lamp + (f0r + (1 - f0r) * frs) * w.env[0] * refl;
        direct[1] = fg * specTerm * LAMP_COLOUR[1] * lamp + (f0g + (1 - f0g) * frs) * w.env[1] * refl;
        direct[2] = fb * specTerm * LAMP_COLOUR[2] * lamp + (f0b + (1 - f0b) * frs) * w.env[2] * refl;
        if (s.metal) {
            diffuse[0] = 0;
            diffuse[1] = 0;
            diffuse[2] = 0;
        }
        // keep the surface colour for callers that want the finished colour
        w.s.r = s.r;
        w.s.g = s.g;
        w.s.b = s.b;
    }

    /** Film-like tone curve (ACES) and gamma: linear light to an sRGB value 0..255. */
    public static int toSrgb(double x) {
        double y = (x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14);
        y = clamp(y, 0, 1);
        return (int) Math.round(Math.pow(y, 1 / 2.2) * 255);
    }

    /** sRGB 0..255 to linear 0..1. */
    public static double toLinear(int c) {
        return Math.pow(c / 255.0, 2.2);
    }

    // ---------- shared shapes ----------

    /** Distance to a rounded rectangle of half size bx, by and corner radius r (2D). */
    public static double roundRect(double px, double py, double bx, double by, double r) {
        double qx = Math.abs(px) - bx + r, qy = Math.abs(py) - by + r;
        double ox = Math.max(qx, 0), oy = Math.max(qy, 0);
        return Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0) - r;
    }

    /** A rounded box centred at the origin. */
    public static double roundBox(double px, double py, double pz, double bx, double by, double bz, double r) {
        double qx = Math.abs(px) - bx + r, qy = Math.abs(py) - by + r, qz = Math.abs(pz) - bz + r;
        double ox = Math.max(qx, 0), oy = Math.max(qy, 0), oz = Math.max(qz, 0);
        return Math.sqrt(ox * ox + oy * oy + oz * oz) + Math.min(Math.max(qx, Math.max(qy, qz)), 0) - r;
    }

    /** A vertical cylinder, centred, with rounded edges. */
    public static double cylinder(double px, double py, double pz, double r, double h, double rr) {
        double dx = Math.sqrt(px * px + py * py) - r + rr, dy = Math.abs(pz) - h + rr;
        double ox = Math.max(dx, 0), oy = Math.max(dy, 0);
        return Math.min(Math.max(dx, dy), 0) + Math.sqrt(ox * ox + oy * oy) - rr;
    }

    /** A cone with round ends along z from 0 (radius r1) to h (radius r2). */
    public static double roundCone(double px, double py, double pz, double r1, double r2, double h) {
        double qx = Math.sqrt(px * px + py * py), qy = pz;
        double b = (r1 - r2) / h, a = Math.sqrt(1 - b * b);
        double k = qx * (-b) + qy * a;
        if (k < 0) {
            return Math.sqrt(qx * qx + qy * qy) - r1;
        }
        if (k > a * h) {
            return Math.sqrt(qx * qx + (qy - h) * (qy - h)) - r2;
        }
        return qx * a + qy * b - r1;
    }

    /** Smooth minimum: joins two shapes with a soft fillet. */
    public static double smin(double a, double b, double k) {
        double h = clamp(0.5 + 0.5 * (b - a) / k, 0, 1);
        return b + (a - b) * h - k * h * (1 - h);
    }

    // ---------- noise for wood and felt ----------

    static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xffffff) / 16777215.0;
    }

    static double noise(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double a = lerp(lerp(hash(ix, iy, iz), hash(ix + 1, iy, iz), fx), lerp(hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz), fx), fy);
        double b = lerp(lerp(hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), fx),
                lerp(hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1), fx), fy);
        return lerp(a, b, fz);
    }

    static double fbm(double x, double y, double z) {
        double s = 0, a = 0.5;
        for (int i = 0; i < 5; i++) {
            s += a * noise(x, y, z);
            x *= 2.03;
            y *= 2.03;
            z *= 2.03;
            a *= 0.5;
        }
        return s;
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /**
     * Wood: planks along y with long fibres and soft growth rings.
     *
     * @param out gets the colour (linear) in 0..2 and the fibre value in 3
     */
    static void wood(double x, double y, double[] dark, double[] light, double scale, double[] out) {
        double plank = Math.floor((x + 20) / 0.38);
        double off = hash((int) plank, 7, 3) * 10;
        double warp = fbm(x * 2.0 + off, y * 0.35, plank) * 6.0;
        double rings = 0.5 + 0.5 * Math.sin(x * 38.0 * scale + warp + off);
        double fib = fbm(x * 260.0 * scale + off, y * 6.0, plank * 3.0);
        double tone = hash((int) plank, 1, 1);
        double t = clamp(0.30 + 0.22 * rings + 0.55 * (fib - 0.5) + 0.25 * (tone - 0.5), 0, 1);
        double m = ((x + 20) % 0.38 + 0.38) % 0.38;
        double gap = smooth(0, 0.004, m) * smooth(0.38, 0.376, m);
        double k = 0.25 + 0.75 * gap;
        out[0] = lerp(dark[0], light[0], t) * k;
        out[1] = lerp(dark[1], light[1], t) * k;
        out[2] = lerp(dark[2], light[2], t) * k;
        out[3] = fib;
    }
}
