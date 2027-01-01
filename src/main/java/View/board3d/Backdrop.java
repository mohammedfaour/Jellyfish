package View.board3d;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * The place around the table, all the way round (bonus): a picture wrapped on a big cylinder
 * around the table, out of focus like the background of a photo. Each theme has its own:
 * an Indian wooden room at night (carved arched windows, red and gold cloth, marigold
 * garlands, brass lamps), a Japanese garden in the woods (trees, paper lanterns, a red gate,
 * sun rays), or a beach (sea, sand, striped umbrellas, palm trees, the sun).
 */
public final class Backdrop {

    public static final int HOUSE = 0;
    public static final int FOREST = 1;
    public static final int BEACH = 2;
    public static final int REEF = 3;

    static final int W = 4096;
    static final int H = 1024;
    /** Radius of the cylinder and the heights its picture covers. */
    static final double RADIUS = 5.2;
    /**
     * The heights the camera can see on the cylinder (it looks down at the table): the picture
     * is stretched over them, so its windows, trees and umbrellas are in view.
     */
    static final double SEEN_BOTTOM = -0.3;
    static final double SEEN_TOP = 3.0;
    static final double TOP = 5.0;
    static final double BOTTOM = -1.0;

    final int[] pixels;

    private Backdrop(int[] pixels) {
        this.pixels = pixels;
    }

    /** @return y in the picture for height z on the cylinder */
    static double rowOf(double z) {
        return (TOP - z) / (TOP - BOTTOM) * H;
    }

