package View.board3d;

/**
 * The still part of the 3D table (bonus): the wooden table top and the board on it - a thick
 * slab with rounded corners and bevelled edges, raised squares with soft edges, castles with
 * a hollow bowl and four small dimples for the pieces, a raised rim around the squares and a
 * slightly raised centre.
 * <p>
 * Units: the board is 2 x 2 (from -1 to 1 in x and y), its top at z = 0, the table at
 * {@link #TABLE_Z}. A cell of the grid is {@code cell} units wide.
 */
public final class TableScene implements Shader.Sdf {

    public static final double SLAB = 0.07;
    public static final double TOP_Z = 0.007;
    public static final double TABLE_Z = -SLAB;
    /** Corner radius of the board seen from above. */
    public static final double CORNER = 0.055;
    static final double EDGE = 0.014;

    public static final int M_TABLE = 1;
    public static final int M_BOARD = 2;
    public static final int M_SIDE = 3;

    /** Size of the bowl in a castle, in cells (the castle is 6 cells wide). */
    static final double BOWL = 1.78;

    final int grid;
    final double cell;
    final double origin;
    final boolean[][] tiles;      // [row][column]
    final int[][] castles;        // {column, row} of each castle's top-left cell
    final int castleSize;
    final int[] centre;           // {column, row} of the centre's top-left cell
    final double[][] slots;       // centres of the castle places, in cells
    final int theme;

    private final double[] tableDark;
    private final double[] tableLight;
    private final double[] sideDark = {0.16, 0.07, 0.03};
    private final double[] sideLight = {0.36, 0.18, 0.08};

    /**
     * @param grid       number of cells across
     * @param cell       width of a cell (table units)
     * @param origin     x and y of the grid's top-left corner
     * @param tiles      true for cells that are squares of the route or the home paths
     * @param castles    top-left cell of each castle
     * @param castleSize castle width in cells
     * @param centre     top-left cell of the 3 x 3 centre
     * @param slots      centres of the four places in each castle, in cells
     * @param theme      0 wood, 1 forest, 2 beach, 3 jellyfish (the table's wood)
     */
    public TableScene(int grid, double cell, double origin, boolean[][] tiles, int[][] castles, int castleSize,
                      int[] centre, double[][] slots, int theme) {
        this.grid = grid;
        this.cell = cell;
        this.origin = origin;
        this.tiles = tiles;
        this.castles = castles;
        this.castleSize = castleSize;
        this.centre = centre;
        this.slots = slots;
        this.theme = theme;
        if (theme == 2) {
            tableDark = new double[] {0.55, 0.47, 0.33};
            tableLight = new double[] {0.78, 0.69, 0.52};
        } else if (theme == Backdrop.REEF) {
            tableDark = new double[] {0.012, 0.045, 0.062};
            tableLight = new double[] {0.035, 0.115, 0.14};
        } else if (theme == 1) {
            tableDark = new double[] {0.03, 0.022, 0.012};
            tableLight = new double[] {0.12, 0.08, 0.04};
        } else {
            tableDark = new double[] {0.028, 0.012, 0.006};
            tableLight = new double[] {0.13, 0.06, 0.025};
        }
    }

    /** @return height of the board's top above z = 0 at (x, y) */
    public double relief(double x, double y) {
        double gx = (x - origin) / cell, gy = (y - origin) / cell;
        double half = grid / 2.0;
        double dg = Shader.roundRect(gx - half, gy - half, half, half, 0);   // > 0 outside the squares
        if (dg > 0) {
            return Shader.smooth(0.02, 0.22, dg) * TOP_Z;                   // the raised rim
        }
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        if (ix < 0 || iy < 0 || ix >= grid || iy >= grid) {
            return 0;
        }
        for (int[] c : castles) {
            if (ix >= c[0] && ix < c[0] + castleSize && iy >= c[1] && iy < c[1] + castleSize) {
                double h2 = castleSize / 2.0;
                double lx = gx - (c[0] + h2), ly = gy - (c[1] + h2);
                double plate = Shader.roundRect(lx, ly, h2 - 0.14, h2 - 0.14, 0.55);
                double hp = 0.0032 * Shader.smooth(0, -0.12, plate);
                double r = Math.sqrt(lx * lx + ly * ly);
                double big = BOWL * castleSize / 6.0;
                double bowl = 0;
                if (r < big + 0.2) {
                    double t = Shader.clamp(r / big, 0, 1);
                    bowl = -0.020 * (1 - t * t) * Shader.smooth(big + 0.02, big - 0.12, r);
                    double lip = (r - big) / 0.07;
                    bowl += 0.0016 * Math.exp(-lip * lip);
                }
                double dim = 0;
                for (double[] s : slots) {
                    double dx = gx - s[0], dy = gy - s[1];
                    double d2 = dx * dx + dy * dy;
                    if (d2 < 0.25) {
                        double k = 1 - d2 / 0.25;
                        dim -= 0.006 * k * k;
                    }
                }
                return hp + bowl + dim;
            }
        }
        if (ix >= centre[0] && ix < centre[0] + 3 && iy >= centre[1] && iy < centre[1] + 3) {
            double c = Shader.roundRect(gx - centre[0] - 1.5, gy - centre[1] - 1.5, 1.47, 1.47, 0.05);
            return 0.0024 * Shader.smooth(0, -0.06, c);
        }
        if (tiles[iy][ix]) {
            double d = Shader.roundRect(gx - ix - 0.5, gy - iy - 0.5, 0.43, 0.43, 0.11);
            return 0.0038 * Shader.smooth(0, -0.085, d);
        }
        return 0;
    }

