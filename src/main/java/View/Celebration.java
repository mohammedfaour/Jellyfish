package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * A celebration over the 3D table (bonus): fireworks and the player's name in big letters.
 * <ul>
 *   <li>When a player brings all four pieces home: the name, the place ("1st place") and
 *       fireworks in the player's colour.</li>
 *   <li>When the game is over: "... wins!", a cup, every player's place and big fireworks,
 *       then the results screen opens (or at once with "See results").</li>
 * </ul>
 */
final class Celebration {

    /** One line of the final places. */
    record Line(int rank, String name, Color colour) {
    }

    static final double PLAYER_SECONDS = 4.4;
    static final double WIN_SECONDS = 7.5;

    private static final Color GOLD = new Color(255, 205, 70);
    private static final Color CREAM = new Color(255, 248, 235);

    private final boolean win;
    private final String name;
    private final Color colour;
    private final int place;
    private final List<Line> lines;
    private final long start;
    private final Fireworks fireworks;
    private Rectangle resultsButton;

    private Celebration(boolean win, String name, Color colour, int place, List<Line> lines, long start) {
        this.win = win;
        this.name = name;
        this.colour = colour;
        this.place = place;
        this.lines = lines;
        this.start = start;
        Color[] colours = {colour, brighter(colour), GOLD, new Color(255, 250, 235)};
        this.fireworks = win
                ? new Fireworks(WIN_SECONDS - 2.4, 4.2, new Color[] {colour, brighter(colour), GOLD,
                        new Color(120, 200, 255), new Color(255, 120, 170), new Color(150, 255, 160)}, start)
                : new Fireworks(PLAYER_SECONDS - 2.2, 3.0, colours, start);
    }

    /** A player has brought all four pieces home and takes this place. */
    static Celebration finished(String name, Color colour, int place, long now) {
        return new Celebration(false, name, colour, place, List.of(), now);
    }

    /** The game is over: the winner and every place. */
    static Celebration won(String name, Color colour, List<Line> lines, long now) {
        return new Celebration(true, name, colour, 1, lines, now);
    }

    boolean isWin() {
        return win;
    }

    String name() {
        return name;
    }

    int place() {
        return place;
    }

    /** @return true once it has ended (a game-over celebration ends when the time is up) */
    boolean isOver(long now) {
        return seconds(now) >= (win ? WIN_SECONDS : PLAYER_SECONDS);
    }

    /** @return true if (x, y) is on "See results" */
    boolean onResults(int x, int y) {
        return win && resultsButton != null && resultsButton.contains(x, y);
    }

    private double seconds(long now) {
        return (now - start) / 1e9;
    }

