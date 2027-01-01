package View.board3d;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Random;

/**
 * The place around the 3D table in the Jellyfish theme (bonus, FR-UI-09): open water with rays
 * of light, rocks with seaweed and corals, and large glowing jellyfish far away.
 */
final class Reef {

    private static final Color[] GLOW = {new Color(110, 170, 255), new Color(255, 130, 160),
        new Color(190, 140, 255), new Color(110, 240, 210)};

    private Reef() {
    }

    static void paint(Graphics2D g, Random random) {
        int w = Backdrop.W;
        int h = Backdrop.H;
        int floor = (int) Backdrop.rowOf(0.9);
        g.setPaint(new GradientPaint(0, 0, new Color(52, 150, 176), 0, floor, new Color(10, 52, 84)));
        g.fillRect(0, 0, w, floor);
        g.setPaint(new GradientPaint(0, floor, new Color(14, 58, 78), 0, h, new Color(6, 28, 44)));
        g.fillRect(0, floor, w, h - floor);
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(w);
            int wide = 40 + random.nextInt(90);
            Path2D ray = new Path2D.Double();
            ray.moveTo(x, 0);
            ray.lineTo(x + wide, 0);
            ray.lineTo(x + wide * 2 + 120, floor);
            ray.lineTo(x + 90, floor);
            ray.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(210, 250, 245, 46), 0, floor, new Color(210, 250, 245, 0)));
            g.fill(ray);
        }
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 16; i++) {
                int x = random.nextInt(w);
                int size = 90 + random.nextInt(150);
                g.setColor(layer == 0 ? new Color(16, 74, 100) : new Color(9, 46, 66));
                g.fill(new Ellipse2D.Double(x - size, floor - size * (0.45 - layer * 0.15), size * 2, size * 1.4));
            }
            for (int i = 0; i < 60; i++) {
                weed(g, random.nextInt(w), floor + 50, 110 + random.nextInt(220), random.nextDouble() * 6,
                        layer == 0 ? new Color(20, 100, 108) : new Color(12, 74, 76));
            }
        }
        Color[] corals = {new Color(214, 92, 108), new Color(226, 140, 84), new Color(150, 96, 190)};
        for (int i = 0; i < 26; i++) {
            coral(g, random.nextInt(w), floor + 30 + random.nextInt(40), 50 + random.nextInt(50),
                    corals[i % corals.length]);
        }
        for (int i = 0; i < 12; i++) {
            jellyfish(g, (int) ((i + 0.2 + 0.6 * random.nextDouble()) * w / 12),
                    Backdrop.rowOf(2.5 + random.nextDouble() * 1.9), 60 + random.nextInt(70), GLOW[i % GLOW.length]);
        }
        for (int i = 0; i < 180; i++) {
            double r = 3 + random.nextDouble() * 10;
            g.setColor(new Color(220, 250, 250, 70));
            g.fill(new Ellipse2D.Double(random.nextInt(w), random.nextInt(floor), r, r));
        }
    }

    private static void weed(Graphics2D g, double x, double y, double tall, double phase, Color color) {
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(x, y);
        for (int i = 1; i <= 12; i++) {
            leaf.lineTo(x + Math.sin(phase + i * 0.45) * 2.2 * i, y - tall * i / 12);
        }
        g.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(color);
        g.draw(leaf);
    }

    private static void coral(Graphics2D g, double x, double y, double size, Color color) {
        g.setColor(color);
        for (int i = -3; i <= 3; i++) {
            g.setStroke(new BasicStroke((float) size / 5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D branch = new Path2D.Double();
            branch.moveTo(x, y);
            branch.quadTo(x + i * size * 0.32, y - size * 0.4, x + i * size * 0.3, y - size * (1.25 - 0.13 * Math.abs(i)));
            g.draw(branch);
        }
    }

    private static void jellyfish(Graphics2D g, double x, double y, double size, Color color) {
        Color clear = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) (size * 2.4), new float[] {0f, 1f},
                new Color[] {new Color(color.getRed(), color.getGreen(), color.getBlue(), 120), clear}));
        g.fill(new Ellipse2D.Double(x - size * 2.4, y - size * 2.4, size * 4.8, size * 4.8));
        g.setStroke(new BasicStroke((float) size / 11, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 190));
        for (int i = -3; i <= 3; i++) {
            Path2D thread = new Path2D.Double();
            thread.moveTo(x + i * size * 0.27, y);
            thread.curveTo(x + i * size * 0.27 + size * 0.25, y + size * 0.7, x + i * size * 0.27 - size * 0.25,
                    y + size * 1.3, x + i * size * 0.3, y + size * (2.1 - 0.15 * Math.abs(i)));
            g.draw(thread);
        }
        Path2D bell = new Path2D.Double();
        bell.moveTo(x - size, y + size * 0.1);
        bell.curveTo(x - size, y - size * 1.25, x + size, y - size * 1.25, x + size, y + size * 0.1);
        bell.quadTo(x, y + size * 0.4, x - size, y + size * 0.1);
        bell.closePath();
        g.setPaint(new GradientPaint(0, (float) (y - size), new Color(245, 250, 255), 0, (float) (y + size * 0.3), color));
        g.fill(bell);
    }
}
