package View.board3d;

/**
 * The moving things of the 3D table (bonus): a playing piece (with the theme's hat once it
 * has finished) and a die with rounded edges and hollow pips. Each is built around the origin so
 * it can be drawn once and placed anywhere.
 */
public final class PieceScenes {

    public static final int M_PIECE = 4;
    public static final int M_DIE = 5;
    public static final int M_PIP = 6;
    public static final int M_FEZ = 7;
    public static final int M_BAND = 8;
    public static final int M_TASSEL = 9;

    /** Half the width of a die. */
    public static final double DIE_HALF = 0.056;

    private PieceScenes() {
    }

    /** Hats of a finished piece. */
    public static final int NO_HAT = 0;
    public static final int TURBAN = 1;
    public static final int KASA = 2;
    public static final int SUN_HAT = 3;
    public static final int M_CLOTH = 10;
    public static final int M_GOLD = 11;
    public static final int M_GEM = 12;
    public static final int M_STRAW = 13;
    public static final int M_RIBBON = 14;

    /**
     * A turned wooden piece, lacquered, in one colour. A finished piece wears the theme's hat:
     * a turban in the piece's colour with gold (the wooden house), a straw cone with a band in
     * its colour (the forest), or a round sun hat with a ribbon and a gold medal (the beach).
     */
    public static final class Piece implements Shader.Sdf {
        private final double r, g, b;
        private final int hat;

        public Piece(double r, double g, double b, int hat) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.hat = hat;
        }

        @Override
        public double map(double x, double y, double z, Shader.Hit hit) {
            double base = Shader.cylinder(x, y, z - 0.008, 0.050, 0.008, 0.0045);
            double ring = Shader.cylinder(x, y, z - 0.019, 0.040, 0.004, 0.0035);
            double body = Shader.roundCone(x, y, z - 0.018, 0.034, 0.012, 0.084);
            double collar = Shader.cylinder(x, y, z - 0.104, 0.024, 0.0045, 0.004);
            double head = Math.sqrt(x * x + y * y + (z - 0.135) * (z - 0.135)) - 0.030;
            double d = Shader.smin(base, ring, 0.006);
            d = Shader.smin(d, body, 0.010);
            d = Shader.smin(d, collar, 0.006);
            d = Shader.smin(d, head, 0.008);
            int mat = M_PIECE;
            if (hat == TURBAN) {
                double k = 1.18;
                double fx = x / k, fy = y / k, fz = (z - 0.146) / k;
                double rxy = Math.sqrt(fx * fx + fy * fy), ang = Math.atan2(fy, fx);
                double t1 = len(rxy - 0.026, fz + 0.002 * Math.sin(ang)) - 0.0115;
                double t2 = len(rxy - 0.021, fz - 0.012 - 0.003 * Math.sin(ang + 1.5)) - 0.0105;
                double dome = ellipsoid(fx, fy + 0.002, fz - 0.016, 0.025, 0.025, 0.017);
                double cloth = Shader.smin(Shader.smin(t1, t2, 0.004), dome, 0.005)
                        + 0.0007 * Math.sin(ang * 9 + fz * 400);
                double band = len(rxy - 0.029, fz + 0.003) - 0.0052;
                double brooch = Math.sqrt(fx * fx + (fy - 0.031) * (fy - 0.031) + (fz - 0.007) * (fz - 0.007)) - 0.0088;
                double gem = Math.sqrt(fx * fx + (fy - 0.033) * (fy - 0.033) + (fz - 0.007) * (fz - 0.007)) - 0.0062;
                double plume = capsule(fx, fy, fz, 0, 0.026, 0.012, 0.003, 0.02, 0.048, 0.0022);
                double tip = ellipsoid(fx - 0.004, fy - 0.019, fz - 0.052, 0.004, 0.003, 0.009);
                cloth *= k;
                double gold = Math.min(Math.min(band, brooch), Math.min(plume, tip)) * k;
                gem *= k;
                if (cloth < d) {
                    d = cloth;
                    mat = M_CLOTH;
                }
                if (gold < d) {
                    d = gold;
                    mat = M_GOLD;
                }
                if (gem < d) {
                    d = gem;
                    mat = M_GEM;
                }
            } else if (hat == KASA) {
                double fz = z - 0.157, rxy = Math.sqrt(x * x + y * y);
                double h = 0.03, rad = 0.056;
                double cone = Math.max((rxy / rad) * h + fz - h, -(fz + 0.002)) * 0.85 - 0.001;
                double knob = Math.sqrt(x * x + y * y + (fz - h - 0.002) * (fz - h - 0.002)) - 0.0045;
                if (cone < d) {
                    d = cone;
                    mat = Math.abs(fz - 0.006) < 0.0028 ? M_RIBBON : M_STRAW;
                }
                if (knob < d) {
                    d = knob;
                    mat = M_RIBBON;
                }
            } else if (hat == SUN_HAT) {
                double fz = z - 0.155, rxy = Math.sqrt(x * x + y * y);
                double crown = Math.max(ellipsoid(x, y, fz - 0.012, 0.027, 0.027, 0.021), -fz + 0.001);
                double droop = 0.004 * Shader.smooth(0.03, 0.06, rxy);
                double brim = Math.max(Math.abs(fz + droop) - 0.0018, rxy - 0.058) - 0.0006;
                double medal = Math.max(Math.sqrt(x * x + (fz - 0.006) * (fz - 0.006)) - 0.0065, Math.abs(y - 0.029) - 0.0015);
                double hatd = Math.min(crown, brim);
                if (hatd < d) {
                    d = hatd;
                    mat = (crown <= brim && Math.abs(fz - 0.006) < 0.0042) ? M_RIBBON : M_STRAW;
                }
                if (medal < d) {
                    d = medal;
                    mat = M_GOLD;
                }
            }
            hit.d = d;
            hit.material = mat;
            hit.id = 0;
            return d;
        }

