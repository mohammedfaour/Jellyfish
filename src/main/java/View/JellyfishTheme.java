package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The theme of our group, Jellyfish (bonus, FR-UI-09): a calm board deep under water. The
 * squares are smooth sea glass, every castle is a round cave with corals in its corners, and
 * the playing pieces are jellyfish in the colours of the players ({@link JellyfishArt}).
 * <p>
 * The jellyfish are pictures, everything else is drawn in code. The water behind the screens is drawn once for a window size
 * and then kept as a picture.
 */
public class JellyfishTheme implements Theme {

    public static final String ID = "jellyfish";

    static final Color DEEP = new Color(8, 34, 56);
    static final Color WATER = new Color(16, 66, 92);
    static final Color GLASS = new Color(52, 112, 130);
    static final Color FOAM = new Color(226, 246, 246);
    static final Color INK = new Color(10, 40, 62);
    private static final Color GLASS_EDGE = new Color(150, 214, 216, 120);
    private static final Color SAFE = new Color(64, 150, 150);
    private static final Color PURPLE = new Color(146, 104, 214);

    private static final TexturePaint SEA_BED = seaBed();

    private BufferedImage screen;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Jellyfish";
    }

    // ------------------------------------------------------------------ board parts

    @Override
    public void paintBackground(Graphics2D g, int width, int height) {
        g.setPaint(SEA_BED);
        g.fillRect(0, 0, width, height);
    }

    /** A bed in the player's colour with a dark round cave for the pieces, and corals around it. */
    @Override
    public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        g.setPaint(SEA_BED);
        g.fill(area);
        int gap = Math.max(2, cell / 8);
        Shape bed = new RoundRectangle2D.Double(area.x + gap, area.y + gap,
                area.width - 2 * gap, area.height - 2 * gap, cell * 1.2, cell * 1.2);
        Color body = playerColor(color);
        Color deep = ThemeArt.mix(body, DEEP, 0.52);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(area.getCenterX(), area.getCenterY()),
                (float) (area.width * 0.68), new float[] {0.35f, 1f},
                new Color[] {ThemeArt.mix(body, DEEP, 0.18), deep}));
        g.fill(bed);
        g.setColor(ThemeArt.mix(body, FOAM, 0.35));
        g.setStroke(new BasicStroke(Math.max(1.5f, cell / 14f)));
        g.draw(bed);

        double inset = cell * 0.98;
        coral(g, area.x + inset, area.y + inset, cell * 0.62, ThemeArt.mix(body, FOAM, 0.28));
        bubbles(g, area.getMaxX() - inset, area.y + inset, cell * 0.5);
        bubbles(g, area.x + inset, area.getMaxY() - inset, cell * 0.5);
        coral(g, area.getMaxX() - inset, area.getMaxY() - inset, cell * 0.62, ThemeArt.mix(body, FOAM, 0.28));

        double cx = area.getCenterX();
        double cy = area.getCenterY();
        double r = cell * 1.75;
        Ellipse2D cave = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r, new float[] {0f, 0.75f, 1f},
                new Color[] {new Color(30, 92, 116), WATER, DEEP}));
        g.fill(cave);
        g.setColor(ThemeArt.withAlpha(ThemeArt.mix(body, FOAM, 0.55), 220));
        g.setStroke(new BasicStroke(Math.max(2f, cell / 11f)));
        g.draw(cave);
        g.setStroke(new BasicStroke(Math.max(1f, cell / 26f)));
        for (int[] place : new int[][] {{2, 2}, {3, 2}, {2, 3}, {3, 3}}) {
            double hx = area.x + (place[0] + 0.5) * cell;
            double hy = area.y + (place[1] + 0.5) * cell;
            double hr = cell * 0.38;
            Ellipse2D spot = new Ellipse2D.Double(hx - hr, hy - hr, 2 * hr, 2 * hr);
            g.setColor(new Color(6, 28, 48, 150));
            g.fill(spot);
            g.setColor(GLASS_EDGE);
            g.draw(spot);
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** A piece of sea glass; special squares shine in their own colour. */
    @Override
    public void paintSquare(Graphics2D g, SquareInfo square, Rectangle b) {
        g.setPaint(SEA_BED);
        g.fill(b);
        double inset = Math.max(1, b.width / 16.0);
        RoundRectangle2D tile = new RoundRectangle2D.Double(b.x + inset, b.y + inset,
                b.width - 2 * inset, b.height - 2 * inset, b.width * 0.36, b.width * 0.36);
        g.setColor(fill(square));
        g.fill(tile);
        g.setPaint(new GradientPaint((float) tile.getX(), (float) tile.getY(), new Color(255, 255, 255, 62),
                (float) tile.getX(), (float) tile.getCenterY(), new Color(255, 255, 255, 0)));
        g.fill(tile); // light from above; the lower half keeps its true colour
        g.setColor(GLASS_EDGE);
        g.setStroke(new BasicStroke(Math.max(1f, b.width / 28f)));
        g.draw(tile);
        g.setStroke(new BasicStroke(1f));
        switch (square.kind()) {
            case QUESTION -> ThemeArt.badge(g, b, questionColor(square.level()), FOAM, FOAM, false, "?");
            case SURPRISE -> ThemeArt.badge(g, b, PURPLE, FOAM, FOAM, true, "!");
            default -> ThemeArt.drawCentred(g, square.symbol(), b, FOAM, 0.5);
        }
    }

    private Color fill(SquareInfo square) {
        return switch (square.kind()) {
            case START -> playerColor(square.owner());
            case HOME -> ThemeArt.mix(playerColor(square.owner()), DEEP, 0.22);
            case ARROW -> ThemeArt.mix(playerColor(square.owner()), GLASS, 0.5);
            case PROTECTION -> SAFE;
            default -> GLASS;
        };
    }

    @Override
    public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        g.setColor(ThemeArt.mix(playerColor(color), DEEP, 0.12));
        g.fillPolygon(triangle);
        g.setColor(ThemeArt.withAlpha(FOAM, 170));
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(triangle);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        ThemeArt.drawCentred(g, symbol, bounds, FOAM, 0.5);
    }

    /** A jellyfish in the player's colour instead of a pawn. */
    @Override
    public void paintPiece(Graphics2D g, PlayerColor color, Rectangle b, boolean highlighted) {
        JellyfishArt.piece(g, color, playerColor(color), b, highlighted);
    }

    /** A Double Block: a dark frame with a line of pearls. */
    @Override
    public void paintDoubleBlock(Graphics2D g, Rectangle b) {
        float frame = Math.max(3, b.width / 8f);
        RoundRectangle2D outer = new RoundRectangle2D.Double(b.x + frame / 2, b.y + frame / 2,
                b.width - frame, b.height - frame, b.width / 3.0, b.width / 3.0);
        g.setStroke(new BasicStroke(frame));
        g.setColor(DEEP);
        g.draw(outer);
        g.setStroke(new BasicStroke(Math.max(2f, frame * 0.55f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] {0.1f, frame * 0.95f}, 0f));
        g.setColor(FOAM);
        g.draw(outer);
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------ game screen

    /** The board lies in dark stone with a soft line of light and a pearl in every corner. */
    @Override
    public void paintBoardFrame(Graphics2D g, Rectangle board) {
        int frame = Math.max(12, board.width / 40);
        RoundRectangle2D outer = new RoundRectangle2D.Double(board.x - frame, board.y - frame,
                board.width + 2 * frame, board.height + 2 * frame, frame * 1.6, frame * 1.6);
        g.setColor(new Color(0, 12, 24, 130));
        g.fill(new RoundRectangle2D.Double(outer.getX() + 3, outer.getY() + 5, outer.getWidth(), outer.getHeight(),
                frame * 1.6, frame * 1.6));
        g.setPaint(new GradientPaint(0, (float) outer.getY(), new Color(34, 84, 104),
                0, (float) outer.getMaxY(), DEEP));
        g.fill(outer);
        g.setColor(new Color(120, 210, 214, 170));
        g.setStroke(new BasicStroke(2f));
        g.draw(outer);
        g.setStroke(new BasicStroke(1f));
        g.setPaint(SEA_BED);
        g.fill(board);
        double r = frame * 0.42;
        for (double x : new double[] {board.x - frame / 2.0, board.getMaxX() + frame / 2.0}) {
            for (double y : new double[] {board.y - frame / 2.0, board.getMaxY() + frame / 2.0}) {
                g.setPaint(new RadialGradientPaint(new Point2D.Double(x - r * 0.35, y - r * 0.35), (float) (r * 1.6),
                        new float[] {0f, 1f}, new Color[] {Color.WHITE, new Color(150, 176, 196)}));
                g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
            }
        }
    }

    /** A die of pearl; the Boost dice are lit like a jellyfish. */
    @Override
    public void paintDie(Graphics2D g, Rectangle bounds, int value, boolean multiplier) {
        DieDrawing.paint(g, bounds, value, multiplier, multiplier ? new Color(196, 176, 244) : new Color(238, 246, 248),
                INK, INK, bodyFont(Font.BOLD, bounds.height * 0.5f), 0);
    }

    // ------------------------------------------------------------------ screens

    @Override
    public void paintScreen(Graphics2D g, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (screen == null || screen.getWidth() != width || screen.getHeight() != height) {
            screen = underWater(width, height);
        }
        g.drawImage(screen, 0, 0, null);
    }

    /** Deep water with rays of light, bubbles, a few far jellyfish, and plants at the bottom. */
    private BufferedImage underWater(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(30, 112, 136), 0, height, new Color(6, 26, 46)));
        g.fillRect(0, 0, width, height);
        Random random = new Random(7);
        for (int i = 0; i < 7; i++) {
            double x = width * (0.05 + 0.15 * i + 0.05 * random.nextDouble());
            double wide = width * (0.03 + 0.05 * random.nextDouble());
            Path2D ray = new Path2D.Double();
            ray.moveTo(x, 0);
            ray.lineTo(x + wide, 0);
            ray.lineTo(x + wide * 2.6 - width * 0.12, height * 0.85);
            ray.lineTo(x - width * 0.16, height * 0.85);
            ray.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(190, 244, 240, 22), 0, height * 0.85f,
                    new Color(190, 244, 240, 0)));
            g.fill(ray);
        }
        double unit = Math.min(width, height) / 100.0;
        PlayerColor[] colours = {PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW,
            PlayerColor.BLUE, PlayerColor.RED};
        double[][] places = {{0.07, 0.30, 17, -0.2}, {0.93, 0.22, 20, 0.25}, {0.05, 0.68, 10, 0.3},
            {0.95, 0.63, 11, -0.25}, {0.79, 0.07, 7, 0.1}, {0.22, 0.10, 8, -0.3}};
        for (int i = 0; i < places.length; i++) {
            JellyfishArt.drifting(g, colours[i], playerColor(colours[i]), places[i][0] * width, places[i][1] * height,
                    places[i][2] * unit, 0.42f, places[i][3]);
        }
        for (int i = 0; i < 46; i++) {
            double r = unit * (0.25 + 0.9 * random.nextDouble() * random.nextDouble());
            bubble(g, random.nextDouble() * width, random.nextDouble() * height * 0.92, r, 70);
        }
        Path2D floor = new Path2D.Double();
        floor.moveTo(0, height);
        for (int x = 0; x <= width + 8; x += 8) {
            floor.lineTo(x, height * 0.93 + unit * 1.6 * Math.sin(x / (unit * 19)) + unit * Math.sin(x / (unit * 7)));
        }
        floor.lineTo(width, height);
        floor.closePath();
        for (int i = 0; i < 34; i++) {
            double x = width * random.nextDouble();
            double edge = Math.abs(x / width - 0.5) * 2;      // tall at the sides, low in the middle
            weed(g, x, height * 0.97, unit * (5 + 24 * edge * edge * (0.5 + random.nextDouble())),
                    random.nextDouble() * 6, unit, new Color(14, 74 + random.nextInt(34), 84, 190));
        }
        g.setColor(new Color(8, 38, 54));
        g.fill(floor);
        g.dispose();
        return image;
    }

    private static void weed(Graphics2D g, double x, double y, double tall, double phase, double unit, Color color) {
        Path2D leaf = new Path2D.Double();
        int steps = 14;
        for (int side = 1; side >= -1; side -= 2) {
            for (int i = 0; i <= steps; i++) {
                double up = side > 0 ? i / (double) steps : 1 - i / (double) steps;
                double px = x + Math.sin(phase + up * 4) * unit * 1.6 * up + side * unit * 0.75 * (1 - up);
                if (side > 0 && i == 0) {
                    leaf.moveTo(px, y);
                } else {
                    leaf.lineTo(px, y - tall * up);
                }
            }
        }
        leaf.closePath();
        g.setColor(color);
        g.fill(leaf);
    }

    /** A pale card, like the inside of a shell. */
    @Override
    public void paintPanel(Graphics2D g, Rectangle b) {
        int shadow = 6;
        g.setColor(new Color(0, 14, 28, 120));
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + shadow + 1, b.width - 3, b.height - shadow - 2, 26, 26));
        RoundRectangle2D card = new RoundRectangle2D.Double(b.x + 2, b.y + 2, b.width - 5, b.height - shadow - 4,
                24, 24);
        g.setColor(panelBackground());
        g.fill(card);
        Graphics2D w = (Graphics2D) g.create();
        w.clip(card);
        bubble(w, b.x + b.width - 22, b.y + 20, 8, 110);
        bubble(w, b.x + b.width - 38, b.y + 14, 4, 110);
        bubble(w, b.x + b.width - 15, b.y + 38, 4, 110);
        w.dispose();
        g.setColor(GLASS);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(card);
        g.setStroke(new BasicStroke(1f));
    }

    /** A round button: violet light for the main action, pale for the others. */
    @Override
    public void paintButton(Graphics2D g, Rectangle b, boolean primary, ButtonState state) {
        int depth = state == ButtonState.PRESSED ? 1 : 4;
        int top = state == ButtonState.PRESSED ? 3 : 0;
        double w = b.width - 3;
        double h = b.height - 6;
        g.setColor(DEEP);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + top + depth + 1, w, h, h, h));
        Color face = primary ? new Color(112, 78, 190) : FOAM;
        if (state == ButtonState.HOVER) {
            face = primary ? new Color(132, 98, 212) : new Color(200, 236, 238);
        } else if (state == ButtonState.DISABLED) {
            face = new Color(176, 198, 204);
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(b.x + 1, b.y + top + 1, w, h, h, h);
        g.setColor(face);
        g.fill(body);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public Color buttonText(boolean primary, ButtonState state) {
        if (state == ButtonState.DISABLED) {
            return new Color(88, 108, 118);
        }
        return primary ? Color.WHITE : INK;
    }

    @Override
    public int pressedTextShift() {
        return 3;
    }

    @Override
    public Color screenText() {
        return FOAM;
    }

    @Override
    public Color fieldBackground() {
        return Color.WHITE;
    }

    @Override
    public Color fieldBorder() {
        return GLASS;
    }

    @Override
    public Color panelBackground() {
        return new Color(230, 243, 244);
    }

    @Override
    public Color panelText() {
        return INK;
    }

    @Override
    public Color errorText() {
        return new Color(176, 32, 56);
    }

    @Override
    public Color accent() {
        return new Color(112, 78, 190);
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
        return switch (color) {
            case RED -> new Color(228, 62, 84);
            case GREEN -> new Color(40, 172, 104);
            case YELLOW -> new Color(244, 186, 44);
            case BLUE -> new Color(52, 122, 232);
        };
    }

    @Override
    public Color playerLight(PlayerColor color) {
        return ThemeArt.mix(playerColor(color), panelBackground(), 0.6);
    }

    @Override
    public Color questionColor(QuestionLevel level) {
        return switch (level) {
            case EASY -> new Color(36, 150, 96);
            case MEDIUM -> new Color(214, 142, 20);
            case HARD -> new Color(206, 50, 66);
        };
    }

    // ------------------------------------------------------------------ helpers

    private static void bubble(Graphics2D g, double x, double y, double r, int alpha) {
        g.setColor(new Color(200, 244, 246, alpha / 3));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setColor(new Color(160, 222, 228, alpha));
        g.setStroke(new BasicStroke((float) Math.max(0.8, r / 7)));
        g.draw(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        double s = r * 0.24;
        g.setColor(new Color(255, 255, 255, Math.min(255, alpha * 2)));
        g.fill(new Ellipse2D.Double(x - r * 0.45 - s, y - r * 0.45 - s, 2 * s, 2 * s));
    }

    private static void bubbles(Graphics2D g, double x, double y, double r) {
        bubble(g, x - r * 0.25, y + r * 0.3, r * 0.52, 150);
        bubble(g, x + r * 0.5, y - r * 0.15, r * 0.32, 150);
        bubble(g, x - r * 0.05, y - r * 0.65, r * 0.22, 150);
    }

    /** A little coral with round branches, standing on (x, y + r). */
    private static void coral(Graphics2D g, double x, double y, double r, Color color) {
        g.setStroke(new BasicStroke((float) Math.max(1.5, r * 0.2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(color);
        double[][] branches = {{0, 0.8, 0, -0.8}, {0, 0.45, -0.6, -0.1}, {-0.6, -0.1, -0.62, -0.6},
            {0, 0.2, 0.56, -0.2}, {0.56, -0.2, 0.6, -0.7}, {-0.02, -0.25, -0.26, -0.68}};
        for (double[] line : branches) {
            g.draw(new java.awt.geom.Line2D.Double(x + line[0] * r, y + line[1] * r, x + line[2] * r, y + line[3] * r));
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** The bottom of the sea: dark blue with soft, pale ripples of light. */
    private static TexturePaint seaBed() {
        int size = 160;
        return ThemeArt.texture(size, g -> {
            g.setColor(WATER);
            g.fillRect(0, 0, size, size);
            Random random = new Random(12);
            for (int i = 0; i < 26; i++) {
                double x = random.nextDouble() * size;
                double y = random.nextDouble() * size;
                double wide = 14 + random.nextDouble() * 22;
                double high = 6 + random.nextDouble() * 12;
                g.setColor(new Color(130, 214, 220, 14 + random.nextInt(18)));
                g.setStroke(new BasicStroke(1.4f + random.nextFloat()));
                ThemeArt.wrapped(g, size, () -> g.draw(new Ellipse2D.Double(x - wide / 2, y - high / 2, wide, high)));
            }
        });
    }
}
