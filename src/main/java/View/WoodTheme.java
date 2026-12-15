package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * A farmhouse look: a light wooden board with carved squares, castles as painted wooden
 * trays with a bowl for the pieces, and pieces as turned wooden pawns (FR-UI-09).
 * The wood grain is drawn once into small images and then repeated, so painting stays fast.
 */
public class WoodTheme implements Theme {

    public static final String ID = "wood";

    static final Color BOARD_WOOD = new Color(228, 196, 143);
    static final Color TABLE_WOOD = new Color(90, 53, 32);
    static final Color DARK_BROWN = new Color(58, 32, 14);
    static final Color CREAM = new Color(243, 226, 192);
    static final Color GOLD = new Color(217, 166, 46);
    private static final Color BOWL = new Color(233, 211, 168);
    private static final Color HOLLOW = new Color(201, 165, 116);
    private static final Color PROTECTION = new Color(214, 180, 124);
    private static final Color SURPRISE = new Color(107, 74, 138);
    private static final Color CARVE_DARK = new Color(60, 32, 12, 150);
    private static final Color CARVE_LIGHT = new Color(255, 236, 200, 170);

    /** Grain textures, made once: light wood for the board, dark wood for the table. */
    private static final TexturePaint BOARD_GRAIN = grain(BOARD_WOOD, new Color(122, 74, 38), 1);
    private static final TexturePaint TABLE_GRAIN = grain(TABLE_WOOD, new Color(30, 15, 6), 2);
    private static final TexturePaint STRIPES = grain(new Color(0, 0, 0, 0), new Color(0, 0, 0), 3);

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Farmhouse wood";
    }

    // ------------------------------------------------------------------ board parts

    @Override
    public void paintBackground(Graphics2D g, int width, int height) {
        g.setPaint(TABLE_GRAIN);
        g.fillRect(0, 0, width, height);
    }

    @Override
    public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        g.setPaint(BOARD_GRAIN);
        g.fill(area);
        int gap = Math.max(2, cell / 8);
        Shape tray = new RoundRectangle2D.Double(area.x + gap, area.y + gap,
                area.width - 2 * gap, area.height - 2 * gap, cell, cell);
        g.setColor(playerColor(color));
        g.fill(tray);
        withAlpha(g, 0.22f, () -> {
            g.setPaint(STRIPES);
            g.fill(tray);
        });
        g.setColor(DARK_BROWN);
        g.setStroke(new BasicStroke(Math.max(1.5f, cell / 14f)));
        g.draw(tray);

        // The bowl that holds the pieces, centred on the castle (the pieces stand in
        // cells 2 and 3 from the corner, so the bowl covers those four cells).
        double cx = area.getCenterX();
        double cy = area.getCenterY();
        double r = cell * 1.75;
        Ellipse2D bowl = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(BOWL);
        g.fill(bowl);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx + r * 0.15, cy + r * 0.2), (float) r,
                new float[] {0.75f, 1f}, new Color[] {new Color(0, 0, 0, 0), new Color(60, 32, 12, 120)}));
        g.fill(bowl);
        g.setColor(DARK_BROWN);
        g.draw(bowl);
        for (int[] place : new int[][] {{2, 2}, {3, 2}, {2, 3}, {3, 3}}) {
            double hx = area.x + (place[0] + 0.5) * cell;
            double hy = area.y + (place[1] + 0.5) * cell;
            double hr = cell * 0.38;
            Ellipse2D hollow = new Ellipse2D.Double(hx - hr, hy - hr, 2 * hr, 2 * hr);
            g.setColor(HOLLOW);
            g.fill(hollow);
            g.setColor(CARVE_DARK);
            g.draw(hollow);
        }
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintSquare(Graphics2D g, SquareInfo square, Rectangle b) {
        g.setPaint(BOARD_GRAIN);
        g.fill(b);
        int inset = Math.max(2, b.width / 12);
        RoundRectangle2D carved = new RoundRectangle2D.Double(b.x + inset, b.y + inset,
                b.width - 2 * inset, b.height - 2 * inset, b.width / 5.0, b.width / 5.0);
        Color fill = fill(square);
        if (fill != null) {
            g.setColor(fill);
            g.fill(carved);
        }
        carve(g, carved, Math.max(1f, b.width / 24f));

        switch (square.kind()) {
            case QUESTION:
                badge(g, b, questionColor(square.level()), false, "?");
                break;
            case SURPRISE:
                badge(g, b, SURPRISE, true, "!");
                break;
            case START:
                drawCentred(g, square.symbol(), b, CREAM, 0.5);
                break;
            default:
                drawCentred(g, square.symbol(), b, DARK_BROWN, 0.5);
                break;
        }
    }

    private Color fill(SquareInfo square) {
        switch (square.kind()) {
            case START:
                return playerColor(square.owner());
            case HOME:
                return withAlpha(playerColor(square.owner()), 200);
            case ARROW:
                return playerLight(square.owner());
            case PROTECTION:
                return PROTECTION;
            case QUESTION:
            case SURPRISE:
                return CREAM;
            case REGULAR:
            default:
                return null; // the bare carved wood
        }
    }

    @Override
    public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        g.setColor(playerColor(color));
        g.fillPolygon(triangle);
        withAlpha(g, 0.18f, () -> {
            g.setPaint(STRIPES);
            g.fillPolygon(triangle);
        });
        g.setColor(DARK_BROWN);
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(triangle);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        drawCentred(g, symbol, bounds, CREAM, 0.5);
    }

    /**
     * A turned wooden pawn: a round base, a narrowing body and a ball on top, shaded from
     * the light on the left. A piece that may move is lifted a little and gets a gold ring.
     */
    @Override
    public void paintPiece(Graphics2D g, PlayerColor color, Rectangle b, boolean highlighted) {
        double s = b.width;
        double x = b.x;
        double y = b.y;
        Color body = playerColor(color);
        Color light = body.brighter();
        Color dark = body.darker().darker();

        // shadow on the board
        g.setColor(new Color(40, 20, 5, highlighted ? 70 : 110));
        g.fill(new Ellipse2D.Double(x + s * 0.2, y + s * 0.78, s * 0.6, s * 0.16));
        if (highlighted) {
            g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 90));
            g.fill(new Ellipse2D.Double(x + s * 0.04, y + s * 0.04, s * 0.92, s * 0.92));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke((float) Math.max(2, s / 14)));
            g.draw(new Ellipse2D.Double(x + s * 0.05, y + s * 0.05, s * 0.9, s * 0.9));
        }
        double lift = highlighted ? s * 0.07 : 0;
        Paint shade = new GradientPaint((float) (x + s * 0.25), 0, light, (float) (x + s * 0.75), 0, dark);

        Path2D pawn = new Path2D.Double();
        pawn.moveTo(x + s * 0.26, y + s * 0.74 - lift);
        pawn.lineTo(x + s * 0.74, y + s * 0.74 - lift);
        pawn.lineTo(x + s * 0.6, y + s * 0.42 - lift);
        pawn.lineTo(x + s * 0.4, y + s * 0.42 - lift);
        pawn.closePath();
        Ellipse2D base = new Ellipse2D.Double(x + s * 0.2, y + s * 0.64 - lift, s * 0.6, s * 0.2);
        double hr = s * 0.16;
        Ellipse2D head = new Ellipse2D.Double(x + s * 0.5 - hr, y + s * 0.3 - hr - lift, 2 * hr, 2 * hr);

        g.setStroke(new BasicStroke((float) Math.max(1, s / 30)));
        for (Shape part : new Shape[] {base, pawn}) {
            g.setPaint(shade);
            g.fill(part);
            g.setColor(DARK_BROWN);
            g.draw(part);
        }
        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(head.getCenterX() - hr * 0.4, head.getCenterY() - hr * 0.4),
                (float) (hr * 1.6), new float[] {0f, 1f}, new Color[] {light, dark}));
        g.fill(head);
        g.setColor(DARK_BROWN);
        g.draw(head);
        g.setStroke(new BasicStroke(1f));
    }

    /** A Double Block: a dark carved frame with a gold inlay, seen on any square colour. */
    @Override
    public void paintDoubleBlock(Graphics2D g, Rectangle b) {
        float frame = Math.max(3, b.width / 8f);
        RoundRectangle2D outer = new RoundRectangle2D.Double(b.x + frame / 2, b.y + frame / 2,
                b.width - frame, b.height - frame, b.width / 4.0, b.width / 4.0);
        g.setStroke(new BasicStroke(frame));
        g.setColor(DARK_BROWN);
        g.draw(outer);
        g.setStroke(new BasicStroke(Math.max(1.5f, frame / 3)));
        g.setColor(GOLD);
        g.draw(outer);
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------ game screen

    /** The board lies in a thick dark wooden frame that throws a shadow on the table. */
    @Override
    public void paintBoardFrame(Graphics2D g, Rectangle board) {
        int frame = Math.max(10, board.width / 45);
        Rectangle outer = new Rectangle(board.x - frame, board.y - frame,
                board.width + 2 * frame, board.height + 2 * frame);
        g.setColor(new Color(20, 8, 0, 110));
        g.fill(new RoundRectangle2D.Double(outer.x + 6, outer.y + 10, outer.width, outer.height, 22, 22));
        g.setColor(new Color(110, 66, 36));
        g.fill(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 22, 22));
        withAlpha(g, 0.35f, () -> {
            g.setPaint(STRIPES);
            g.fill(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 22, 22));
        });
        g.setColor(DARK_BROWN);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 22, 22));
        g.setColor(new Color(255, 225, 180, 90));
        g.drawRect(board.x - 2, board.y - 2, board.width + 3, board.height + 3);
        g.setStroke(new BasicStroke(1f));
        g.setPaint(BOARD_GRAIN);
        g.fill(board);
    }

    /** A cream die with brown dots; the Boost die is gold. Both sit on a dark shadow. */
    @Override
    public void paintDie(Graphics2D g, Rectangle bounds, int value, boolean multiplier) {
        DieDrawing.paint(g, bounds, value, multiplier, multiplier ? GOLD : new Color(255, 246, 226),
                DARK_BROWN, DARK_BROWN, titleFont(bounds.height * 0.46f), 4);
    }

    // ------------------------------------------------------------------ screens

    /**
     * A picture of a Ludo game on a wooden table (made for this game), darkened towards the
     * edges so the menu card in the middle stands out. Without the picture: plain dark wood.
     */
    @Override
    public void paintScreen(Graphics2D g, int width, int height) {
        g.setPaint(TABLE_GRAIN);
        g.fillRect(0, 0, width, height);
        ThemeImages.get("wood-table.jpg").ifPresent(image -> ThemeImages.drawCover(g, image, width, height));
        float radius = (float) Math.hypot(width, height) / 2;
        if (radius > 0) {
            g.setPaint(new RadialGradientPaint(new Point2D.Float(width / 2f, height / 2f), radius,
                    new float[] {0.35f, 1f}, new Color[] {new Color(20, 8, 0, 40), new Color(20, 8, 0, 190)}));
            g.fillRect(0, 0, width, height);
        }
    }

    /** A plank of light wood with a dark rim and a shadow under it, and four nails. */
    @Override
    public void paintPanel(Graphics2D g, Rectangle b) {
        int shadow = 6;
        RoundRectangle2D plank = new RoundRectangle2D.Double(b.x + 1, b.y + 1, b.width - 3,
                b.height - shadow - 2, 16, 16);
        g.setColor(DARK_BROWN);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + shadow + 1, b.width - 3, b.height - shadow - 2, 16, 16));
        g.setPaint(BOARD_GRAIN);
        g.fill(plank);
        g.setColor(new Color(138, 90, 50));
        g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(b.x + 2.5, b.y + 2.5, b.width - 6, b.height - shadow - 5, 14, 14));
        g.setStroke(new BasicStroke(1f));
        int nail = 8;
        for (int[] corner : new int[][] {{b.x + 12, b.y + 12}, {b.x + b.width - 12 - nail, b.y + 12},
            {b.x + 12, b.y + b.height - shadow - 12 - nail},
            {b.x + b.width - 12 - nail, b.y + b.height - shadow - 12 - nail}}) {
            g.setColor(TABLE_WOOD);
            g.fillOval(corner[0], corner[1], nail, nail);
            g.setColor(new Color(0, 0, 0, 120));
            g.drawOval(corner[0], corner[1], nail, nail);
        }
    }

    /** A chunky wooden button that sinks into its shadow when pressed. */
    @Override
    public void paintButton(Graphics2D g, Rectangle b, boolean primary, ButtonState state) {
        int depth = state == ButtonState.PRESSED ? 1 : 4;
        int top = state == ButtonState.PRESSED ? 3 : 0;
        double w = b.width - 3;
        double h = b.height - 6;
        g.setColor(DARK_BROWN);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + top + depth + 1, w, h, 12, 12));
        Color face = primary ? GOLD : CREAM;
        if (state == ButtonState.HOVER) {
            face = primary ? new Color(232, 186, 70) : new Color(250, 238, 212);
        } else if (state == ButtonState.DISABLED) {
            face = new Color(205, 190, 165);
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(b.x + 1, b.y + top + 1, w, h, 12, 12);
        g.setColor(face);
        g.fill(body);
        g.setColor(DARK_BROWN);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public Color buttonText(boolean primary, ButtonState state) {
        return state == ButtonState.DISABLED ? new Color(120, 100, 80) : DARK_BROWN;
    }

    @Override
    public int pressedTextShift() {
        return 3;
    }

    @Override
    public Color screenText() {
        return CREAM;
    }

    @Override
    public Color fieldBackground() {
        return new Color(255, 246, 226);
    }

    @Override
    public Color fieldBorder() {
        return new Color(122, 74, 38);
    }

    @Override
    public Color panelBackground() {
        return BOARD_WOOD;
    }

    @Override
    public Color panelText() {
        return DARK_BROWN;
    }

    @Override
    public Color errorText() {
        return new Color(150, 30, 20);
    }

    @Override
    public Color accent() {
        return GOLD;
    }

    @Override
    public Font titleFont(float size) {
        return ThemeFonts.get("Rye-Regular.ttf", Font.SERIF, Font.BOLD, size);
    }

    @Override
    public Font bodyFont(int style, float size) {
        String file = style == Font.BOLD ? "AlegreyaSans-Bold.ttf" : "AlegreyaSans-Regular.ttf";
        // Alegreya Sans is small for its size; one step bigger reads like Arial at that size.
        return ThemeFonts.get(file, Font.SANS_SERIF, style, size * 1.12f);
    }

    // ------------------------------------------------------------------ colours

    @Override
    public Color playerColor(PlayerColor color) {
        switch (color) {
            case RED:
                return new Color(184, 67, 47);
            case GREEN:
                return new Color(79, 122, 58);
            case YELLOW:
                return new Color(217, 166, 46);
            case BLUE:
            default:
                return new Color(47, 95, 138);
        }
    }

    @Override
    public Color playerLight(PlayerColor color) {
        Color c = playerColor(color);
        return new Color((c.getRed() + CREAM.getRed() * 2) / 3, (c.getGreen() + CREAM.getGreen() * 2) / 3,
                (c.getBlue() + CREAM.getBlue() * 2) / 3);
    }

    @Override
    public Color questionColor(QuestionLevel level) {
        switch (level) {
            case EASY:
                return new Color(92, 138, 62);
            case MEDIUM:
                return new Color(201, 148, 30);
            case HARD:
            default:
                return new Color(168, 58, 40);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Draws a carved edge: a dark outline, with light catching the bottom and right edges. */
    private static void carve(Graphics2D g, RoundRectangle2D r, float width) {
        g.setStroke(new BasicStroke(width));
        g.setColor(CARVE_DARK);
        g.draw(r);
        double arc = r.getArcWidth() / 2;
        g.setColor(CARVE_LIGHT);
        g.draw(new Line2D.Double(r.getX() + arc, r.getMaxY() + width, r.getMaxX() - arc, r.getMaxY() + width));
        g.draw(new Line2D.Double(r.getMaxX() + width, r.getY() + arc, r.getMaxX() + width, r.getMaxY() - arc));
        g.setStroke(new BasicStroke(1f));
    }

    /** A painted disc (or diamond) with a letter on it, for Question and Surprise squares. */
    private static void badge(Graphics2D g, Rectangle b, Color color, boolean diamond, String text) {
        double d = b.width * 0.62;
        double cx = b.getCenterX();
        double cy = b.getCenterY();
        Shape shape;
        if (diamond) {
            Path2D p = new Path2D.Double();
            p.moveTo(cx, cy - d / 2);
            p.lineTo(cx + d / 2, cy);
            p.lineTo(cx, cy + d / 2);
            p.lineTo(cx - d / 2, cy);
            p.closePath();
            shape = p;
        } else {
            shape = new Ellipse2D.Double(cx - d / 2, cy - d / 2, d, d);
        }
        g.setColor(color);
        g.fill(shape);
        g.setColor(DARK_BROWN);
        g.draw(shape);
        drawCentred(g, text, b, CREAM, 0.46);
    }

    private static void drawCentred(Graphics2D g, String text, Rectangle b, Color color, double size) {
        if (text == null || text.isEmpty()) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // "Dialog" is Java's logical font; it falls back to a font that has symbols like the star.
        g.setFont(new Font(Font.DIALOG, Font.BOLD, Math.max(9, (int) (b.width * size))));
        FontMetrics m = g.getFontMetrics();
        int x = b.x + (b.width - m.stringWidth(text)) / 2;
        int y = b.y + (b.height - m.getHeight()) / 2 + m.getAscent();
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    private static void withAlpha(Graphics2D g, float alpha, Runnable paint) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        paint.run();
        g.setComposite(old);
    }

    /**
     * Makes a 256 x 256 wood-grain tile: wavy lines along the board on a base colour.
     * A fixed seed gives the same grain every time the game runs.
     */
    private static TexturePaint grain(Color base, Color line, long seed) {
        int size = 256;
        BufferedImage tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tile.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(base);
        g.fillRect(0, 0, size, size);
        Random random = new Random(seed);
        for (int i = 0; i < 90; i++) {
            double y0 = random.nextDouble() * size;
            double phase = random.nextDouble() * Math.PI * 2;
            int alpha = 12 + random.nextInt(28);
            g.setColor(new Color(line.getRed(), line.getGreen(), line.getBlue(), alpha));
            g.setStroke(new BasicStroke(0.6f + random.nextFloat() * 1.6f));
            Path2D wave = new Path2D.Double();
            // whole waves over the tile width, so neighbouring tiles join without a seam
            for (int x = 0; x <= size; x += 8) {
                double y = y0 + Math.sin(x * Math.PI * 2 / size + phase) * 3;
                if (x == 0) {
                    wave.moveTo(x, y);
                } else {
                    wave.lineTo(x, y);
                }
            }
            g.draw(wave);
            g.translate(0, -size);
            g.draw(wave); // the part that leaves the bottom comes back at the top
            g.translate(0, size);
        }
        g.dispose();
        return new TexturePaint(tile, new Rectangle(0, 0, size, size));
    }
}
