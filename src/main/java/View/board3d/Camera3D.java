package View.board3d;

/**
 * A camera that circles the table (bonus). {@code theta} is the side it looks from: 0 from
 * Red's side (+y), 90 from Green's (-x), 180 from Yellow's, 270 from Blue's. The camera
 * looks down at the board at {@code elevation} degrees.
 */
public final class Camera3D {

    public final double theta;
    public final double elevation;
    public final double distance;
    /** Focal length in units of half the screen height. */
    public final double focal;
    public final int width;
    public final int height;

    public final double px, py, pz;   // position
    public final double fx, fy, fz;   // forward
    public final double rx, ry, rz;   // right
    public final double ux, uy, uz;   // up
    private final double fpx;         // focal length in pixels
    private final double cx, cy;      // screen centre

    /** Where the dice may land, seen from the player's side (x to the right, y towards the player). */
    /** How high above the board the camera aims: higher shows more of the place behind the table. */
    public static final double LOOK_Z = 0.32;

    public static final double[][] DICE_TRAY = {{-0.15, 1.22}, {0.75, 1.36}};

    public Camera3D(double theta, double elevation, double distance, double focal, int width, int height) {
        this.theta = theta;
        this.elevation = elevation;
        this.distance = distance;
        this.focal = focal;
        this.width = width;
        this.height = height;
        double th = Math.toRadians(theta), el = Math.toRadians(elevation);
        double dx = -Math.sin(th), dy = Math.cos(th);
        px = dx * distance * Math.cos(el);
        py = dy * distance * Math.cos(el);
        pz = distance * Math.sin(el);
        double tx = -dx * 0.05, ty = -dy * 0.05, tz = LOOK_Z;
        double ffx = tx - px, ffy = ty - py, ffz = tz - pz;
        double l = Math.sqrt(ffx * ffx + ffy * ffy + ffz * ffz);
        fx = ffx / l;
        fy = ffy / l;
        fz = ffz / l;
        // right = up x forward
        double rrx = -fy, rry = fx, rrz = 0;
        l = Math.sqrt(rrx * rrx + rry * rry);
        rx = rrx / l;
        ry = rry / l;
        rz = rrz;
        // up = forward x right
        ux = fy * rz - fz * ry;
        uy = fz * rx - fx * rz;
        uz = fx * ry - fy * rx;
        fpx = focal * height / 2.0;
        cx = width / 2.0;
        cy = height / 2.0;
    }

    /** A camera that shows the whole board with a small margin on a screen of this size. */
    public static Camera3D fitting(double theta, double elevation, double focal, int width, int height) {
        double lo = 1.5, hi = 12;
        for (int i = 0; i < 30; i++) {
            double mid = (lo + hi) / 2;
            if (fits(new Camera3D(0, elevation, mid, focal, width, height))) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return new Camera3D(theta, elevation, hi, focal, width, height);
    }

    private static boolean fits(Camera3D c) {
        double[] p = new double[3];
        double mx = c.width * 0.025, my = c.height * 0.03;
        for (double x : new double[] {-1.0, 1.0}) {
            for (double y : new double[] {-1.0, 1.0}) {
                for (double z : new double[] {TableScene.TOP_Z, TableScene.TABLE_Z}) {
                    c.project(x, y, z, p);
                    if (p[0] < mx || p[0] > c.width - mx || p[1] < my || p[1] > c.height - my) {
                        return false;
                    }
                }
            }
        }
        // the dice tray in front of the player must be on the screen too
        for (double[] t : DICE_TRAY) {
            c.project(t[0], t[1], TableScene.TABLE_Z + 0.12, p);
            if (p[0] < mx || p[0] > c.width - mx || p[1] < my || p[1] > c.height - my * 3) {
                return false;
            }
        }
        return true;
    }

    /** A camera like this one but looking from another side. */
    public Camera3D turned(double newTheta) {
        return new Camera3D(newTheta, elevation, distance, focal, width, height);
    }

    /** @param out screen x, screen y and depth of the point */
    public void project(double x, double y, double z, double[] out) {
        double dx = x - px, dy = y - py, dz = z - pz;
        double depth = dx * fx + dy * fy + dz * fz;
        out[0] = cx + fpx * (dx * rx + dy * ry + dz * rz) / depth;
        out[1] = cy - fpx * (dx * ux + dy * uy + dz * uz) / depth;
        out[2] = depth;
    }

    /** @return pixels per table unit at this depth */
    public double scaleAt(double depth) {
        return fpx / depth;
    }

    /**
     * Finds where the ray through a screen point meets the plane z = planeZ.
     *
     * @param out gets x and y on the table
     * @return false if the ray does not meet the plane in front of the camera
     */
    public boolean onPlane(double sx, double sy, double planeZ, double[] out) {
        double u = (sx - cx) / fpx, v = -(sy - cy) / fpx;
        double dx = fx + rx * u + ux * v, dy = fy + ry * u + uy * v, dz = fz + rz * u + uz * v;
        if (Math.abs(dz) < 1e-9) {
            return false;
        }
        double t = (planeZ - pz) / dz;
        if (t <= 0) {
            return false;
        }
        out[0] = px + dx * t;
        out[1] = py + dy * t;
        out[2] = t * Math.sqrt(dx * dx + dy * dy + dz * dz);
        return true;
    }

    /** @return the direction from the scene towards the camera (unit), for lighting */
    public double[] towardsCamera() {
        return new double[] {-fx, -fy, -fz};
    }

    double[] right() {
        return new double[] {rx, ry, rz};
    }

    double[] up() {
        return new double[] {ux, uy, uz};
    }

    double[] forward() {
        return new double[] {fx, fy, fz};
    }
}
