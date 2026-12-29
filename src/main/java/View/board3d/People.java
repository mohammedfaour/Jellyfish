package View.board3d;

import java.util.ArrayList;
import java.util.List;

/**
 * The other players sitting at the table (bonus), seen out of focus behind the board: a body
 * with arms resting on the table and hands with fingers, dressed for the theme - a kurta with
 * gold embroidery in the wooden house, a kimono with a light collar and an obi in the forest,
 * a short-sleeved shirt with leaves and flowers on the beach.
 * <p>
 * Each person sits on the side of their colour (the same sides the camera turns to) and
 * wears their colour. Units as in {@link TableScene}; z = 0 of a person is the table top.
 */
public final class People implements Shader.Sdf {

    public static final int KURTA = 0;
    public static final int KIMONO = 1;
    public static final int SHIRT = 2;

    static final int M_CLOTHES = 20;
    static final int M_SKIN = 21;
    static final int M_HAIR = 22;
    static final int M_BUTTON = 23;
    static final int M_TABLE = 24;

    /** How far from the middle of the table a person sits. */
    static final double SEAT = 3.75;

    /** One person: where they sit and what they look like. */
    public static final class Person {
        final double x, y;            // seat
        final double lxX, lxY, lyX, lyY; // their right and their forward (towards the table's middle)
        final double[] clothes, skin, hair;
        final double lean;

        /**
         * @param seatAngle the side of the table in degrees (0 = Red's side, 90 = Green's ...)
         */
        public Person(double seatAngle, double[] clothes, double[] skin, double[] hair, double lean) {
            this(seatAngle, 0, clothes, skin, hair, lean);
        }

        /**
         * @param seatAngle the side of the table in degrees
         * @param along     how far to the side along that edge of the table (two people can share a side)
         */
        public Person(double seatAngle, double along, double[] clothes, double[] skin, double[] hair, double lean) {
            double t = Math.toRadians(seatAngle);
            x = -Math.sin(t) * SEAT + Math.cos(t) * along;
            y = Math.cos(t) * SEAT + Math.sin(t) * along;
            lyX = Math.sin(t);
            lyY = -Math.cos(t);
            lxX = lyY;
            lxY = -lyX;
            this.clothes = clothes;
            this.skin = skin;
            this.hair = hair;
            this.lean = lean;
        }

        /** @return where the person sits (x, y) */
        public double[] seatXY() {
            return new double[] {x, y};
        }
    }

    private final List<Person> people = new ArrayList<>();
    private final int style;
    private final boolean withTable;

    /**
     * @param style     {@link #KURTA}, {@link #KIMONO} or {@link #SHIRT}
     * @param withTable true to include the table top (for the shadows the people cast on it)
     */
    public People(List<Person> people, int style, boolean withTable) {
        this.people.addAll(people);
        this.style = style;
        this.withTable = withTable;
    }

    public boolean isEmpty() {
        return people.isEmpty();
    }

    // ---------- shapes

    private static double capsule(double px, double py, double pz, double ax, double ay, double az,
                                  double bx, double by, double bz, double r) {
        return PieceScenes.capsule(px, py, pz, ax, ay, az, bx, by, bz, r);
    }

    private static double ellipsoid(double x, double y, double z, double rx, double ry, double rz) {
        return PieceScenes.ellipsoid(x, y, z, rx, ry, rz);
    }

