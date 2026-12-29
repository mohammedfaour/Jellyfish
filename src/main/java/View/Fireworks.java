package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fireworks for a celebration (bonus): rockets fly up with a spark trail and burst into
 * glowing stars that fall and fade. Everything is worked out from the time, so a frame can
 * be drawn at any moment and two drawings at the same time look the same.
 * <p>
 * Places are in parts of the drawing area (0 to 1), so the fireworks fit every window size.
 */
final class Fireworks {

    /** How long a rocket flies before it bursts (seconds). */
    private static final double FLIGHT = 0.85;
    /** How long the stars of a burst glow (seconds). */
    private static final double STAR_LIFE = 1.7;
    private static final double GRAVITY = 0.34;     // parts of the height per second squared
    private static final double DRAG = 1.9;

    /** One rocket: where it starts and bursts, when, its colours and its shape. */
    private static final class Rocket {
        double launch;          // seconds after the start
        double fromX;
        double toX;
        double toY;
        Color colour;
        Color second;
        int shape;              // 0 ball, 1 ring, 2 willow (long falling trails), 3 crackle
        double size;
        double[][] stars;       // each: angle direction x, y, speed, twinkle phase
    }

    private final List<Rocket> rockets = new ArrayList<>();
    private final double length;

    /**
     * @param seconds  how long rockets keep going up
     * @param perSecond how many rockets a second
     * @param colours  the colours of the bursts (the player's colour, gold, ...)
     * @param seed     the same seed gives the same fireworks
     */
    Fireworks(double seconds, double perSecond, Color[] colours, long seed) {
        Random r = new Random(seed);
        int count = Math.max(1, (int) Math.round(seconds * perSecond));
        for (int i = 0; i < count; i++) {
            Rocket k = new Rocket();
            // the first ones go up together, then one after another
            k.launch = i < 3 ? i * 0.12 : (i / (double) count) * seconds + r.nextDouble() * 0.25;
            k.toX = 0.12 + 0.76 * r.nextDouble();
            k.fromX = k.toX + (r.nextDouble() - 0.5) * 0.12;
            k.toY = 0.14 + 0.32 * r.nextDouble();
            k.colour = colours[r.nextInt(colours.length)];
            k.second = r.nextDouble() < 0.5 ? new Color(255, 236, 170) : colours[r.nextInt(colours.length)];
            k.shape = r.nextInt(4);
            k.size = 0.8 + 0.45 * r.nextDouble();
            int n = k.shape == 1 ? 44 : 64;
            k.stars = new double[n][];
            for (int s = 0; s < n; s++) {
                double a = k.shape == 1 ? s * 2 * Math.PI / n : r.nextDouble() * 2 * Math.PI;
                double speed = k.shape == 1 ? 1 : Math.cbrt(r.nextDouble()) * (0.75 + 0.25 * r.nextDouble());
                k.stars[s] = new double[] {Math.cos(a), Math.sin(a), speed, r.nextDouble() * 6.3};
            }
            rockets.add(k);
        }
        length = seconds + FLIGHT + STAR_LIFE + 0.5;
    }

    /** @return how long until the last star has gone (seconds) */
    double length() {
        return length;
    }

    /** Draws the fireworks t seconds after they started into an area of w by h. */
    void paint(Graphics2D g0, int w, int h, double t) {
        if (t < 0 || t > length) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = Math.min(w, h * 1.6);
        for (Rocket k : rockets) {
            double age = t - k.launch;
            if (age < 0) {
                continue;
            }
            if (age < FLIGHT) {
                paintRocket(g, k, age / FLIGHT, w, h, scale);
            } else if (age < FLIGHT + STAR_LIFE + 0.6) {
                paintBurst(g, k, age - FLIGHT, w, h, scale);
            }
        }
        g.dispose();
    }

