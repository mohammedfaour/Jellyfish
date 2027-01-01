package View;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Random;
import java.util.function.BiConsumer;

/**
 * The end of a capture film, drawn live on the real board (bonus, FR-TT-04 proposed): the
 * glass of the captured pawn flies from the square where it was hit to its own castle, and
 * becomes the pawn again.
 */
final class GlassFlight {

    /** How long the whole flight takes, in seconds. */
    static final double SECONDS = 2.3;
    /** When the last piece of glass has arrived. */
    static final double ARRIVED = 1.7;
    /** On a board with small squares the glass flies as large as on squares of this size. */
    private static final double SEEN = 46;
    private static final int PIECES = 46;
    private static final int TAIL = 5;

    private final Point2D from;
    private final Rectangle home;
    private final Color color;
    private final BiConsumer<Graphics2D, Rectangle> pawn;
    private final Shard[] shards = new Shard[PIECES];

    /**
     * One piece of glass.
     *
     * @param angle  the direction in which it jumps away from the hit
     * @param burst  how far it jumps, in squares
     * @param start  when it leaves for the castle, in seconds
     * @param targetX where it belongs in the pawn, from the middle, in squares
     * @param targetY the same, downwards
     * @param size   its size in squares
     * @param turns  how often it turns around
     * @param bend   how far its way bends to the side, in squares
     * @param shape  the corners, as (angle, distance) pairs
     */
    private record Shard(double angle, double burst, double start, double targetX, double targetY,
                         double size, double turns, double bend, double[][] shape) {
    }

    /**
     * @param from   the middle of the square where the pawn was captured
     * @param home   the place of the pawn in its castle
     * @param color  the colour of the glass
     * @param random chooses the pieces of glass
     * @param pawn   draws the whole pawn in the given rectangle
     */
    GlassFlight(Point2D from, Rectangle home, Color color, Random random,
                BiConsumer<Graphics2D, Rectangle> pawn) {
        this.from = from;
        this.home = new Rectangle(home);
        this.color = vivid(color);
        this.pawn = pawn;
        for (int i = 0; i < PIECES; i++) {
            double high = random.nextDouble();             // 0 the foot, 1 the head
            double half = high > 0.62 ? 0.15 : 0.26 - 0.26 * high;
            double[][] shape = new double[4 + random.nextInt(2)][2];
            for (int corner = 0; corner < shape.length; corner++) {
                shape[corner][0] = (corner + 0.7 * random.nextDouble()) * 2 * Math.PI / shape.length;
                shape[corner][1] = 0.55 + 0.45 * random.nextDouble();
            }
            shards[i] = new Shard(random.nextDouble() * 2 * Math.PI, 0.35 + 0.95 * random.nextDouble(),
                    0.35 + 0.34 * high + 0.06 * random.nextDouble(),
                    half * (2 * random.nextDouble() - 1), 0.34 - 0.66 * high,
                    0.09 + 0.10 * random.nextDouble(), (random.nextBoolean() ? 1 : -1) * (1 + random.nextDouble()),
                    1.1 + 1.2 * random.nextGaussian() * 0.5, shape);
        }
    }

    static double smooth(double u) {
        double v = Math.max(0, Math.min(1, u));
        return v * v * (3 - 2 * v);
    }

    /** @return where a piece of glass is at this time; the array holds x, y and the way done, 0 to 1 */
    double[] position(int index, double seconds) {
        Shard shard = shards[index];
        double cell = home.width;
        double large = cell * enlarged();
        double out = 1 - Math.pow(1 - Math.min(1, Math.max(0, seconds) / 0.8), 3);
        double x0 = from.getX() + Math.cos(shard.angle) * shard.burst * large * out;
        double y0 = from.getY() + Math.sin(shard.angle) * shard.burst * large * 0.8 * out;
        double way = smooth((seconds - shard.start) / (ARRIVED - 0.75));
        double x1 = home.getCenterX() + shard.targetX * cell;
        double y1 = home.getCenterY() + shard.targetY * cell;
        double dx = home.getCenterX() - from.getX();
        double dy = home.getCenterY() - from.getY();
        double length = Math.max(1, Math.hypot(dx, dy));
        double side = shard.bend * large * 4 * way * (1 - way) * (dx >= 0 ? 1 : -1);
        return new double[] {x0 + (x1 - x0) * way + dy / length * side,
                y0 + (y1 - y0) * way - dx / length * side, way};
    }

    private double enlarged() {
        return Math.max(1, SEEN / home.width);
    }

    /** @return how dark the board is while the glass flies, 0 to 1 */
    static double dimmed(double seconds) {
        return 0.5 * (1 - smooth((seconds - ARRIVED) / 0.45));
    }

    /** @return the number of pieces of glass */
    int pieces() {
        return PIECES;
    }