    /** A hand lying on the table; wrist at the origin, +y along the hand; side +1 is a left hand. */
    private static double hand(double hx, double hy, double hz, double side) {
        hx *= side;
        double palm = Shader.roundBox(hx, hy - 0.17, hz, 0.15, 0.16, 0.035, 0.03);
        palm = Shader.smin(palm, ellipsoid(hx, hy - 0.05, hz, 0.13, 0.1, 0.06), 0.05);
        double fingers = 1e3;
        double[] fx = {-0.105, -0.035, 0.035, 0.10};
        double[] fl = {0.24, 0.28, 0.27, 0.21};
        double[] fr = {0.036, 0.038, 0.036, 0.031};
        for (int i = 0; i < 4; i++) {
            double spread = fx[i] * 0.35;
            double bx = fx[i] + spread, by = 0.31 + fl[i] * 0.55, bz = -0.005;
            double cx = fx[i] + spread * 1.6, cy = 0.31 + fl[i], cz = -0.03;
            fingers = Math.min(fingers, Math.min(capsule(hx, hy, hz, fx[i], 0.31, 0, bx, by, bz, fr[i]),
                    capsule(hx, hy, hz, bx, by, bz, cx, cy, cz, fr[i] * 0.88)));
        }
        double thumb = Math.min(capsule(hx, hy, hz, 0.13, 0.08, 0, 0.22, 0.2, -0.01, 0.045),
                capsule(hx, hy, hz, 0.22, 0.2, -0.01, 0.25, 0.31, -0.025, 0.038));
        return Shader.smin(Shader.smin(palm, fingers, 0.02), thumb, 0.03);
    }