    void paint(Graphics2D g0, int w, int h, long now, Theme theme) {
        double t = seconds(now);
        double total = win ? WIN_SECONDS : PLAYER_SECONDS;
        if (t < 0 || t > total) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        double u = Hud3D.unit(w, h);

        // the room gets darker, so the fireworks glow
        double in = Math.min(1, t / 0.5);
        double out = win ? 1 : Math.min(1, (total - t) / 0.6);
        double dark = (win ? 0.55 : 0.38) * in * out;
        g.setColor(new Color(6, 8, 20, (int) (255 * dark)));
        g.fillRect(0, 0, w, h);

        fireworks.paint(g, w, h, t);

        // the words pop in, then go at the end
        double pop = t < 0.15 ? 0 : Math.min(1, (t - 0.15) / 0.45);
        double s = pop < 1 ? 1 - Math.pow(1 - pop, 3) * Math.cos(pop * 7.5) : 1;   // overshoot, then settle
        float alpha = (float) (Math.min(1, pop * 2.5) * out);
        if (alpha <= 0) {
            g.dispose();
            return;
        }
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        double cx = w / 2.0;
        double cy = win ? h * 0.27 : h * 0.4;
        AffineTransform keep = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);
        if (win) {
            paintWin(g, w, h, u, theme);
        } else {
            paintFinished(g, w, u, theme);
        }
        g.setTransform(keep);
        if (win) {
            paintPlaces(g, w, h, u, theme, Math.min(1, Math.max(0, (t - 0.9) / 0.5)));
        }
        g.dispose();
    }

    private void paintFinished(Graphics2D g, int w, double u, Theme theme) {
        double big = Math.min(118 * u, w * 0.8 / Math.max(4, name.length() * 0.62));
        bigWords(g, name, theme.titleFont((float) big), 0, 0, colour);
        // a medal with the place under the name
        double my = big * 0.62;
        String text = ordinal(place) + " place!";
        Font f = theme.titleFont((float) (40 * u));
        double tw = width(g, text, f);
        double r = 26 * u;
        double left = -(tw + 2 * r + 16 * u) / 2;
        medal(g, left + r, my, r, place);
        bigWords(g, text, f, left + 2 * r + 16 * u + tw / 2, my + 2 * u, GOLD);
        g.setFont(theme.bodyFont(Font.BOLD, (float) (19 * u)));
        g.setColor(new Color(255, 248, 235, 220));
        centred(g, "All 4 pieces are home", 0, my + 52 * u);
    }

    private void paintWin(Graphics2D g, int w, int h, double u, Theme theme) {
        double cup = 68 * u;
        trophy(g, 0, -cup * 0.95, cup);
        String text = name + " wins!";
        double big = Math.min(104 * u, w * 0.85 / Math.max(5, text.length() * 0.6));
        bigWords(g, text, theme.titleFont((float) big), 0, big * 0.55, colour);
    }

    /** The final places in a glass card under the winner. */
    private void paintPlaces(Graphics2D g0, int w, int h, double u, Theme theme, double appear) {
        if (appear <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float) appear));
        int rowH = (int) (46 * u);
        int cw = (int) (420 * u);
        int ch = (int) (lines.size() * rowH + 28 * u);
        int x = (int) (w / 2.0 - cw / 2.0);
        int y = (int) (h * 0.45 + (1 - appear) * 30 * u);
        RoundRectangle2D card = new RoundRectangle2D.Double(x, y, cw, ch, 26 * u, 26 * u);
        g.setColor(new Color(18, 14, 24, 175));
        g.fill(card);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke((float) (1.4 * u)));
        g.draw(card);
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            double ry = y + 14 * u + i * rowH + rowH / 2.0;
            medal(g, x + 40 * u, ry, 16 * u, line.rank());
            g.setColor(line.colour());
            double d = 11 * u;
            g.fill(new Ellipse2D.Double(x + 74 * u, ry - d / 2, d, d));
            g.setFont(theme.bodyFont(line.rank() == 1 ? Font.BOLD : Font.PLAIN, (float) (21 * u)));
            g.setColor(CREAM);
            java.awt.FontMetrics fm = g.getFontMetrics();
            g.drawString(line.name(), (int) (x + 96 * u), (int) (ry + fm.getAscent() / 2.0 - 2 * u));
            g.setFont(theme.bodyFont(Font.BOLD, (float) (17 * u)));
            g.setColor(line.rank() == 1 ? GOLD : new Color(255, 255, 255, 170));
            String o = ordinal(line.rank());
            fm = g.getFontMetrics();
            g.drawString(o, (int) (x + cw - 28 * u - fm.stringWidth(o)), (int) (ry + fm.getAscent() / 2.0 - 2 * u));
        }
        // "See results"
        int bw = (int) (210 * u), bh = (int) (50 * u);
        int bx = (int) (w / 2.0 - bw / 2.0), by = (int) (y + ch + 22 * u);
        RoundRectangle2D button = new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh);
        g.setPaint(new GradientPaint(bx, by, new Color(255, 214, 92), bx, by + bh, new Color(222, 150, 30)));
        g.fill(button);
        g.setColor(new Color(255, 245, 210, 200));
        g.setStroke(new BasicStroke((float) (1.5 * u)));
        g.draw(button);
        g.setFont(theme.bodyFont(Font.BOLD, (float) (19 * u)));
        g.setColor(new Color(60, 32, 6));
        centred(g, "See results", bx + bw / 2.0, by + bh / 2.0);
        resultsButton = new Rectangle(bx, by, bw, bh);
        g.dispose();
    }

    // ------------------------------------------------------------------ drawing helpers

    /** Big words: a dark shadow, a glow in the colour, gold-cream letters with an edge. */
    private static void bigWords(Graphics2D g, String text, Font font, double cx, double cy, Color colour) {
        FontRenderContext frc = g.getFontRenderContext();
        TextLayout layout = new TextLayout(text, font, frc);
        double tw = layout.getAdvance();
        double base = cy + (layout.getAscent() - layout.getDescent()) / 2;
        Shape shape = layout.getOutline(AffineTransform.getTranslateInstance(cx - tw / 2, base));
        float size = font.getSize2D();
        // shadow and coloured glow
        Graphics2D s = (Graphics2D) g.create();
        s.translate(0, size * 0.05);
        s.setColor(new Color(0, 0, 0, 120));
        s.setStroke(new BasicStroke(size * 0.12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        s.draw(shape);
        s.dispose();
        for (int k = 3; k >= 1; k--) {
            g.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 40));
            g.setStroke(new BasicStroke(size * 0.07f * k, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(shape);
        }
        g.setColor(darker(colour));
        g.setStroke(new BasicStroke(size * 0.06f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        java.awt.geom.Rectangle2D b = shape.getBounds2D();
        g.setPaint(new GradientPaint((float) b.getX(), (float) b.getY(), new Color(255, 252, 240),
                (float) b.getX(), (float) b.getMaxY(), new Color(255, 206, 84)));
        g.fill(shape);
    }

    /** A round medal with the place in it: gold, silver, bronze, then plain. */
    static void medal(Graphics2D g, double x, double y, double r, int place) {
        Color face = place == 1 ? new Color(250, 200, 60) : place == 2 ? new Color(205, 210, 220)
                : place == 3 ? new Color(214, 140, 72) : new Color(150, 150, 160);
        g.setColor(darker(face));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setPaint(new GradientPaint((float) x, (float) (y - r), brighter(face), (float) x, (float) (y + r), face));
        g.fill(new Ellipse2D.Double(x - r * 0.84, y - r * 0.84, r * 1.68, r * 1.68));
        g.setColor(new Color(60, 38, 10));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, (int) Math.max(8, r * 1.1)));
        centred(g, Integer.toString(place), x, y);
    }

    /** A gold cup (no emoji, so it looks the same on every computer). */
    static void trophy(Graphics2D g, double cx, double cy, double size) {
        double w = size, top = cy - size * 0.5;
        Path2D cup = new Path2D.Double();
        cup.moveTo(cx - w * 0.42, top);
        cup.lineTo(cx + w * 0.42, top);
        cup.curveTo(cx + w * 0.42, top + size * 0.5, cx + w * 0.22, top + size * 0.68, cx + w * 0.07, top + size * 0.7);
        cup.lineTo(cx + w * 0.07, top + size * 0.86);
        cup.lineTo(cx + w * 0.24, top + size * 0.9);
        cup.lineTo(cx + w * 0.24, top + size);
        cup.lineTo(cx - w * 0.24, top + size);
        cup.lineTo(cx - w * 0.24, top + size * 0.9);
        cup.lineTo(cx - w * 0.07, top + size * 0.86);
        cup.lineTo(cx - w * 0.07, top + size * 0.7);
        cup.curveTo(cx - w * 0.22, top + size * 0.68, cx - w * 0.42, top + size * 0.5, cx - w * 0.42, top);
        cup.closePath();
        g.setStroke(new BasicStroke((float) (size * 0.07)));
        g.setColor(new Color(190, 130, 20));
        g.draw(new Ellipse2D.Double(cx - w * 0.62, top + size * 0.06, w * 0.34, size * 0.34));
        g.draw(new Ellipse2D.Double(cx + w * 0.28, top + size * 0.06, w * 0.34, size * 0.34));
        g.setPaint(new GradientPaint((float) (cx - w * 0.4), (float) top, new Color(255, 236, 140),
                (float) (cx + w * 0.4), (float) (top + size), new Color(214, 142, 18)));
        g.fill(cup);
        g.setColor(new Color(150, 96, 10));
        g.setStroke(new BasicStroke((float) (size * 0.025)));
        g.draw(cup);
        g.setColor(new Color(255, 255, 255, 150));
        g.fill(new Ellipse2D.Double(cx - w * 0.28, top + size * 0.08, w * 0.1, size * 0.3));
    }

    private static double width(Graphics2D g, String text, Font f) {
        return new TextLayout(text, f, g.getFontRenderContext()).getAdvance();
    }

    private static void centred(Graphics2D g, String text, double x, double y) {
        java.awt.FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (float) (x - fm.stringWidth(text) / 2.0), (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    static String ordinal(int rank) {
        switch (rank) {
            case 1:
                return "1st";
            case 2:
                return "2nd";
            case 3:
                return "3rd";
            default:
                return rank + "th";
        }
    }

    private static Color brighter(Color c) {
        return new Color(Math.min(255, c.getRed() + (255 - c.getRed()) / 2),
                Math.min(255, c.getGreen() + (255 - c.getGreen()) / 2),
                Math.min(255, c.getBlue() + (255 - c.getBlue()) / 2));
    }

    private static Color darker(Color c) {
        return new Color((int) (c.getRed() * 0.45), (int) (c.getGreen() * 0.45), (int) (c.getBlue() * 0.45));
    }
}