        @Override
        public void material(int material, int id, double x, double y, double z, Shader.Surface s) {
            if (material == M_CLOTH) {
                double st = 0.5 + 0.5 * Math.sin(z * 2600 + Math.atan2(y, x) * 3);
                double k = 1.15 - 0.25 * st;
                s.r = r * k;
                s.g = g * k;
                s.b = b * k;
                s.rough = 0.65;
                s.spec = 0.03;
            } else if (material == M_GOLD) {
                s.r = 1.0;
                s.g = 0.74;
                s.b = 0.3;
                s.rough = 0.2;
                s.metal = true;
            } else if (material == M_GEM) {
                s.r = 0.6;
                s.g = 0.02;
                s.b = 0.05;
                s.rough = 0.05;
                s.spec = 0.08;
            } else if (material == M_STRAW) {
                double rr = Math.sqrt(x * x + y * y), a = Math.atan2(y, x);
                double weave = 0.5 + 0.5 * Math.sin(rr * 1400) * Math.sin(a * 60);
                s.r = Shader.lerp(0.62, 0.85, weave);
                s.g = Shader.lerp(0.47, 0.70, weave);
                s.b = Shader.lerp(0.22, 0.40, weave);
                s.rough = 0.7;
                s.spec = 0.03;
            } else if (material == M_RIBBON) {
                s.r = r * 1.1;
                s.g = g * 1.1;
                s.b = b * 1.1;
                s.rough = 0.4;
                s.spec = 0.05;
            } else {
                s.r = r;
                s.g = g;
                s.b = b;
                s.rough = 0.16;
                s.spec = 0.06;
            }
        }
    }

    static double len(double a, double b) {
        return Math.sqrt(a * a + b * b);
    }

    /** An ellipsoid with radii rx, ry, rz around the origin (close to a true distance). */
    static double ellipsoid(double x, double y, double z, double rx, double ry, double rz) {
        double k0 = Math.sqrt((x / rx) * (x / rx) + (y / ry) * (y / ry) + (z / rz) * (z / rz));
        double k1 = Math.sqrt((x / (rx * rx)) * (x / (rx * rx)) + (y / (ry * ry)) * (y / (ry * ry)) + (z / (rz * rz)) * (z / (rz * rz)));
        return k1 == 0 ? -Math.min(rx, Math.min(ry, rz)) : k0 * (k0 - 1) / k1;
    }

    static double capsule(double x, double y, double z, double ax, double ay, double az,
                          double bx, double by, double bz, double rad) {
        double pax = x - ax, pay = y - ay, paz = z - az;
        double bax = bx - ax, bay = by - ay, baz = bz - az;
        double h = Shader.clamp((pax * bax + pay * bay + paz * baz) / (bax * bax + bay * bay + baz * baz), 0, 1);
        double dx = pax - bax * h, dy = pay - bay * h, dz = paz - baz * h;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) - rad;
    }

    /** Pip places on a face, for 1 to 6. */
    private static final double[][][] PIPS = {
        {},
        {{0, 0}},
        {{-1, -1}, {1, 1}},
        {{-1, -1}, {0, 0}, {1, 1}},
        {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}},
        {{-1, -1}, {1, -1}, {0, 0}, {-1, 1}, {1, 1}},
        {{-1, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {1, 1}}};

    /**
     * A die with rounded edges and hollow pips. {@code rot} turns the die (a 3 x 3 matrix by
     * rows, die to table); {@code faces} gives the number on +x, -x, +y, -y, +z, -z.
     */
    public static final class Die implements Shader.Sdf {
        private final double[] rot;
        private final int[] faces;
        private final boolean gold;

        public Die(double[] rot, int[] faces, boolean gold) {
            this.rot = rot.clone();
            this.faces = faces.clone();
            this.gold = gold;
        }

        @Override
        public double map(double x, double y, double z, Shader.Hit hit) {
            // into the die's own axes (inverse = transpose)
            double qx = rot[0] * x + rot[3] * y + rot[6] * z;
            double qy = rot[1] * x + rot[4] * y + rot[7] * z;
            double qz = rot[2] * x + rot[5] * y + rot[8] * z;
            double s = DIE_HALF;
            double d = Shader.roundBox(qx, qy, qz, s, s, s, 0.014);
            hit.material = M_DIE;
            hit.id = 0;
            if (d < 0.01) {
                double pip = 1e9;
                for (int f = 0; f < 6; f++) {
                    int axis = f / 2;
                    double sg = (f % 2 == 1) ? -1 : 1;
                    double[][] places = PIPS[faces[f]];
                    for (double[] p : places) {
                        double a = p[0] * 0.026, b = p[1] * 0.026;
                        double cx, cy, cz;
                        if (axis == 0) {
                            cx = sg * (s + 0.006);
                            cy = a;
                            cz = b;
                        } else if (axis == 1) {
                            cx = a;
                            cy = sg * (s + 0.006);
                            cz = b;
                        } else {
                            cx = a;
                            cy = b;
                            cz = sg * (s + 0.006);
                        }
                        double dx = qx - cx, dy = qy - cy, dz = qz - cz;
                        pip = Math.min(pip, Math.sqrt(dx * dx + dy * dy + dz * dz) - 0.0125);
                    }
                }
                if (-pip > d) {
                    d = -pip;
                    hit.material = M_PIP;
                }
            }
            hit.d = d;
            return d;
        }

        @Override
        public void material(int material, int id, double x, double y, double z, Shader.Surface s) {
            if (material == M_PIP) {
                s.r = gold ? 0.12 : 0.015;
                s.g = gold ? 0.03 : 0.012;
                s.b = gold ? 0.02 : 0.01;
                s.rough = 0.5;
                s.spec = 0.03;
            } else if (gold) {
                s.r = 0.95;
                s.g = 0.66;
                s.b = 0.22;
                s.rough = 0.28;
                s.metal = true;
            } else {
                s.r = 0.86;
                s.g = 0.82;
                s.b = 0.74;
                s.rough = 0.22;
                s.spec = 0.05;
            }
        }
    }
}