    /** Distance to one person, in their own frame; part[0] gets the material. */
    private double person(double qx, double qy, double qz, double lean, int[] part) {
        qy -= lean * (qz + 0.6) * 0.25;
        double torso = ellipsoid(qx, qy + 0.25, qz - 0.55, 0.85, 0.45, 1.25);
        double chest = ellipsoid(qx, qy + 0.2, qz - 1.05, 0.95, 0.5, 0.6);
        double body = Shader.smin(torso, chest, 0.25);
        double neck = capsule(qx, qy, qz, 0, -0.2, 1.5, 0, -0.15, 1.85, 0.17);
        double head = ellipsoid(qx, qy + 0.1, qz - 2.15, 0.36, 0.42, 0.46);
        double hair = ellipsoid(qx, qy + 0.2, qz - 2.3, 0.39, 0.43, 0.38);
        double sleeve = style == KIMONO ? 0.27 : 0.2;
        double[] shL = {0.8, -0.15, 1.3}, shR = {-0.8, -0.15, 1.3};
        double[] elL = {1.0, 0.5, 0.3}, elR = {-1.0, 0.5, 0.3};
        double[] wrL = {0.62, 1.05, 0.09}, wrR = {-0.6, 1.0, 0.09};
        double armL, armR, cloth2 = 1e3, skinArms;
        if (style == SHIRT) {
            double[] mL = mix(shL, elL, 0.75), mR = mix(shR, elR, 0.75);
            armL = capsule(qx, qy, qz, shL[0], shL[1], shL[2], mL[0], mL[1], mL[2], 0.23);
            armR = capsule(qx, qy, qz, shR[0], shR[1], shR[2], mR[0], mR[1], mR[2], 0.23);
            double[] uL = mix(shL, elL, 0.6), uR = mix(shR, elR, 0.6);
            double up = Math.min(capsule(qx, qy, qz, uL[0], uL[1], uL[2], elL[0], elL[1], elL[2], 0.15),
                    capsule(qx, qy, qz, uR[0], uR[1], uR[2], elR[0], elR[1], elR[2], 0.15));
            double lo = Math.min(capsule(qx, qy, qz, elL[0], elL[1], elL[2], wrL[0], wrL[1], wrL[2], 0.12),
                    capsule(qx, qy, qz, elR[0], elR[1], elR[2], wrR[0], wrR[1], wrR[2], 0.12));
            skinArms = Shader.smin(up, lo, 0.05);
        } else {
            armL = capsule(qx, qy, qz, shL[0], shL[1], shL[2], elL[0], elL[1], elL[2], sleeve);
            armR = capsule(qx, qy, qz, shR[0], shR[1], shR[2], elR[0], elR[1], elR[2], sleeve);
            double reach = style == KIMONO ? 0.8 : 0.92, rad = style == KIMONO ? 0.22 : 0.15;
            double[] eL = mix(elL, wrL, reach), eR = mix(elR, wrR, reach);
            cloth2 = Math.min(capsule(qx, qy, qz, elL[0], elL[1], elL[2], eL[0], eL[1], eL[2], rad),
                    capsule(qx, qy, qz, elR[0], elR[1], elR[2], eR[0], eR[1], eR[2], rad));
            double[] sL = mix(elL, wrL, reach - 0.1), sR = mix(elR, wrR, reach - 0.1);
            skinArms = Math.min(capsule(qx, qy, qz, sL[0], sL[1], sL[2], wrL[0], wrL[1], wrL[2], 0.1),
                    capsule(qx, qy, qz, sR[0], sR[1], sR[2], wrR[0], wrR[1], wrR[2], 0.1));
        }
        double aL = Math.atan2(wrL[0] - elL[0], wrL[1] - elL[1]) * 0.5, aR = Math.atan2(wrR[0] - elR[0], wrR[1] - elR[1]) * 0.5;
        double hlx = qx - wrL[0], hly = qy - wrL[1], hrx = qx - wrR[0], hry = qy - wrR[1];
        double hands = Math.min(
                hand(Math.cos(aL) * hlx - Math.sin(aL) * hly, Math.sin(aL) * hlx + Math.cos(aL) * hly, qz - wrL[2], -1),
                hand(Math.cos(aR) * hrx - Math.sin(aR) * hry, Math.sin(aR) * hrx + Math.cos(aR) * hry, qz - wrR[2], 1));
        double clothes = Shader.smin(Shader.smin(body, armL, 0.12), armR, 0.12);
        if (cloth2 < 1e2) {
            clothes = Shader.smin(clothes, cloth2, 0.08);
        }
        double skin = Math.min(Math.min(neck, head), Shader.smin(hands, skinArms, 0.06));
        double d = clothes;
        part[0] = M_CLOTHES;
        if (skin < d) {
            d = skin;
            part[0] = M_SKIN;
        }
        if (hair < d + 0.01 && qz > 2.12 && qy < 0.15) {
            d = Math.min(d, hair);
            part[0] = M_HAIR;
        }
        if (style == SHIRT) {
            for (int i = 0; i < 4; i++) {
                double b = Math.sqrt(qx * qx + (qy - 0.24) * (qy - 0.24) + (qz - 0.45 - i * 0.28) * (qz - 0.45 - i * 0.28)) - 0.035;
                if (b < d) {
                    d = b;
                    part[0] = M_BUTTON;
                }
            }
        }
        return d;
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private final ThreadLocal<int[]> partTmp = ThreadLocal.withInitial(() -> new int[1]);

    @Override
    public double map(double x, double y, double z, Shader.Hit hit) {
        double best = 1e3;
        int mat = 0, id = 0;
        if (withTable) {
            double tq = Shader.roundRect(x, y, Bake.TABLE_TOP, Bake.TABLE_TOP, 0.12);
            double tz = Math.abs(z - (TableScene.TABLE_Z - 0.2)) - 0.2;
            best = Math.min(Math.max(tq, tz), 0) + Math.sqrt(Math.max(tq, 0) * Math.max(tq, 0) + Math.max(tz, 0) * Math.max(tz, 0));
            mat = M_TABLE;
        }
        int[] part = partTmp.get();
        for (int i = 0; i < people.size(); i++) {
            Person p = people.get(i);
            double ox = x - p.x, oy = y - p.y, oz = z - TableScene.TABLE_Z;
            double qx = ox * p.lxX + oy * p.lxY, qy = ox * p.lyX + oy * p.lyY;
            double bound = Math.sqrt(qx * qx + (qy - 0.4) * (qy - 0.4) + (oz - 1.0) * (oz - 1.0)) - 2.4;
            if (bound > best) {
                continue;
            }
            if (bound > 0.05) {
                best = Math.min(best, bound);
                continue;
            }
            double d = person(qx, qy, oz, p.lean, part);
            if (d < best) {
                best = d;
                mat = part[0];
                id = i;
            }
        }
        hit.d = best;
        hit.material = mat;
        hit.id = id;
        return best;
    }

    @Override
    public void material(int material, int id, double x, double y, double z, Shader.Surface s) {
        Person p = people.get(Math.min(id, people.size() - 1));
        double ox = x - p.x, oy = y - p.y, qz = z - TableScene.TABLE_Z;
        double qx = ox * p.lxX + oy * p.lxY, qy = ox * p.lyX + oy * p.lyY;
        s.pool = 0.8;     // the lamp's light reaches the people too (they sit at the edge of its pool)
        if (material == M_SKIN) {
            s.r = p.skin[0];
            s.g = p.skin[1];
            s.b = p.skin[2];
            s.rough = 0.55;
            s.spec = 0.03;
        } else if (material == M_HAIR) {
            s.r = p.hair[0];
            s.g = p.hair[1];
            s.b = p.hair[2];
            s.rough = 0.6;
            s.spec = 0.04;
        } else if (material == M_BUTTON) {
            s.r = 0.9;
            s.g = 0.88;
            s.b = 0.8;
            s.rough = 0.2;
            s.spec = 0.06;
        } else if (material == M_TABLE) {
            s.r = 0.1;
            s.g = 0.06;
            s.b = 0.03;
            s.rough = 0.5;
        } else {
            double fl = Shader.fbm(x * 40, y * 40, z * 40);
            double k = 0.85 + 0.3 * fl;
            double r = p.clothes[0] * k, g = p.clothes[1] * k, b = p.clothes[2] * k;
            s.rough = 0.85;
            s.spec = 0.02;
            if (style == KURTA) {
                boolean collar = qz > 1.32 && Math.abs(qx) < 0.42;
                boolean placket = Math.abs(qx) < 0.07 && qz > 0.55 && qy > 0.05;
                boolean cuff = dist(qx, qy, qz, 0.66, 0.98, 0.11) < 0.24 || dist(qx, qy, qz, -0.64, 0.93, 0.11) < 0.24;
                if (collar || placket || cuff) {
                    double pat = 0.5 + 0.5 * Math.sin(qx * 90) * Math.sin(qz * 90);
                    r = 0.9 - 0.4 * pat * 0.5;
                    g = 0.62 - 0.32 * pat * 0.5;
                    b = 0.2 - 0.14 * pat * 0.5;
                    s.rough = 0.35;
                    s.spec = 0.3;
                }
            } else if (style == KIMONO) {
                double diag = Math.abs(qx + (qz - 1.45) * 0.55), diag2 = Math.abs(qx - (qz - 1.45) * 0.55);
                boolean band = qy > -0.1 && qz > 0.4 && qz < 1.55 && (diag < 0.09 || (diag2 < 0.09 && qx > 0));
                double waves = 0.5 + 0.5 * Math.sin(qx * 30 + Math.sin(qz * 30) * 2);
                r *= 0.85 + 0.25 * waves;
                g *= 0.85 + 0.25 * waves;
                b *= 0.85 + 0.25 * waves;
                if (band) {
                    r = 0.8;
                    g = 0.78;
                    b = 0.72;
                }
                if (qz < 0.25 && qz > -0.1 && Math.abs(qx) < 0.75 && qy < 0.25) {
                    r = 0.6;
                    g = 0.45;
                    b = 0.1;
                }
            } else {
                double n1 = Shader.fbm(qx * 3 + 7, qz * 3, qy * 3 + 2), n2 = Shader.fbm(qx * 5, qz * 5 + 9, qy * 5);
                double leaf = Shader.smooth(0.56, 0.6, n1), flower = Shader.smooth(0.62, 0.66, n2);
                r = r + (0.05 - r) * leaf;
                g = g + (0.30 - g) * leaf;
                b = b + (0.12 - b) * leaf;
                r = r + (0.85 - r) * flower;
                g = g + (0.82 - g) * flower;
                b = b + (0.75 - b) * flower;
            }
            s.r = r;
            s.g = g;
            s.b = b;
        }
    }

    private static double dist(double x, double y, double z, double a, double b, double c) {
        return Math.sqrt((x - a) * (x - a) + (y - b) * (y - b) + (z - c) * (z - c));
    }
}
