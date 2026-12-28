package View.board3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A die thrown onto the table (bonus): it flies, falls, bounces lower each time, slides,
 * rolls onto its nearest face and stops with the rolled number on top. The motion is worked
 * out in advance, 60 steps a second, so it can be shown at any speed.
 */
public final class DieThrow {

    public static final int FPS = 60;
    private static final double GRAVITY = -34.0;

    /** Where the die is and how it is turned (3 x 3 by rows), at each step. */
    public final List<double[]> positions = new ArrayList<>();
    public final List<double[]> rotations = new ArrayList<>();
    /** Numbers on +x, -x, +y, -y, +z, -z (opposite faces add up to 7). */
    public final int[] faces;

    /**
     * @param start   where the die leaves the hand
     * @param velocity its speed (table units per second)
     * @param spin    its spin (radians per second around x, y, z)
     * @param value   the number that must end on top
     * @param seconds how long to work out
     */
    public DieThrow(double[] start, double[] velocity, double[] spin, int value, double seconds, long seed) {
        Random random = new Random(seed);
        double[] p = start.clone(), v = velocity.clone(), w = spin.clone();
        double[] rot = axisRotation(new double[] {random.nextGaussian(), random.nextGaussian(), random.nextGaussian()},
                random.nextDouble() * 6);
        double floor = TableScene.TABLE_Z + PieceScenes.DIE_HALF;
        int sub = 4;
        double dt = 1.0 / (FPS * sub);
        double settle = 0;
        int steps = (int) (seconds * FPS * sub);
        for (int k = 0; k < steps; k++) {
            v[2] += GRAVITY * dt;
            p[0] += v[0] * dt;
            p[1] += v[1] * dt;
            p[2] += v[2] * dt;
            if (p[2] < floor) {
                p[2] = floor;
                if (v[2] < -0.6) {
                    double bounce = -v[2];
                    v[2] = bounce * 0.42;
                    v[0] *= 0.72;
                    v[1] *= 0.72;
                    for (int i = 0; i < 3; i++) {
                        w[i] = w[i] * 0.62 + random.nextGaussian() * 3 * (bounce * 0.42 / 4);
                    }
                } else {
                    v[2] = 0;
                    v[0] *= 0.90;
                    v[1] *= 0.90;
                    for (int i = 0; i < 3; i++) {
                        w[i] *= 0.86;
                    }
                    settle = Math.min(1, settle + dt * 3.2);
                }
            }
            double speed = Math.sqrt(w[0] * w[0] + w[1] * w[1] + w[2] * w[2]);
            rot = orthonormal(multiply(axisRotation(w, speed * dt), rot));
            if (settle > 0) {
                double[] snapped = snap(rot);
                double a = 0.10 * settle;
                double[] mix = new double[9];
                for (int i = 0; i < 9; i++) {
                    mix[i] = rot[i] * (1 - a) + snapped[i] * a;
                }
                rot = orthonormal(mix);
            }
            if (k % sub == 0) {
                positions.add(p.clone());
                rotations.add(rot.clone());
            }
        }
        // the face that ended on top gets the rolled number
        double[] end = rotations.get(rotations.size() - 1);
        int top = 0;
        double best = -2;
        for (int f = 0; f < 6; f++) {
            int axis = f / 2;
            double sg = f % 2 == 1 ? -1 : 1;
            double up = end[6 + axis] * sg;      // z of the face's normal (row 3 of the matrix)
            if (up > best) {
                best = up;
                top = f;
            }
        }
        faces = new int[6];
        int pairTop = top / 2;
        faces[top] = value;
        faces[top ^ 1] = 7 - value;
        int[][] others = {{1, 6}, {2, 5}, {3, 4}};
        int next = 0;
        for (int pair = 0; pair < 3; pair++) {
            if (pair == pairTop) {
                continue;
            }
            while (others[next][0] == value || others[next][1] == value) {
                next++;
            }
            faces[pair * 2] = others[next][0];
            faces[pair * 2 + 1] = others[next][1];
            next++;
        }
    }

    /** Moves the whole throw so the die stops at (x, y) on the table. */
    public void endAt(double x, double y) {
        double[] last = positions.get(positions.size() - 1);
        double dx = x - last[0], dy = y - last[1];
        for (double[] p : positions) {
            p[0] += dx;
            p[1] += dy;
        }
    }

    /** @return the step for this time since the throw (the last one once it has stopped) */
    public int step(double seconds) {
        return (int) Math.min(positions.size() - 1, Math.max(0, Math.round(seconds * FPS)));
    }

    /** @return true when the die has stopped */
    public boolean stopped(double seconds) {
        return seconds * FPS >= positions.size() - 1;
    }

    static double[] axisRotation(double[] axis, double angle) {
        double n = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
        if (n < 1e-9) {
            return new double[] {1, 0, 0, 0, 1, 0, 0, 0, 1};
        }
        double kx = axis[0] / n, ky = axis[1] / n, kz = axis[2] / n;
        double c = Math.cos(angle), s = Math.sin(angle), t = 1 - c;
        return new double[] {
            t * kx * kx + c, t * kx * ky - s * kz, t * kx * kz + s * ky,
            t * kx * ky + s * kz, t * ky * ky + c, t * ky * kz - s * kx,
            t * kx * kz - s * ky, t * ky * kz + s * kx, t * kz * kz + c};
    }

    static double[] multiply(double[] a, double[] b) {
        double[] m = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                m[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
            }
        }
        return m;
    }

    /** Gram-Schmidt on the columns, so the matrix stays a pure rotation. */
    static double[] orthonormal(double[] m) {
        double[] c0 = {m[0], m[3], m[6]}, c1 = {m[1], m[4], m[7]};
        normalize(c0);
        double d = c0[0] * c1[0] + c0[1] * c1[1] + c0[2] * c1[2];
        for (int i = 0; i < 3; i++) {
            c1[i] -= d * c0[i];
        }
        normalize(c1);
        double[] c2 = {c0[1] * c1[2] - c0[2] * c1[1], c0[2] * c1[0] - c0[0] * c1[2], c0[0] * c1[1] - c0[1] * c1[0]};
        return new double[] {c0[0], c1[0], c2[0], c0[1], c1[1], c2[1], c0[2], c1[2], c2[2]};
    }

    private static void normalize(double[] v) {
        double n = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        for (int i = 0; i < 3; i++) {
            v[i] /= n;
        }
    }

    /** The nearest turn with one face flat on the table (the same turn about the vertical). */
    static double[] snap(double[] m) {
        int bestAxis = 0;
        double bestUp = -2, sign = 1;
        for (int axis = 0; axis < 3; axis++) {
            for (int s = -1; s <= 1; s += 2) {
                double up = m[6 + axis] * s;
                if (up > bestUp) {
                    bestUp = up;
                    bestAxis = axis;
                    sign = s;
                }
            }
        }
        double[] n = {m[bestAxis] * sign, m[3 + bestAxis] * sign, m[6 + bestAxis] * sign};
        double[] axis = {n[1], -n[0], 0};     // n x z
        double angle = Math.acos(Shader.clamp(n[2], -1, 1));
        return multiply(axisRotation(axis, angle), m);
    }
}