    public static Backdrop make(int theme) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Random r = new Random(11 + theme);
        int blur;
        if (theme == FOREST) {
            forest(g, r);
            blur = 3;
        } else if (theme == BEACH) {
            beach(g, r);
            blur = 4;
        } else if (theme == REEF) {
            Reef.paint(g, r);
            blur = 5;
        } else {
            house(g, r);
            blur = 9;
        }
        g.dispose();
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData().clone();
        blurWrap(px, W, H, blur);
        return new Backdrop(px);
    }

    // ---------------------------------------------------------------- the three places

    private static void house(Graphics2D g, Random r) {
        int floor = (int) rowOf(-0.2);
        g.setPaint(new GradientPaint(0, 0, new Color(38, 20, 10), 0, floor, new Color(58, 32, 16)));
        g.fillRect(0, 0, W, floor);
        for (int x = 0; x < W; x += 46) {           // wooden planks of the wall
            g.setColor(new Color(0, 0, 0, 40 + r.nextInt(30)));
            g.fillRect(x, 0, 3, floor);
            g.setColor(new Color(255, 200, 140, 8 + r.nextInt(10)));
            g.fillRect(x + 6 + r.nextInt(20), 0, 2, floor);
        }
        g.setColor(new Color(20, 10, 5));
        g.fillRect(0, floor, W, H - floor);
        for (int wall = 0; wall < 4; wall++) {
            int c = wall * W / 4 + W / 8;
            // a carved arched window with warm light through a lattice
            int aw = 300, top = (int) rowOf(4.2), bottom = (int) rowOf(1.4);
            Path2D.Double arch = new Path2D.Double();
            arch.moveTo(c - aw / 2.0, bottom);
            arch.lineTo(c - aw / 2.0, top + aw / 2.0);
            arch.curveTo(c - aw / 2.0, top, c, top - 60, c, top - 90);
            arch.curveTo(c, top - 60, c + aw / 2.0, top, c + aw / 2.0, top + aw / 2.0);
            arch.lineTo(c + aw / 2.0, bottom);
            arch.closePath();
            g.setPaint(new RadialGradientPaint(new Point2D.Double(c, (top + bottom) / 2.0), aw, new float[] {0f, 1f},
                    new Color[] {new Color(255, 170, 70), new Color(170, 70, 20)}));
            g.fill(arch);
            g.setColor(new Color(60, 28, 10));
            g.setStroke(new BasicStroke(6));
            for (int k = -aw; k < aw; k += 34) {     // the lattice
                g.drawLine(c + k, bottom, c + k + (bottom - top), top - 90);
                g.drawLine(c + k, bottom, c + k - (bottom - top), top - 90);
            }
            g.setStroke(new BasicStroke(22));
            g.setColor(new Color(72, 36, 14));
            g.draw(arch);
            // red and gold cloth on both sides
            for (int side = -1; side <= 1; side += 2) {
                int cx = c + side * 330;
                g.setPaint(new GradientPaint(cx - 60, 0, new Color(120, 10, 14), cx + 60, 0, new Color(70, 4, 8)));
                g.fillRect(cx - 60, (int) rowOf(4.6), 120, (int) (rowOf(0.6) - rowOf(4.6)));
                g.setColor(new Color(220, 160, 50));
                for (int y = (int) rowOf(4.4); y < rowOf(0.8); y += 60) {
                    g.fillRect(cx - 60, y, 120, 8);
                }
            }
            // a hanging brass lamp
            for (int side = -1; side <= 1; side += 2) {
                int lx = c + side * 210, ly = (int) rowOf(3.3);
                g.setColor(new Color(90, 60, 20));
                g.fillRect(lx - 2, 0, 4, ly - 30);
                glow(g, lx, ly, 70, new Color(255, 190, 90), 230);
            }
        }
        // marigold garlands all round, near the top
        for (int x = 0; x < W; x += 14) {
            double y = rowOf(4.65) + 40 * Math.pow(Math.sin(x * Math.PI / 512.0), 2);
            g.setColor(new Color(255, 120 + r.nextInt(50), 10));
            g.fill(new Ellipse2D.Double(x - 9, y - 9, 18, 18));
        }
        for (int i = 0; i < 40; i++) {                // small warm lights far away
            glow(g, r.nextInt(W), (int) rowOf(1.5 + r.nextDouble() * 2.5), 14 + r.nextInt(16), new Color(255, 170, 80), 120);
        }
    }

    private static void forest(Graphics2D g, Random r) {
        int horizon = (int) rowOf(1.6);
        g.setPaint(new GradientPaint(0, 0, new Color(150, 190, 120), 0, horizon, new Color(70, 110, 60)));
        g.fillRect(0, 0, W, horizon);
        g.setColor(new Color(30, 45, 22));
        g.fillRect(0, horizon, W, H - horizon);
        // sun rays through the leaves
        for (int i = 0; i < 18; i++) {
            int x = r.nextInt(W);
            Path2D.Double ray = new Path2D.Double();
            ray.moveTo(x, 0);
            ray.lineTo(x + 60, 0);
            ray.lineTo(x + 420, horizon);
            ray.lineTo(x + 260, horizon);
            ray.closePath();
            g.setColor(new Color(255, 245, 200, 26));
            g.fill(ray);
        }
        // three layers of trees, far to near
        int[][] tones = {{60, 100, 55}, {38, 72, 36}, {22, 48, 22}};
        for (int layer = 0; layer < 3; layer++) {
            int[] t = tones[layer];
            for (int i = 0; i < 26 - layer * 6; i++) {
                int x = r.nextInt(W), trunkW = 14 + layer * 12 + r.nextInt(10);
                int top = (int) rowOf(3.6 + r.nextDouble() * 1.2 - layer * 0.3);
                g.setColor(new Color(t[0] / 2 + 20, t[1] / 3 + 10, t[2] / 3));
                g.fillRect(x - trunkW / 2, top, trunkW, horizon + 60 - top);
                for (int k = 0; k < 5; k++) {
                    int rad = 80 + layer * 30 + r.nextInt(60);
                    int ox = x + r.nextInt(160) - 80, oy = top - r.nextInt(120) + 40;
                    g.setColor(new Color(t[0] + r.nextInt(20), t[1] + r.nextInt(25), t[2] + r.nextInt(15)));
                    g.fill(new Ellipse2D.Double(ox - rad, oy - rad * 0.8, rad * 2, rad * 1.6));
                }
            }
        }
        // a red gate (torii) in one direction
        int gx = W / 2, gtop = (int) rowOf(3.6), gbottom = horizon + 40;
        g.setColor(new Color(170, 30, 20));
        g.fillRect(gx - 220, gtop + 40, 34, gbottom - gtop - 40);
        g.fillRect(gx + 186, gtop + 40, 34, gbottom - gtop - 40);
        g.fillRect(gx - 280, gtop, 560, 30);
        g.fillRect(gx - 240, gtop + 80, 480, 22);
        g.setColor(new Color(30, 20, 15));
        g.fillRect(gx - 300, gtop - 14, 600, 16);
        // paper lanterns
        for (int i = 0; i < 16; i++) {
            int lx = r.nextInt(W), ly = (int) rowOf(2.3 + r.nextDouble() * 1.4);
            glow(g, lx, ly, 46, new Color(255, 170, 80), 150);
            g.setColor(new Color(255, 210, 150));
            g.fill(new RoundRectangle2D.Double(lx - 16, ly - 22, 32, 44, 20, 20));
            g.setColor(new Color(40, 25, 15));
            g.fillRect(lx - 1, ly - 80, 2, 58);
        }
    }

    private static void beach(Graphics2D g, Random r) {
        int horizon = (int) rowOf(2.4), shore = (int) rowOf(1.05);
        g.setPaint(new GradientPaint(0, 0, new Color(70, 140, 220), 0, horizon, new Color(175, 215, 245)));
        g.fillRect(0, 0, W, horizon);
        // clouds
        for (int i = 0; i < 30; i++) {
            int cx = r.nextInt(W), cy = (int) rowOf(3.8 + r.nextDouble() * 1.0);
            for (int k = 0; k < 4; k++) {
                int rad = 40 + r.nextInt(50);
                g.setColor(new Color(255, 255, 255, 170));
                g.fill(new Ellipse2D.Double(cx + k * 45 - rad, cy - rad * 0.6 + r.nextInt(20), rad * 2, rad * 1.2));
            }
        }
        // the sun, in one direction, with its light on the water
        int sunX = W / 4;
        glow(g, sunX, (int) rowOf(4.1), 220, new Color(255, 240, 200), 255);
        g.setPaint(new GradientPaint(0, horizon, new Color(20, 90, 140), 0, shore, new Color(40, 150, 170)));
        g.fillRect(0, horizon, W, shore - horizon);
        for (int i = 0; i < 400; i++) {
            int x = sunX + (int) (r.nextGaussian() * 220), y = horizon + r.nextInt(Math.max(1, shore - horizon));
            g.setColor(new Color(255, 250, 220, 120));
            g.fillRect(x, y, 20 + r.nextInt(30), 3);
        }
        g.setColor(new Color(240, 250, 255, 220));
        for (int x = 0; x < W; x += 8) {
            int y = shore - 6 + (int) (6 * Math.sin(x / 50.0));
            g.fillRect(x, y, 8, 8);
        }
        g.setPaint(new GradientPaint(0, shore, new Color(230, 205, 160), 0, H, new Color(200, 170, 120)));
        g.fillRect(0, shore + 2, W, H - shore);
        // striped umbrellas
        Color[] stripes = {new Color(225, 40, 30), new Color(30, 120, 200), new Color(250, 190, 30)};
        for (int i = 0; i < 9; i++) {
            int ux = r.nextInt(W), uy = (int) rowOf(2.2 + r.nextDouble() * 0.5), uw = 200 + r.nextInt(80);
            Color c = stripes[i % stripes.length];
            g.setColor(new Color(235, 235, 235));
            g.fillRect(ux - 4, uy, 8, shore + 60 - uy);
            for (int k = 0; k < 8; k++) {
                Path2D.Double wedge = new Path2D.Double();
                double a0 = Math.PI + k * Math.PI / 8, a1 = Math.PI + (k + 1) * Math.PI / 8;
                wedge.moveTo(ux, uy - 70);
                wedge.lineTo(ux + Math.cos(a0) * uw / 2.0, uy - 70 - Math.sin(a0) * 70);
                wedge.lineTo(ux + Math.cos(a1) * uw / 2.0, uy - 70 - Math.sin(a1) * 70);
                wedge.closePath();
                g.setColor(k % 2 == 0 ? c : new Color(250, 248, 240));
                g.fill(wedge);
            }
        }
        // palm trees
        for (int i = 0; i < 6; i++) {
            int px = r.nextInt(W), base = shore + 40, top = (int) rowOf(4.3 + r.nextDouble() * 0.4);
            int lean = (r.nextBoolean() ? 1 : -1) * (60 + r.nextInt(80));
            g.setColor(new Color(110, 80, 45));
            g.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Double trunk = new Path2D.Double();
            trunk.moveTo(px, base);
            trunk.quadTo(px + lean * 0.2, (base + top) / 2.0, px + lean, top);
            g.draw(trunk);
            g.setColor(new Color(30, 110, 45));
            g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI * 2 / 8;
                Path2D.Double frond = new Path2D.Double();
                frond.moveTo(px + lean, top);
                frond.quadTo(px + lean + Math.cos(a) * 120, top - 50 + Math.sin(a) * 30,
                        px + lean + Math.cos(a) * 220, top + 40 + Math.abs(Math.sin(a)) * 40);
                g.draw(frond);
            }
        }
    }

    private static void glow(Graphics2D g, int x, int y, int rad, Color c, int alpha) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), rad, new float[] {0f, 0.25f, 1f},
                new Color[] {new Color(255, 250, 235, alpha), new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha * 2 / 3),
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fill(new Rectangle2D.Double(x - rad, y - rad, rad * 2, rad * 2));
    }

    /** Box blur that wraps around left and right (the picture goes all the way round). */
    private static void blurWrap(int[] px, int w, int h, int radius) {
        if (radius <= 0) {
            return;
        }
        int[] tmp = new int[px.length];
        for (int pass = 0; pass < 3; pass++) {
            IntStream.range(0, h).parallel().forEach(y -> {
                int sr = 0, sg = 0, sb = 0, n = 2 * radius + 1;
                for (int i = -radius; i <= radius; i++) {
                    int c = px[y * w + Math.floorMod(i, w)];
                    sr += (c >> 16) & 255;
                    sg += (c >> 8) & 255;
                    sb += c & 255;
                }
                for (int x = 0; x < w; x++) {
                    tmp[y * w + x] = ((sr / n) << 16) | ((sg / n) << 8) | (sb / n);
                    int co = px[y * w + Math.floorMod(x - radius, w)], ci = px[y * w + Math.floorMod(x + radius + 1, w)];
                    sr += ((ci >> 16) & 255) - ((co >> 16) & 255);
                    sg += ((ci >> 8) & 255) - ((co >> 8) & 255);
                    sb += (ci & 255) - (co & 255);
                }
            });
            IntStream.range(0, w).parallel().forEach(x -> {
                int sr = 0, sg = 0, sb = 0, n = 2 * radius + 1;
                for (int i = -radius; i <= radius; i++) {
                    int c = tmp[Math.max(0, Math.min(h - 1, i)) * w + x];
                    sr += (c >> 16) & 255;
                    sg += (c >> 8) & 255;
                    sb += c & 255;
                }
                for (int y = 0; y < h; y++) {
                    px[y * w + x] = ((sr / n) << 16) | ((sg / n) << 8) | (sb / n);
                    int co = tmp[Math.max(0, Math.min(h - 1, y - radius)) * w + x];
                    int ci = tmp[Math.max(0, Math.min(h - 1, y + radius + 1)) * w + x];
                    sr += ((ci >> 16) & 255) - ((co >> 16) & 255);
                    sg += ((ci >> 8) & 255) - ((co >> 8) & 255);
                    sb += (ci & 255) - (co & 255);
                }
            });
        }
    }

    /**
     * Draws the place around the table as the camera sees it (every pixel's ray meets the
     * cylinder), dimmed a little so the lit table stands out.
     */
    public void draw(int[] dst, Camera3D cam, double brightness) {
        int w = cam.width, h = cam.height;
        double f = cam.focal * h / 2.0, cx = w / 2.0, cy = h / 2.0;
        IntStream.range(0, h).parallel().forEach(y -> {
            double v = -(y + 0.5 - cy) / f;
            for (int x = 0; x < w; x++) {
                double u = (x + 0.5 - cx) / f;
                double dx = cam.fx + cam.rx * u + cam.ux * v, dy = cam.fy + cam.ry * u + cam.uy * v, dz = cam.fz + cam.rz * u + cam.uz * v;
                // |p + t d| = R in x and y
                double a = dx * dx + dy * dy, b = 2 * (cam.px * dx + cam.py * dy), c = cam.px * cam.px + cam.py * cam.py - RADIUS * RADIUS;
                double disc = b * b - 4 * a * c;
                if (a < 1e-12 || disc < 0) {
                    continue;
                }
                double t = (-b + Math.sqrt(disc)) / (2 * a);
                double hx = cam.px + dx * t, hy = cam.py + dy * t, hz = cam.pz + dz * t;
                double col = (atan2(hy, hx) + Math.PI) / (2 * Math.PI) * W;
                double row = rowOf(BOTTOM + (hz - SEEN_BOTTOM) * (TOP - BOTTOM) / (SEEN_TOP - SEEN_BOTTOM));
                int c0 = sample(col, row);
                int r = (int) (((c0 >> 16) & 255) * brightness), g = (int) (((c0 >> 8) & 255) * brightness),
                        bl = (int) ((c0 & 255) * brightness);
                dst[y * w + x] = 0xff000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, bl);
            }
        });
    }

    /** atan2 to about 1/100000 of a radian (far less than a pixel), much faster than Math.atan2. */
    static double atan2(double y, double x) {
        double ax = Math.abs(x), ay = Math.abs(y);
        if (ax == 0 && ay == 0) {
            return 0;
        }
        boolean swap = ay > ax;
        double z = swap ? ax / ay : ay / ax;
        double z2 = z * z;
        double a = z * (0.99997726 + z2 * (-0.33262347 + z2 * (0.19354346 + z2 * (-0.11643287
                + z2 * (0.05265332 + z2 * -0.01172120)))));
        if (swap) {
            a = Math.PI / 2 - a;
        }
        if (x < 0) {
            a = Math.PI - a;
        }
        return y < 0 ? -a : a;
    }

    private int sample(double u, double v) {
        v = Math.max(0, Math.min(H - 1.001, v - 0.5));
        u -= 0.5;
        int x0 = (int) Math.floor(u), y0 = (int) Math.floor(v);
        int fx = (int) ((u - x0) * 256), fy = (int) ((v - y0) * 256);
        int xa = Math.floorMod(x0, W), xb = Math.floorMod(x0 + 1, W);
        int c00 = pixels[y0 * W + xa], c10 = pixels[y0 * W + xb], c01 = pixels[(y0 + 1) * W + xa], c11 = pixels[(y0 + 1) * W + xb];
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = ((c00 >> shift) & 255) * (256 - fx) + ((c10 >> shift) & 255) * fx;
            int b = ((c01 >> shift) & 255) * (256 - fx) + ((c11 >> shift) & 255) * fx;
            out |= (((a * (256 - fy) + b * fy) >> 16) & 255) << shift;
        }
        return out;
    }
}