    private static void paintRocket(Graphics2D g, Rocket k, double u, int w, int h, double scale) {
        double e = 1 - (1 - u) * (1 - u);            // fast at first, slower near the top
        double x = (k.fromX + (k.toX - k.fromX) * e) * w;
        double y = (1.02 + (k.toY - 1.02) * e) * h;
        double back = Math.max(0, e - 0.09);
        double tx = (k.fromX + (k.toX - k.fromX) * back) * w;
        double ty = (1.02 + (k.toY - 1.02) * back) * h;
        g.setStroke(new BasicStroke((float) (scale * 0.0028), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new java.awt.GradientPaint((float) tx, (float) ty, new Color(255, 190, 90, 0),
                (float) x, (float) y, new Color(255, 230, 170, 230)));
        g.draw(new Line2D.Double(tx, ty, x, y));
        double r = scale * 0.0042;
        g.setColor(new Color(255, 250, 225));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private static void paintBurst(Graphics2D g, Rocket k, double age, int w, int h, double scale) {
        double cx = k.toX * w, cy = k.toY * h;
        // the flash of the burst
        if (age < 0.25) {
            double f = 1 - age / 0.25;
            double r = scale * 0.07 * k.size * (0.4 + age * 3);
            g.setComposite(AlphaComposite.SrcOver.derive((float) (0.55 * f)));
            g.setPaint(new java.awt.RadialGradientPaint((float) cx, (float) cy, (float) r,
                    new float[] {0f, 1f}, new Color[] {new Color(255, 250, 230), new Color(255, 250, 230, 0)}));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setComposite(AlphaComposite.SrcOver);
        }
        double life = k.shape == 2 ? STAR_LIFE + 0.6 : STAR_LIFE;
        if (age > life) {
            return;
        }
        double fade = 1 - age / life;
        double reach = scale * 0.2 * k.size;
        double gravity = GRAVITY * h * (k.shape == 2 ? 1.1 : 0.85);
        float core = (float) (scale * (k.shape == 2 ? 0.0024 : 0.0032));
        BasicStroke trail = new BasicStroke(core, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke glow = new BasicStroke(core * 3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        double tail = k.shape == 2 ? 0.2 : 0.1;
        for (int i = 0; i < k.stars.length; i++) {
            double[] s = k.stars[i];
            double alpha = Math.pow(fade, 1.4);
            if (k.shape == 3 && age > 0.75) {
                alpha *= 0.5 + 0.5 * Math.sin(age * 38 + s[3] * 5);     // crackle: the stars flicker
            } else {
                alpha *= 0.8 + 0.2 * Math.sin(age * 22 + s[3]);
            }
            if (alpha <= 0.02) {
                continue;
            }
            double[] p = place(s, age, cx, cy, reach, gravity);
            double[] q = place(s, Math.max(0, age - tail), cx, cy, reach, gravity);
            Color c = (i % 3 == 0) ? k.second : k.colour;
            // a soft glow, then the bright trail
            g.setStroke(glow);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (60 * alpha)));
            g.draw(new Line2D.Double(q[0], q[1], p[0], p[1]));
            g.setStroke(trail);
            g.setPaint(new java.awt.GradientPaint((float) q[0], (float) q[1], new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                    (float) p[0], (float) p[1], new Color(mix(c.getRed()), mix(c.getGreen()), mix(c.getBlue()), (int) (255 * alpha))));
            g.draw(new Line2D.Double(q[0], q[1], p[0], p[1]));
        }
    }

    /** A star moves out fast, slows down in the air and falls. */
    private static double[] place(double[] s, double t, double cx, double cy, double reach, double gravity) {
        double out = (1 - Math.exp(-DRAG * t * 2.2)) * reach * s[2];
        return new double[] {cx + s[0] * out, cy + s[1] * out + 0.5 * gravity * t * t};
    }

    /** A colour a little whiter, for the hot head of a star. */
    private static int mix(int v) {
        return Math.min(255, v + (255 - v) / 2);
    }
}
