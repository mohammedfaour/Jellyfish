package View;

import Model.PieceCharacter;
import Model.PlayerColor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws the characters that are bought with tokens (bonus, FR-T-03 proposed). Everything is
 * drawn in code, so a character is sharp in every size and there are no picture files.
 * <p>
 * The clothes of every character and the stand under it are in the player's colour, so the
 * players still know their pieces (FR-UI-07). The shadow and the ring of a piece that may move are the same as those of
 * the plain pawn, which every {@link Theme} draws itself.
 * <p>
 * A character is drawn in a square of 100 x 100 and then scaled to its place on the board.
 */
final class CharacterArt {

    private static final Color OUTLINE = new Color(45, 28, 18);
    private static final Color SKIN = new Color(244, 205, 165);
    private static final Color GOLD = new Color(240, 192, 50);
    private static final Color STEEL = new Color(196, 204, 214);
    private static final Color DARK = new Color(42, 42, 50);
    private static final Color WHITE = new Color(250, 250, 248);

    private CharacterArt() {
    }

    /**
     * Draws a piece with its character: the pawn as the theme draws it, the others here.
     *
     * @param highlighted true if the current player may move this piece now
     */
    static void piece(Graphics2D g, Theme theme, PieceCharacter character, PlayerColor color, Rectangle bounds,
                      boolean highlighted) {
        if (character == PieceCharacter.PAWN) {
            theme.paintPiece(g, color, bounds, highlighted);
        } else {
            paint(g, character, theme.playerColor(color), bounds, highlighted);
        }
    }

    /**
     * Draws one piece.
     *
     * @param character   any character but the pawn, which the theme draws
     * @param body        the player's colour
     * @param bounds      the square on the board
     * @param highlighted true if the current player may move this piece now
     */
    static void paint(Graphics2D graphics, PieceCharacter character, Color body, Rectangle bounds,
                      boolean highlighted) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(bounds.x, bounds.y);
        g.scale(bounds.width / 100.0, bounds.height / 100.0);

