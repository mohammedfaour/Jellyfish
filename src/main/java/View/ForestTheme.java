package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * A forest look (FR-UI-09): the board is a mossy forest floor with flat stepping stones as
 * squares, every castle is a clearing with a ring of small pine trees, and the board lies in
 * a frame of logs. The screens show a pine forest in the morning light.
 * The moss and the bark are drawn once into small images and then repeated, so painting
 * stays fast.
 */
public class ForestTheme implements Theme {

    public static final String ID = "forest";

    static final Color MOSS = new Color(150, 184, 104);
    static final Color FOREST_DARK = new Color(30, 56, 34);
    static final Color BARK = new Color(96, 64, 38);
    static final Color STONE = new Color(222, 226, 204);
    static final Color LEAF_CREAM = new Color(240, 236, 208);
    static final Color SUN = new Color(236, 196, 72);
    private static final Color CLEARING = new Color(205, 180, 128);
    private static final Color HOLLOW = new Color(168, 138, 90);
    private static final Color FERN = new Color(118, 166, 88);
    private static final Color BERRY = new Color(122, 70, 140);
    private static final Color PINE = new Color(42, 92, 52);
    private static final Color STONE_EDGE = new Color(70, 84, 58, 160);

    private static final TexturePaint MOSS_TEXTURE = moss(MOSS, 11);
    private static final TexturePaint FLOOR_TEXTURE = floor();
    private static final TexturePaint BARK_TEXTURE = bark();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Forest";
    }

    // ------------------------------------------------------------------ board parts

    @Override
    public void paintBackground(Graphics2D g, int width, int height) {
        g.setPaint(FLOOR_TEXTURE);
        g.fillRect(0, 0, width, height);
    }

    /** A clearing in the player's colour with a ring of earth for the pieces and four pines. */
    @Override
    public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        g.setPaint(MOSS_TEXTURE);
        g.fill(area);
        int gap = Math.max(2, cell / 8);
        Shape meadow = new RoundRectangle2D.Double(area.x + gap, area.y + gap,
                area.width - 2 * gap, area.height - 2 * gap, cell * 1.4, cell * 1.4);
        g.setColor(playerColor(color));
        g.fill(meadow);
        ThemeArt.withAlpha(g, 0.25f, () -> {
            g.setPaint(MOSS_TEXTURE);
            g.fill(meadow);
        });
        g.setColor(FOREST_DARK);
        g.setStroke(new BasicStroke(Math.max(1.5f, cell / 14f)));
        g.draw(meadow);

        double cx = area.getCenterX();
        double cy = area.getCenterY();
        double r = cell * 1.75;
        Ellipse2D clearing = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(CLEARING);
        g.fill(clearing);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r,
                new float[] {0.7f, 1f}, new Color[] {new Color(0, 0, 0, 0), new Color(40, 50, 20, 110)}));
        g.fill(clearing);
        g.setColor(FOREST_DARK);
        g.draw(clearing);
        for (int[] place : new int[][] {{2, 2}, {3, 2}, {2, 3}, {3, 3}}) {
            double hx = area.x + (place[0] + 0.5) * cell;
            double hy = area.y + (place[1] + 0.5) * cell;
            double hr = cell * 0.38;
            Ellipse2D hollow = new Ellipse2D.Double(hx - hr, hy - hr, 2 * hr, 2 * hr);
            g.setColor(HOLLOW);
            g.fill(hollow);
            g.setColor(new Color(70, 50, 20, 140));
            g.draw(hollow);
        }
        // a small pine in every corner of the clearing (the pieces never stand there)
        double inset = cell * 0.95;
        for (double[] corner : new double[][] {{area.x + inset, area.y + inset},
            {area.getMaxX() - inset, area.y + inset}, {area.x + inset, area.getMaxY() - inset},
            {area.getMaxX() - inset, area.getMaxY() - inset}}) {
            pine(g, corner[0], corner[1] + cell * 0.45, cell * 1.05);
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** A flat stepping stone on the moss; special squares are painted stones. */
    @Override
    public void paintSquare(Graphics2D g, SquareInfo square, Rectangle b) {
        g.setPaint(MOSS_TEXTURE);
        g.fill(b);
        int inset = Math.max(2, b.width / 12);
        RoundRectangle2D stone = new RoundRectangle2D.Double(b.x + inset, b.y + inset,
                b.width - 2 * inset, b.height - 2 * inset, b.width / 2.6, b.width / 2.6);
        g.setColor(new Color(40, 60, 30, 70));
        g.fill(new RoundRectangle2D.Double(stone.getX() + 1, stone.getY() + 2, stone.getWidth(),
                stone.getHeight(), stone.getArcWidth(), stone.getArcHeight()));
        g.setColor(fill(square));
        g.fill(stone);
        g.setColor(new Color(255, 255, 240, 70));
        g.fill(new RoundRectangle2D.Double(stone.getX() + stone.getWidth() * 0.12, stone.getY() + stone.getHeight() * 0.1,
                stone.getWidth() * 0.5, stone.getHeight() * 0.22, stone.getArcWidth() / 2, stone.getArcHeight() / 2));
        g.setColor(STONE_EDGE);
        g.setStroke(new BasicStroke(Math.max(1f, b.width / 26f)));
        g.draw(stone);
        g.setStroke(new BasicStroke(1f));

        switch (square.kind()) {
            case QUESTION:
                ThemeArt.badge(g, b, questionColor(square.level()), FOREST_DARK, LEAF_CREAM, false, "?");
                break;
            case SURPRISE:
                ThemeArt.badge(g, b, BERRY, FOREST_DARK, LEAF_CREAM, true, "!");
                break;
            case START:
                ThemeArt.drawCentred(g, square.symbol(), b, LEAF_CREAM, 0.5);
                break;
            default:
                ThemeArt.drawCentred(g, square.symbol(), b, FOREST_DARK, 0.5);
                break;
        }
    }

    private Color fill(SquareInfo square) {
        switch (square.kind()) {
            case START:
                return playerColor(square.owner());
            case HOME:
                return ThemeArt.mix(playerColor(square.owner()), STONE, 0.25);
            case ARROW:
                return playerLight(square.owner());
            case PROTECTION:
                return FERN;
            case QUESTION:
            case SURPRISE:
            case REGULAR:
            default:
                return STONE;
        }
    }

    @Override
    public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        g.setColor(playerColor(color));
        g.fillPolygon(triangle);
        ThemeArt.withAlpha(g, 0.2f, () -> {
            g.setPaint(MOSS_TEXTURE);
            g.fillPolygon(triangle);
        });
        g.setColor(FOREST_DARK);
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(triangle);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        ThemeArt.drawCentred(g, symbol, bounds, LEAF_CREAM, 0.5);
    }

    @Override
    public void paintPiece(Graphics2D g, PlayerColor color, Rectangle b, boolean highlighted) {
        ThemeArt.pawn(g, playerColor(color), b, highlighted, FOREST_DARK, SUN, new Color(15, 30, 10));
    }

    /** A Double Block: a dark bark frame with a sunny inner line, seen on any stone. */
    @Override
    public void paintDoubleBlock(Graphics2D g, Rectangle b) {
        float frame = Math.max(3, b.width / 8f);
        RoundRectangle2D outer = new RoundRectangle2D.Double(b.x + frame / 2, b.y + frame / 2,
                b.width - frame, b.height - frame, b.width / 3.0, b.width / 3.0);
        g.setStroke(new BasicStroke(frame));
        g.setColor(BARK.darker());
        g.draw(outer);
        g.setStroke(new BasicStroke(Math.max(1.5f, frame / 3)));
        g.setColor(SUN);
        g.draw(outer);
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------ game screen

    /** The board lies in a frame of logs, with a cut log end in every corner. */
    @Override
    public void paintBoardFrame(Graphics2D g, Rectangle board) {
        int frame = Math.max(12, board.width / 40);
        Rectangle outer = new Rectangle(board.x - frame, board.y - frame,
                board.width + 2 * frame, board.height + 2 * frame);
        g.setColor(new Color(5, 15, 5, 120));
        g.fill(new RoundRectangle2D.Double(outer.x + 6, outer.y + 10, outer.width, outer.height, 18, 18));
        g.setPaint(BARK_TEXTURE);
        g.fill(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 18, 18));
        g.setColor(new Color(40, 24, 10));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 18, 18));
        double r = frame * 0.95;
        for (double[] c : new double[][] {{outer.x + frame / 2.0, outer.y + frame / 2.0},
            {outer.getMaxX() - frame / 2.0, outer.y + frame / 2.0},
            {outer.x + frame / 2.0, outer.getMaxY() - frame / 2.0},
            {outer.getMaxX() - frame / 2.0, outer.getMaxY() - frame / 2.0}}) {
            logEnd(g, c[0], c[1], r);
        }
        g.setStroke(new BasicStroke(1f));
        g.setPaint(MOSS_TEXTURE);
        g.fill(board);
    }

    /** A cream die with dark green dots; the Boost die is sunny yellow. */
    @Override
    public void paintDie(Graphics2D g, Rectangle bounds, int value, boolean multiplier) {
        DieDrawing.paint(g, bounds, value, multiplier, multiplier ? SUN : new Color(250, 248, 230),
                FOREST_DARK, FOREST_DARK, titleFont(bounds.height * 0.5f), 4);
    }

    // ------------------------------------------------------------------ screens

    /** A pine forest in the morning light (made for this game), darker at the edges. */
    @Override
    public void paintScreen(Graphics2D g, int width, int height) {
        g.setPaint(FLOOR_TEXTURE);
        g.fillRect(0, 0, width, height);
        ThemeImages.get("forest.jpg").ifPresent(image -> ThemeImages.drawCover(g, image, width, height));
        ThemeArt.vignette(g, width, height, new Color(10, 25, 10), 95, 200);
    }

    /** A pale leaf-green card with a bark rim, a shadow and a leaf in two corners. */
    @Override
    public void paintPanel(Graphics2D g, Rectangle b) {
        int shadow = 6;
        RoundRectangle2D card = new RoundRectangle2D.Double(b.x + 1, b.y + 1, b.width - 3,
                b.height - shadow - 2, 18, 18);
        g.setColor(FOREST_DARK);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + shadow + 1, b.width - 3, b.height - shadow - 2, 18, 18));
        g.setColor(panelBackground());
        g.fill(card);
        g.setColor(BARK);
        g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(b.x + 2.5, b.y + 2.5, b.width - 6, b.height - shadow - 5, 16, 16));
        g.setStroke(new BasicStroke(1f));
        leaf(g, b.x + 16, b.y + 16, 12, -0.8);
        leaf(g, b.x + b.width - 18, b.y + 16, 12, -2.3);
    }

    /** A rounded button: green for the main action, pale for the others. */
    @Override
    public void paintButton(Graphics2D g, Rectangle b, boolean primary, ButtonState state) {
        int depth = state == ButtonState.PRESSED ? 1 : 4;
        int top = state == ButtonState.PRESSED ? 3 : 0;
        double w = b.width - 3;
        double h = b.height - 6;
        g.setColor(FOREST_DARK);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + top + depth + 1, w, h, h * 0.6, h * 0.6));
        Color face = primary ? new Color(78, 132, 60) : LEAF_CREAM;
        if (state == ButtonState.HOVER) {
            face = primary ? new Color(96, 152, 74) : new Color(250, 248, 226);
        } else if (state == ButtonState.DISABLED) {
            face = new Color(190, 196, 176);
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(b.x + 1, b.y + top + 1, w, h, h * 0.6, h * 0.6);
        g.setColor(face);
        g.fill(body);
        g.setColor(FOREST_DARK);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public Color buttonText(boolean primary, ButtonState state) {
        if (state == ButtonState.DISABLED) {
            return new Color(110, 116, 100);
        }
        return primary ? LEAF_CREAM : FOREST_DARK;
    }

    @Override
    public int pressedTextShift() {
        return 3;
    }

    @Override
    public Color screenText() {
        return LEAF_CREAM;
    }

    @Override
    public Color fieldBackground() {
        return new Color(250, 250, 236);
    }

    @Override
    public Color fieldBorder() {
        return BARK;
    }

    @Override
    public Color panelBackground() {
        return new Color(226, 234, 204);
    }

    @Override
    public Color panelText() {
        return FOREST_DARK;
    }

    @Override
    public Color errorText() {
        return new Color(160, 40, 30);
    }

    @Override
    public Color accent() {
        return SUN;
    }

    @Override
    public Font titleFont(float size) {
        return ThemeFonts.get("AlegreyaSans-Bold.ttf", Font.SANS_SERIF, Font.BOLD, size * 1.15f);
    }

    @Override
    public Font bodyFont(int style, float size) {
        String file = style == Font.BOLD ? "AlegreyaSans-Bold.ttf" : "AlegreyaSans-Regular.ttf";
        return ThemeFonts.get(file, Font.SANS_SERIF, style, size * 1.12f);
    }

    // ------------------------------------------------------------------ colours

    @Override
    public Color playerColor(PlayerColor color) {
        switch (color) {
            case RED:
                return new Color(190, 72, 48);
            case GREEN:
                return new Color(54, 116, 64);
            case YELLOW:
                return new Color(222, 170, 42);
            case BLUE:
            default:
                return new Color(52, 98, 150);
        }
    }

    @Override
    public Color playerLight(PlayerColor color) {
        return ThemeArt.mix(playerColor(color), STONE, 0.62);
    }

    @Override
    public Color questionColor(QuestionLevel level) {
        switch (level) {
            case EASY:
                return new Color(76, 140, 66);
            case MEDIUM:
                return new Color(206, 150, 34);
            case HARD:
            default:
                return new Color(176, 62, 44);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** A small pine tree whose trunk stands on (x, base). */
    private static void pine(Graphics2D g, double x, double base, double height) {
        double w = height * 0.62;
        g.setColor(new Color(70, 45, 25));
        g.fill(new Rectangle.Double(x - height * 0.06, base - height * 0.2, height * 0.12, height * 0.2));
        g.setColor(PINE);
        for (int tier = 0; tier < 3; tier++) {
            double top = base - height + tier * height * 0.2;
            double bottom = base - height * 0.18 - (2 - tier) * height * 0.2;
            double half = w * (0.5 + 0.5 * (tier + 1) / 3) / 2;
            Path2D p = new Path2D.Double();
            p.moveTo(x, top);
            p.lineTo(x + half, bottom);
            p.lineTo(x - half, bottom);
            p.closePath();
            g.fill(p);
        }
        g.setColor(new Color(255, 255, 220, 50));
        Path2D lit = new Path2D.Double();
        lit.moveTo(x, base - height);
        lit.lineTo(x - w * 0.5, base - height * 0.18);
        lit.lineTo(x - w * 0.1, base - height * 0.18);
        lit.closePath();
        g.fill(lit);
    }

    /** The cut end of a log: rings of wood inside the bark. */
    private static void logEnd(Graphics2D g, double cx, double cy, double r) {
        g.setColor(new Color(70, 44, 22));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(new Color(214, 176, 120));
        double inner = r * 0.82;
        g.fill(new Ellipse2D.Double(cx - inner, cy - inner, 2 * inner, 2 * inner));
        g.setColor(new Color(150, 106, 60));
        g.setStroke(new BasicStroke(1f));
        for (double k = 0.25; k < 0.82; k += 0.18) {
            double rr = r * k;
            g.draw(new Ellipse2D.Double(cx - rr, cy - rr, 2 * rr, 2 * rr));
        }
    }

    /** A small leaf with a middle vein, turned by the given angle (radians). */
    private static void leaf(Graphics2D g, double x, double y, double size, double angle) {
        Graphics2D l = (Graphics2D) g.create();
        l.translate(x, y);
        l.rotate(angle);
        Path2D p = new Path2D.Double();
        p.moveTo(-size, 0);
        p.quadTo(0, -size * 0.6, size, 0);
        p.quadTo(0, size * 0.6, -size, 0);
        l.setColor(FERN.darker());
        l.fill(p);
        l.setColor(new Color(220, 240, 190, 160));
        l.draw(new java.awt.geom.Line2D.Double(-size * 0.8, 0, size * 0.8, 0));
        l.dispose();
    }

    /** Moss: a base colour with many small light and dark specks and tufts. */
    private static TexturePaint moss(Color base, long seed) {
        int size = 128;
        return ThemeArt.texture(size, g -> {
            g.setColor(base);
            g.fillRect(0, 0, size, size);
            Random random = new Random(seed);
            for (int i = 0; i < 900; i++) {
                double x = random.nextDouble() * size;
                double y = random.nextDouble() * size;
                double r = 0.6 + random.nextDouble() * 1.6;
                boolean light = random.nextBoolean();
                g.setColor(light ? new Color(214, 232, 150, 50 + random.nextInt(50))
                        : new Color(60, 90, 40, 40 + random.nextInt(50)));
                ThemeArt.wrapped(g, size, () -> g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r)));
            }
        });
    }

    /** The forest floor around the board: dark green with fallen leaves and needles. */
    private static TexturePaint floor() {
        int size = 200;
        return ThemeArt.texture(size, g -> {
            g.setColor(new Color(36, 64, 38));
            g.fillRect(0, 0, size, size);
            Random random = new Random(5);
            for (int i = 0; i < 140; i++) {
                double x = random.nextDouble() * size;
                double y = random.nextDouble() * size;
                double s = 3 + random.nextDouble() * 6;
                double a = random.nextDouble() * Math.PI * 2;
                Color c = random.nextInt(4) == 0 ? new Color(150, 110, 50, 120) : new Color(70, 110, 60, 110);
                ThemeArt.wrapped(g, size, () -> {
                    Graphics2D l = (Graphics2D) g.create();
                    l.translate(x, y);
                    l.rotate(a);
                    Path2D p = new Path2D.Double();
                    p.moveTo(-s, 0);
                    p.quadTo(0, -s * 0.55, s, 0);
                    p.quadTo(0, s * 0.55, -s, 0);
                    l.setColor(c);
                    l.fill(p);
                    l.dispose();
                });
            }
        });
    }

    /** Bark: dark brown with long cracks along the log. */
    private static TexturePaint bark() {
        int size = 128;
        return ThemeArt.texture(size, g -> {
            g.setColor(BARK);
            g.fillRect(0, 0, size, size);
            Random random = new Random(9);
            for (int i = 0; i < 70; i++) {
                double x = random.nextDouble() * size;
                double y = random.nextDouble() * size;
                double len = 10 + random.nextDouble() * 30;
                boolean along = random.nextBoolean();
                g.setStroke(new BasicStroke(0.8f + random.nextFloat() * 1.8f));
                g.setColor(random.nextInt(3) == 0 ? new Color(150, 110, 70, 90) : new Color(35, 20, 8, 120));
                ThemeArt.wrapped(g, size, () -> g.draw(along
                        ? new java.awt.geom.Line2D.Double(x, y, x + len, y + 1)
                        : new java.awt.geom.Line2D.Double(x, y, x + 1, y + len)));
            }
        });
    }
}