    /** @return how much of the plain bowl colour to use at (x, y): 1 inside a castle bowl */
    public double bowlAmount(double x, double y) {
        double gx = (x - origin) / cell, gy = (y - origin) / cell;
        for (int[] c : castles) {
            double h2 = castleSize / 2.0;
            double lx = gx - (c[0] + h2), ly = gy - (c[1] + h2);
            if (Math.abs(lx) < h2 && Math.abs(ly) < h2) {
                double big = BOWL * castleSize / 6.0;
                return Shader.smooth(big - 0.08, big - 0.23, Math.sqrt(lx * lx + ly * ly));
            }
        }
        return 0;
    }

    @Override
    public double map(double x, double y, double z, Shader.Hit hit) {
        // the table: a thick top with rounded corners
        double tq = Shader.roundRect(x, y, Bake.TABLE_TOP, Bake.TABLE_TOP, 0.12);
        double tz = Math.abs(z - (TABLE_Z - 0.2)) - 0.2;
        double best = Math.min(Math.max(tq, tz), 0) + Math.sqrt(Math.max(tq, 0) * Math.max(tq, 0) + Math.max(tz, 0) * Math.max(tz, 0));
        int mat = M_TABLE;
        double zc = (TOP_Z + TABLE_Z) * 0.5, hz = (TOP_Z - TABLE_Z) * 0.5;
        double d2 = Shader.roundRect(x, y, 1.0, 1.0, CORNER);
        double wx = d2 + EDGE, wy = Math.abs(z - zc) - hz + EDGE;
        double ox = Math.max(wx, 0), oy = Math.max(wy, 0);
        double slab = Math.min(Math.max(wx, wy), 0) + Math.sqrt(ox * ox + oy * oy) - EDGE;
        if (slab < 0.05 && d2 < 0) {
            double top = z > 0.03 ? z - 0.008 : (z - relief(x, y)) * 0.9;
            double b = Math.max(slab, top);
            if (b < best) {
                best = b;
                mat = (d2 < -EDGE + 0.002 && z > -0.03) ? M_BOARD : M_SIDE;
            }
        } else if (slab < best) {
            best = slab;
            mat = M_SIDE;
        }
        hit.d = best;
        hit.material = mat;
        hit.id = 0;
        return best;
    }

    private final ThreadLocal<double[]> woodTmp = ThreadLocal.withInitial(() -> new double[4]);

    @Override
    public void material(int material, int id, double x, double y, double z, Shader.Surface s) {
        double[] w = woodTmp.get();
        s.pool = 0.35 + 0.65 * Shader.smooth(3.6, 1.2, Math.sqrt((x + 0.1) * (x + 0.1) + (y - 0.2) * (y - 0.2)));
        if (material == M_TABLE) {
            Shader.wood(x, y, tableDark, tableLight, 1.0, w);
            s.r = w[0];
            s.g = w[1];
            s.b = w[2];
            s.rough = 0.42 + 0.2 * w[3];
            s.spec = 0.05;
            s.bumpX = (w[3] - 0.5) * 0.05;
        } else if (material == M_SIDE) {
            Shader.wood(z * 6.0 + 0.3, (x + y) * 2.0, sideDark, sideLight, 1.0, w);
            s.r = w[0];
            s.g = w[1];
            s.b = w[2];
            s.rough = 0.28;
            s.spec = 0.06;
        } else {
            s.r = 1;
            s.g = 1;
            s.b = 1;      // the board's colours come from the theme's picture later
            s.rough = 0.30;
            s.spec = 0.05;
        }
    }
}