        g.setColor(new Color(20, 12, 5, highlighted ? 70 : 105));
        g.fill(new Ellipse2D.Double(11, 80, 80, 19));
        if (highlighted) {
            g.setColor(ThemeArt.withAlpha(GOLD, 90));
            g.fill(new Ellipse2D.Double(3, 3, 94, 94));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(7));
            g.draw(new Ellipse2D.Double(4, 4, 92, 92));
            g.translate(9, 6); // smaller, so that the whole ring is seen around it
            g.scale(0.82, 0.82);
        }
        Pen pen = new Pen(g, body);
        g.translate(6, 1); // the character is a little smaller, to leave room for its stand
        g.scale(0.88, 0.88);
        pen.stand();
        switch (character) {
            case PAWN -> throw new IllegalArgumentException("the theme draws the pawn");
            case CAT -> cat(pen);
            case NINJA -> ninja(pen);
            case PIRATE -> pirate(pen);
            case ROBOT -> robot(pen);
            case KNIGHT -> knight(pen);
            case WIZARD -> wizard(pen);
            case KING -> king(pen);
        }
        g.dispose();
    }

    // ------------------------------------------------------------------ the characters

    private static void cat(Pen p) {
        p.line(new Path(76, 82).curve(96, 78, 94, 56, 82, 54), 10, OUTLINE);
        p.line(new Path(76, 82).curve(96, 78, 94, 56, 82, 54), 5.5, p.body);
        p.robe();
        p.fill(new Ellipse2D.Double(38, 62, 24, 26), ThemeArt.mix(p.body, WHITE, 0.72));
        for (int side : new int[] {-1, 1}) {
            p.shape(new Path(50 + side * 26, 36).to(50 + side * 25, 7).to(50 + side * 6, 20).close(), p.body);
            p.fill(new Path(50 + side * 22, 28).to(50 + side * 21.5, 14).to(50 + side * 12, 21).close(),
                    new Color(250, 170, 175));
        }
        p.ball(50, 38, 25, p.body);
        p.fill(new Ellipse2D.Double(38, 42, 24, 16), ThemeArt.mix(p.body, WHITE, 0.72));
        for (int side : new int[] {-1, 1}) {
            p.fill(new Ellipse2D.Double(50 + side * 11 - 6, 28, 12, 13), WHITE);
            p.fill(new Ellipse2D.Double(50 + side * 11 - 2.8, 29, 5.6, 11), DARK);
            p.line(new Line2D.Double(50 + side * 9, 48, 50 + side * 31, 44), 1.6, OUTLINE);
            p.line(new Line2D.Double(50 + side * 9, 51, 50 + side * 31, 53), 1.6, OUTLINE);
        }
        p.fill(new Path(45.5, 43).to(54.5, 43).to(50, 48.5).close(), new Color(232, 96, 120));
    }

    private static void ninja(Pen p) {
        Color cloth = ThemeArt.mix(p.body, Color.BLACK, 0.72);
        p.line(new Line2D.Double(22, 64, 84, 14), 6, DARK);
        p.line(new Line2D.Double(72, 24, 84, 14), 7, GOLD);
        p.robe();
        p.fill(new Path(29, 71).to(71, 71).to(72.5, 78).to(27.5, 78).close(), DARK);
        p.shape(new Path(73, 26).to(95, 20).to(90, 30).close(), p.body);
        p.shape(new Path(72, 30).to(93, 36).to(84, 42).close(), p.body);
        p.ball(50, 38, 26, cloth);
        p.shape(new RoundRectangle2D.Double(27, 32, 46, 15, 14, 14), SKIN);
        for (int side : new int[] {-1, 1}) {
            p.fill(new Path(50 + side * 5, 38).to(50 + side * 19, 34.5).to(50 + side * 18, 43).to(50 + side * 7, 43.5)
                    .close(), WHITE);
            p.fill(new Ellipse2D.Double(50 + side * 12 - 3, 37, 6, 6.5), DARK);
        }
        p.shape(new Path(25.5, 30).curve(36, 23, 64, 23, 74.5, 30).to(75.5, 22).curve(64, 13, 36, 13, 24.5, 22)
                .close(), p.body);
        p.fill(new RoundRectangle2D.Double(41, 17.5, 18, 8, 3, 3), STEEL);
    }

    private static void pirate(Pen p) {
        p.robe();
        p.stripes();
        p.ball(50, 42, 23, SKIN);
        p.fill(new Path(29, 48).curve(33, 72, 67, 72, 71, 48).curve(60, 57, 40, 57, 29, 48).close(),
                new Color(92, 56, 34));
        p.line(new Path(43, 53).curve(47, 57, 53, 57, 57, 53), 2.4, WHITE);
        p.fill(new Ellipse2D.Double(56, 36, 7.5, 9), DARK);
        p.line(new Line2D.Double(29, 32, 48, 42), 2.4, DARK);
        p.fill(new Ellipse2D.Double(33, 35, 13, 12), DARK);
        p.shape(new Path(12, 32).curve(16, 14, 32, 4, 50, 4).curve(68, 4, 84, 14, 88, 32)
                .curve(70, 23, 30, 23, 12, 32).close(), DARK);
        p.line(new Path(14, 31).curve(30, 22, 70, 22, 86, 31), 4, p.body);
        p.fill(new Ellipse2D.Double(43.5, 8, 13, 10.5), WHITE);
        p.fill(new RoundRectangle2D.Double(46.5, 15.5, 7, 5, 2, 2), WHITE);
        p.fill(new Ellipse2D.Double(45.6, 11.5, 3.6, 3.8), DARK);
        p.fill(new Ellipse2D.Double(50.8, 11.5, 3.6, 3.8), DARK);
    }

    private static void robot(Pen p) {
        p.line(new Line2D.Double(50, 18, 50, 9), 4, OUTLINE);
        p.ball(50, 7, 5.5, p.body);
        for (int side : new int[] {-1, 1}) {
            p.shape(new RoundRectangle2D.Double(side < 0 ? 14 : 75, 62, 11, 22, 8, 8), STEEL);
            p.shape(new RoundRectangle2D.Double(side < 0 ? 17 : 75, 27, 8, 16, 5, 5), p.body);
        }
        p.shape(new RoundRectangle2D.Double(24, 57, 52, 34, 14, 14), p.shade(p.body, 24, 76));
        p.shape(new RoundRectangle2D.Double(33, 64, 34, 18, 6, 6), DARK);
        p.fill(new Ellipse2D.Double(37, 69.5, 7, 7), new Color(255, 90, 80));
        p.fill(new Ellipse2D.Double(46.5, 69.5, 7, 7), GOLD);
        p.fill(new Ellipse2D.Double(56, 69.5, 7, 7), new Color(110, 230, 120));
        p.shape(new RoundRectangle2D.Double(23, 16, 54, 39, 16, 16), p.shade(STEEL, 23, 77));
        p.shape(new RoundRectangle2D.Double(29, 23, 42, 17, 10, 10), DARK);
        for (int side : new int[] {-1, 1}) {
            p.fill(new Ellipse2D.Double(50 + side * 10 - 5.5, 26, 11, 11), new Color(90, 225, 255));
            p.fill(new Ellipse2D.Double(50 + side * 10 - 2, 28, 4, 4), WHITE);
        }
        p.line(new Line2D.Double(39, 47.5, 61, 47.5), 3.4, OUTLINE);
    }

    private static void knight(Pen p) {
        p.shape(new Path(48, 15).curve(44, -4, 74, -4, 86, 20).curve(78, 14, 70, 16, 66, 22).curve(62, 14, 54, 12, 48, 15)
                .close(), p.body);
        p.robe();
        p.shape(new Path(31, 63).to(69, 63).curve(70, 80, 60, 90, 50, 95).curve(40, 90, 30, 80, 31, 63).close(), WHITE);
        p.fill(new RoundRectangle2D.Double(46.5, 65, 7, 25, 1, 1), p.body);
        p.fill(new RoundRectangle2D.Double(34, 70, 32, 7, 1, 1), p.body);
        p.shape(new Path(25, 36).curve(25, 4, 75, 4, 75, 36).to(73, 56).curve(62, 64, 38, 64, 27, 56).close(),
                p.shade(STEEL, 25, 75));
        p.shape(new Path(29, 33).to(71, 33).to(69, 41).to(31, 41).close(), DARK);
        p.fill(new Ellipse2D.Double(38, 34.6, 5, 5), WHITE);
        p.fill(new Ellipse2D.Double(57, 34.6, 5, 5), WHITE);
        for (int i = -2; i <= 2; i++) {
            p.line(new Line2D.Double(50 + i * 6, 47, 50 + i * 5.6, 54), 2.6, DARK);
        }
        p.line(new Line2D.Double(50, 13, 50, 32), 3.4, new Color(140, 150, 162));
    }

    private static void wizard(Pen p) {
        p.line(new Line2D.Double(84, 92, 84, 40), 5, new Color(120, 78, 44));
        p.ball(84, 36, 7.5, new Color(120, 220, 255));
        p.robe();
        p.ball(50, 45, 21, SKIN);
        p.shape(new Path(29, 47).curve(30, 72, 44, 86, 50, 90).curve(56, 86, 70, 72, 71, 47)
                .curve(62, 57, 57, 53, 50, 56).curve(43, 53, 38, 57, 29, 47).close(), WHITE);
        p.fill(new Ellipse2D.Double(38.5, 40, 6.5, 7.5), DARK);
        p.fill(new Ellipse2D.Double(55, 40, 6.5, 7.5), DARK);
        p.fill(new Ellipse2D.Double(46, 46, 8, 7), new Color(232, 170, 130));
        p.shape(new Path(27, 32).curve(34, 14, 42, 6, 62, -2).curve(58, 8, 68, 20, 73, 32).close(), p.shade(p.body, 27, 73));
        p.shape(new Ellipse2D.Double(17, 27, 66, 12), p.body);
        p.star(48, 19, 6.5, GOLD);
        p.star(61, 24, 4, GOLD);
    }

    private static void king(Pen p) {
        p.robe();
        p.shape(new Path(26, 66).curve(38, 78, 62, 78, 74, 66).to(70, 57).to(30, 57).close(), WHITE);
        for (int i = -2; i <= 2; i++) {
            p.fill(new Ellipse2D.Double(50 + i * 9 - 1.5, 67 - Math.abs(i) * 1.6, 3, 4.5), DARK);
        }
        p.line(new Line2D.Double(50, 77, 50, 90), 5, WHITE);
        p.ball(50, 42, 22, SKIN);
        p.fill(new Path(28, 44).curve(29, 70, 71, 70, 72, 44).curve(64, 54, 57, 49, 50, 52)
                .curve(43, 49, 36, 54, 28, 44).close(), new Color(82, 66, 58));
        p.line(new Path(44, 56.5).curve(47, 60, 53, 60, 56, 56.5), 2.4, WHITE);
        p.fill(new Ellipse2D.Double(38, 36, 6.5, 7.5), DARK);
        p.fill(new Ellipse2D.Double(55.5, 36, 6.5, 7.5), DARK);
        // Cloth in the player's colour in a thin crown: gold alone looks like the Yellow player's.
        p.shape(new Path(29, 26).curve(24, 2, 40, 1, 50, 1).curve(60, 1, 76, 2, 71, 26).close(), p.shade(p.body, 24, 76));
        p.shape(new Path(26, 32).to(20, 8).to(35, 21).to(50, 9).to(65, 21).to(80, 8).to(74, 32)
                .curve(60, 27, 40, 27, 26, 32).close(), GOLD);
        for (int side : new int[] {-1, 0, 1}) {
            p.fill(new Ellipse2D.Double(50 + side * 14 - 2.8, 21 + Math.abs(side), 5.6, 5.6), p.body);
        }
    }

    // ------------------------------------------------------------------ drawing

    /** A path that is written as one chain of points. */
    private static final class Path extends Path2D.Double {
        private static final long serialVersionUID = 1L;

        Path(double x, double y) {
            moveTo(x, y);
        }

        Path to(double x, double y) {
            lineTo(x, y);
            return this;
        }

        Path curve(double x1, double y1, double x2, double y2, double x, double y) {
            curveTo(x1, y1, x2, y2, x, y);
            return this;
        }

        Path close() {
            closePath();
            return this;
        }
    }

    /** Draws parts of a character, with light from the left and a dark outline. */
    private static final class Pen {
        private static final double OUTLINE_WIDTH = 2.8;

        private final Graphics2D g;
        private final Color body;
        private final Shape robe = new Path(35, 54).to(65, 54).curve(72, 66, 78, 78, 80, 86)
                .curve(70, 96, 30, 96, 20, 86).curve(22, 78, 28, 66, 35, 54).close();

        Pen(Graphics2D g, Color body) {
            this.g = g;
            this.body = body;
        }

        GradientPaint shade(Color colour, double left, double right) {
            return new GradientPaint((float) left, 0, ThemeArt.mix(colour, Color.WHITE, 0.15),
                    (float) right, 0, ThemeArt.mix(colour, Color.BLACK, 0.32));
        }

        /** The round stand in the player's colour, seen under every character. */
        void stand() {
            Shape side = new Path(4, 90).to(4, 96).curve(4, 111, 96, 111, 96, 96).to(96, 90).close();
            shape(side, ThemeArt.mix(body, Color.BLACK, 0.3));
            shape(new Ellipse2D.Double(4, 78, 92, 24), body);
        }

        /** The clothes in the player's colour. */
        void robe() {
            shape(robe, shade(body, 22, 80));
        }

        /** White stripes across the clothes. */
        void stripes() {
            Shape old = g.getClip();
            g.clip(robe);
            for (double y : new double[] {68, 81}) {
                line(new Path(15, y).curve(35, y + 8, 65, y + 8, 85, y), 6, WHITE);
            }
            g.setClip(old);
            line(robe, OUTLINE_WIDTH, OUTLINE);
        }

        void ball(double x, double y, double r, Color colour) {
            shape(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r), new RadialGradientPaint(
                    new Point2D.Double(x - r * 0.4, y - r * 0.45), (float) (r * 1.9), new float[] {0f, 1f},
                    new Color[] {ThemeArt.mix(colour, Color.WHITE, 0.3), ThemeArt.mix(colour, Color.BLACK, 0.38)}));
        }

        /** Fills a part and draws its outline. */
        void shape(Shape shape, java.awt.Paint paint) {
            fill(shape, paint);
            line(shape, OUTLINE_WIDTH, OUTLINE);
        }

        void fill(Shape shape, java.awt.Paint paint) {
            g.setPaint(paint);
            g.fill(shape);
        }

        void line(Shape shape, double width, Color colour) {
            g.setColor(colour);
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(shape);
        }

        void star(double x, double y, double r, Color colour) {
            Path2D star = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double angle = Math.PI * i / 5 - Math.PI / 2;
                double far = i % 2 == 0 ? r : r * 0.45;
                double px = x + Math.cos(angle) * far;
                double py = y + Math.sin(angle) * far;
                if (i == 0) {
                    star.moveTo(px, py);
                } else {
                    star.lineTo(px, py);
                }
            }
            star.closePath();
            fill(star, colour);
        }
    }
}
