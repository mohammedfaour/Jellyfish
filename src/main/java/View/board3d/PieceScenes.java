package View.board3d;

/**
 * The moving things of the 3D table (bonus): a playing piece (with a tarboosh once it has
 * finished) and a die with rounded edges and hollow pips. Each is built around the origin so
 * it can be drawn once and placed anywhere.
 */
public final class PieceScenes {

    public static final int M_PIECE = 4;
    public static final int M_DIE = 5;
    public static final int M_PIP = 6;
    public static final int M_FEZ = 7;
    public static final int M_BAND = 8;
    public static final int M_TASSEL = 9;

    /** Height of a piece with its tarboosh, in table units at an Easy board's cell size. */
    public static final double PIECE_HEIGHT = 0.19;
    /** Half the width of a die. */
    public static final double DIE_HALF = 0.056;

    private PieceScenes() {
    }

    /** A turned wooden piece, lacquered, in one colour. */
    public static final class Piece implements Shader.Sdf {
        private final double r, g, b;
        private final boolean fez;

        /**
         * @param r   colour (linear)
         * @param g   colour (linear)
         * @param b   colour (linear)
         * @param fez true: the piece has finished and wears a tarboosh
         */
        public Piece(double r, double g, double b, boolean fez) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.fez = fez;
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
            if (fez) {
                double fz = z - 0.150;
                double rr = 0.0275 - fz * 0.12;
                double side = Math.sqrt(x * x + y * y) - rr;
                double cap = Math.max(side, Math.max(-fz, fz - 0.036)) - 0.0015;
                if (cap < d) {
                    d = cap;
                    mat = fz < 0.0105 ? M_BAND : M_FEZ;
                }
                double tassel = capsule(x, y, fz, 0, 0, 0.037, 0.024, 0, 0.018, 0.0022);
                double end = capsule(x, y, fz, 0.024, 0, 0.018, 0.026, 0, 0.004, 0.0034);
                double t = Math.min(tassel, end);
                if (t < d) {
                    d = t;
                    mat = M_TASSEL;
                }
            }
            hit.d = d;
            hit.material = mat;
            hit.id = 0;
            return d;
        }

        @Override
        public void material(int material, int id, double x, double y, double z, Shader.Surface s) {
            if (material == M_FEZ) {
                double fl = Shader.fbm(x * 900, y * 900, z * 900);
                s.r = 0.25 * (0.85 + 0.3 * fl);
                s.g = 0.02 * (0.85 + 0.3 * fl);
                s.b = 0.03 * (0.85 + 0.3 * fl);
                s.rough = 0.75;
                s.spec = 0.02;
            } else if (material == M_BAND) {
                s.r = 1.0;
                s.g = 0.72;
                s.b = 0.28;
                s.rough = 0.22;
                s.metal = true;
            } else if (material == M_TASSEL) {
                s.r = 0.02;
                s.g = 0.018;
                s.b = 0.016;
                s.rough = 0.8;
            } else {
                s.r = r;
                s.g = g;
                s.b = b;
                s.rough = 0.16;
                s.spec = 0.06;
            }
        }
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
