package View.board3d;

import java.util.Arrays;

/**
 * A solid figure put together from simple painted shapes, like a wooden toy (bonus, FR-T-03
 * proposed). In the numbers of its parts x is to the side, y is to the front and z is up; the
 * front is turned to the camera, so a face is seen from every side of the table.
 */
final class Figure implements Shader.Sdf {

    /** The material number of every part; the part itself says how it is painted. */
    static final int M_PART = 20;

    private final double sin, cos;
    private Part[] parts = new Part[0];

    /** @param theta the angle of the camera the front is turned to, in degrees, see {@link Camera3D} */
    Figure(double theta) {
        this.sin = Math.sin(Math.toRadians(theta));
        this.cos = Math.cos(Math.toRadians(theta));
    }

    /** Adds a part; a part may stick into other parts. */
    void add(Part part, ToyPaint paint) {
        part.paint = paint;
        parts = Arrays.copyOf(parts, parts.length + 1);
        parts[parts.length - 1] = part;
    }

    @Override
    public double map(double wx, double wy, double z, Shader.Hit hit) {
        double x = wx * cos + wy * sin, y = wy * cos - wx * sin;
        double d = 1e9;
        int id = 0;
        for (int i = 0; i < parts.length; i++) {
            Part p = parts[i];
            double px = x - p.x, py = y - p.y, pz = z - p.z;
            double far = d + p.reach;
            if (far > 0 && px * px + py * py + pz * pz >= far * far) {
                continue;                 // not even the ball around it is nearer
            }
            double near = p.distance(px, py, pz);
            if (near < d) {
                d = near;
                id = i;
            }
        }
        hit.d = d;
        hit.material = M_PART;
        hit.id = id;
        return d;
    }

    @Override
    public void material(int material, int id, double wx, double wy, double z, Shader.Surface s) {
        parts[id].paint.at(wx * cos + wy * sin, z).coat(s);
    }

    // ------------------------------------------------------------------ the shapes

    /** A solid shape with a ball around it, which says quickly that a point is far away. */
    abstract static class Part {
        final double x, y, z;
        final double reach;
        ToyPaint paint;

        Part(double x, double y, double z, double reach) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.reach = reach;
        }

        /** @return the distance from a point (from the part's middle) to the surface */
        abstract double distance(double px, double py, double pz);
    }

    /** An ellipsoid. */
    static final class Egg extends Part {
        private final double rx, ry, rz;

        Egg(double x, double y, double z, double rx, double ry, double rz) {
            super(x, y, z, Math.max(rx, Math.max(ry, rz)));
            this.rx = rx;
            this.ry = ry;
            this.rz = rz;
        }

        @Override
        double distance(double px, double py, double pz) {
            return PieceScenes.ellipsoid(px, py, pz, rx, ry, rz);
        }
    }

    /** A flat round disc. */
    static final class Disc extends Part {
        private final double r, h, edge;

        Disc(double x, double y, double z, double r, double h, double edge) {
            super(x, y, z, PieceScenes.len(r, h));
            this.r = r;
            this.h = h;
            this.edge = edge;
        }

        @Override
        double distance(double px, double py, double pz) {
            return Shader.cylinder(px, py, pz, r, h, edge);
        }
    }

    /** A box with round edges. */
    static final class Box extends Part {
        private final double hx, hy, hz, edge;

        Box(double x, double y, double z, double hx, double hy, double hz, double edge) {
            super(x, y, z, Math.sqrt(hx * hx + hy * hy + hz * hz));
            this.hx = hx;
            this.hy = hy;
            this.hz = hz;
            this.edge = edge;
        }

        @Override
        double distance(double px, double py, double pz) {
            return Shader.roundBox(px, py, pz, hx, hy, hz, edge);
        }
    }

    /** A flat ring. */
    static final class Ring extends Part {
        private final double r, thick;

        Ring(double x, double y, double z, double r, double thick) {
            super(x, y, z, r + thick);
            this.r = r;
            this.thick = thick;
        }

        @Override
        double distance(double px, double py, double pz) {
            return PieceScenes.len(PieceScenes.len(px, py) - r, pz) - thick;
        }
    }

    /** A rod with round ends between two points; the ends can have different sizes, like a cone. */
    static final class Rod extends Part {
        private final double bx, by, bz, length2, r1, r2, k;

        Rod(double ax, double ay, double az, double bx, double by, double bz, double r1, double r2) {
            super((ax + bx) / 2, (ay + by) / 2, (az + bz) / 2,
                    Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az)) / 2 + Math.max(r1, r2));
            this.bx = bx - ax;
            this.by = by - ay;
            this.bz = bz - az;
            this.length2 = this.bx * this.bx + this.by * this.by + this.bz * this.bz;
            this.r1 = r1;
            this.r2 = r2;
            // a cone's side is steep: without this the ray could jump through it
            this.k = 1 / Math.sqrt(1 + (r1 - r2) * (r1 - r2) / length2);
        }

        @Override
        double distance(double px, double py, double pz) {
            double h = Shader.clamp((px * bx + py * by + pz * bz) / length2 + 0.5, 0, 1);
            double dx = px - bx * (h - 0.5), dy = py - by * (h - 0.5), dz = pz - bz * (h - 0.5);
            return (Math.sqrt(dx * dx + dy * dy + dz * dz) - Shader.lerp(r1, r2, h)) * k;
        }
    }
}