    /** Draws the flight at this time, 0 to {@link #SECONDS}. */
    void paint(Graphics2D graphics, double seconds) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double cell = home.width;
        glow(g, from.getX(), from.getY(), cell * 1.5, Color.WHITE, 0.75 * (1 - smooth(seconds / 0.45)));
        double built = smooth((seconds - ARRIVED + 0.30) / 0.34);
        if (built > 0) {
            Graphics2D faded = (Graphics2D) g.create();
            faded.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) built));
            double since = Math.max(0, seconds - ARRIVED);
            double squash = 1 - 0.16 * Math.sin(since * 24) * Math.exp(-since * 8);
            double foot = home.getMaxY() - home.height * 0.12;
            faded.translate(home.getCenterX(), foot);
            faded.scale(1 + (1 - squash) * 0.7, squash);
            faded.translate(-home.getCenterX(), -foot);
            pawn.accept(faded, home);
            faded.dispose();
        }
        double glass = 1 - smooth((seconds - ARRIVED + 0.08) / 0.18);
        if (glass > 0) {
            for (int i = 0; i < PIECES; i++) {
                paintShard(g, i, seconds, glass);
            }
        }
        double after = seconds - ARRIVED;
        if (after > -0.12) {
            glow(g, home.getCenterX(), home.getCenterY(), cell * 1.7, mix(color, Color.WHITE, 0.6),
                    0.85 * (1 - smooth(Math.abs(after) / 0.32)));
        }
        if (after > 0) {
            ring(g, cell * (0.4 + 1.3 * (1 - Math.pow(1 - Math.min(1, after / 0.55), 3))),
                    0.9 * (1 - smooth(after / 0.55)));
        }
        g.dispose();
    }

    private void paintShard(Graphics2D g, int index, double seconds, double alpha) {
        Shard shard = shards[index];
        double[] now = position(index, seconds);
        double cell = home.width * (1 + (enlarged() - 1) * (1 - now[2])); // at home it fits again
        if (now[2] > 0.02 && now[2] < 0.98) {              // a soft tail behind it
            double[] newer = now;
            for (int i = 1; i <= TAIL; i++) {
                double[] older = position(index, seconds - i * 0.016);
                g.setStroke(new BasicStroke((float) (cell * shard.size * 0.7 * (1 - i / (TAIL + 1.0))),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(alpha(mix(color, Color.WHITE, 0.35), 0.26 * alpha * (1 - i / (TAIL + 1.0))));
                g.draw(new java.awt.geom.Line2D.Double(newer[0], newer[1], older[0], older[1]));
                newer = older;
            }
        }
        double turn = shard.turns * 2 * Math.PI * smooth(seconds / ARRIVED) + shard.angle;
        double flip = 0.45 + 0.55 * Math.abs(Math.cos(turn * 0.8));   // it also tumbles
        double size = cell * shard.size * (1 + 0.35 * Math.sin(Math.PI * now[2]));
        int corners = shard.shape.length;
        double[] x = new double[corners];
        double[] y = new double[corners];
        Path2D outline = new Path2D.Double();
        for (int i = 0; i < corners; i++) {
            x[i] = now[0] + Math.cos(shard.shape[i][0] + turn) * shard.shape[i][1] * size;
            y[i] = now[1] + Math.sin(shard.shape[i][0] + turn) * shard.shape[i][1] * size * flip;
            if (i == 0) {
                outline.moveTo(x[i], y[i]);
            } else {
                outline.lineTo(x[i], y[i]);
            }
        }
        outline.closePath();
        for (int i = 0; i < corners; i++) {                // every side catches the light differently
            int next = (i + 1) % corners;
            Path2D side = new Path2D.Double();
            side.moveTo(now[0], now[1]);
            side.lineTo(x[i], y[i]);
            side.lineTo(x[next], y[next]);
            side.closePath();
            double light = 0.5 + 0.5 * Math.cos(shard.shape[i][0] + turn * 1.7 + 2.2);
            Color tone = light > 0.5 ? mix(color, Color.WHITE, (light - 0.5) * 0.9)
                    : mix(color, Color.BLACK, (0.5 - light) * 0.9);
            g.setColor(alpha(tone, 0.86 * alpha));
            g.fill(side);
        }
        g.setStroke(new BasicStroke(1f));
        g.setColor(alpha(mix(color, Color.WHITE, 0.6), 0.5 * alpha));
        g.draw(outline);
    }

    private static void glow(Graphics2D g, double x, double y, double radius, Color color, double alpha) {
        if (alpha <= 0.01) {
            return;
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius, new float[] {0, 0.4f, 1},
                new Color[] {alpha(color, alpha), alpha(color, alpha * 0.4), alpha(color, 0)}));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
    }

    private void ring(Graphics2D g, double radius, double alpha) {
        if (alpha <= 0.01) {
            return;
        }
        Color light = mix(color, Color.WHITE, 0.7);
        Ellipse2D circle = new Ellipse2D.Double(home.getCenterX() - radius, home.getCenterY() - radius,
                2 * radius, 2 * radius);
        for (int wide = 9; wide >= 1; wide -= 4) {
            g.setStroke(new BasicStroke(wide));
            g.setColor(alpha(light, alpha * (wide == 1 ? 1 : 0.25)));
            g.draw(circle);
        }
    }

    /** @return the same colour, clear and bright like glass in front of a lamp */
    private static Color vivid(Color color) {
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return Color.getHSBColor(hsb[0], Math.max(0.82f, hsb[1]), Math.max(0.95f, hsb[2]));
    }

    private static Color mix(Color a, Color b, double part) {
        double p = Math.max(0, Math.min(1, part));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * p),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * p),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * p));
    }

    private static Color alpha(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                (int) Math.round(255 * Math.max(0, Math.min(1, alpha))));
    }
}
