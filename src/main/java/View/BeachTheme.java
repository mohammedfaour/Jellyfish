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
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * A sea-and-beach look (FR-UI-09): the board is sand on a blue sea, the squares are smooth
 * sand tiles, every castle has a little tide pool for the pieces with shells and starfish
 * in the corners, and the board lies in a frame of driftwood planks. The screens show a
 * sunny beach with palm trees.
 * The sand, the water and the planks are drawn once into small images and then repeated.
 */
public class BeachTheme implements Theme {

    public static final String ID = "beach";

    static final Color SAND = new Color(240, 219, 170);
    static final Color TILE = new Color(250, 238, 206);
    static final Color SEA = new Color(34, 132, 184);
    static final Color NAVY = new Color(22, 58, 92);
    static final Color FOAM = new Color(250, 252, 255);
    static final Color CORAL = new Color(232, 110, 80);
    static final Color SUNNY = new Color(250, 206, 76);
    private static final Color SHELL = new Color(244, 200, 182);
    private static final Color PURPLE = new Color(118, 82, 168);
    private static final Color DRIFTWOOD = new Color(198, 164, 116);
    private static final Color TILE_EDGE = new Color(170, 130, 70, 150);

    private static final TexturePaint SAND_TEXTURE = sand();
    private static final TexturePaint WATER_TEXTURE = water();
    private static final TexturePaint PLANK_TEXTURE = planks();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return "Sea and beach";
    }

    // ------------------------------------------------------------------ board parts

    @Override
    public void paintBackground(Graphics2D g, int width, int height) {
        g.setPaint(WATER_TEXTURE);
        g.fillRect(0, 0, width, height);
    }

    /** A beach towel in the player's colour with a tide pool, two shells and two starfish. */
    @Override
    public void paintCastle(Graphics2D g, PlayerColor color, Rectangle area, int cell) {
        g.setPaint(SAND_TEXTURE);
        g.fill(area);
        int gap = Math.max(2, cell / 8);
        Shape towel = new RoundRectangle2D.Double(area.x + gap, area.y + gap,
                area.width - 2 * gap, area.height - 2 * gap, cell * 0.8, cell * 0.8);
        Color body = playerColor(color);
        g.setColor(body);
        g.fill(towel);
        // towel stripes
        Graphics2D s = (Graphics2D) g.create();
        s.clip(towel);
        s.setColor(new Color(255, 255, 255, 70));
        for (int i = 0; i < 6; i += 2) {
            s.fill(new Rectangle.Double(area.x, area.y + gap + i * cell + cell * 0.15, area.width, cell * 0.35));
        }
        s.dispose();
        g.setColor(NAVY);
        g.setStroke(new BasicStroke(Math.max(1.5f, cell / 14f)));
        g.draw(towel);

        double cx = area.getCenterX();
        double cy = area.getCenterY();
        double r = cell * 1.75;
        Ellipse2D pool = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(new Color(120, 200, 220));
        g.fill(pool);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.3, cy - r * 0.3), (float) (r * 1.4),
                new float[] {0f, 1f}, new Color[] {new Color(170, 230, 240), new Color(40, 140, 190)}));
        g.fill(pool);
        g.setColor(FOAM);
        g.setStroke(new BasicStroke(Math.max(2f, cell / 9f)));
        g.draw(pool);
        g.setStroke(new BasicStroke(1f));
        for (int[] place : new int[][] {{2, 2}, {3, 2}, {2, 3}, {3, 3}}) {
            double hx = area.x + (place[0] + 0.5) * cell;
            double hy = area.y + (place[1] + 0.5) * cell;
            double hr = cell * 0.38;
            Ellipse2D spot = new Ellipse2D.Double(hx - hr, hy - hr, 2 * hr, 2 * hr);
            g.setColor(new Color(236, 214, 166));
            g.fill(spot);
            g.setColor(new Color(150, 120, 70, 140));
            g.draw(spot);
        }
        double inset = cell * 0.95;
        starfish(g, area.x + inset, area.y + inset, cell * 0.5, SUNNY);
        shell(g, area.getMaxX() - inset, area.y + inset, cell * 0.45);
        shell(g, area.x + inset, area.getMaxY() - inset, cell * 0.45);
        starfish(g, area.getMaxX() - inset, area.getMaxY() - inset, cell * 0.5, CORAL);
    }

    /** A smooth sand tile; special squares are painted tiles. */
    @Override
    public void paintSquare(Graphics2D g, SquareInfo square, Rectangle b) {
        g.setPaint(SAND_TEXTURE);
        g.fill(b);
        int inset = Math.max(2, b.width / 12);
        RoundRectangle2D tile = new RoundRectangle2D.Double(b.x + inset, b.y + inset,
                b.width - 2 * inset, b.height - 2 * inset, b.width / 4.0, b.width / 4.0);
        g.setColor(new Color(160, 120, 60, 60));
        g.fill(new RoundRectangle2D.Double(tile.getX() + 1, tile.getY() + 2, tile.getWidth(), tile.getHeight(),
                tile.getArcWidth(), tile.getArcHeight()));
        g.setColor(fill(square));
        g.fill(tile);
        g.setPaint(new GradientPaint((float) tile.getX(), (float) tile.getY(), new Color(255, 255, 255, 70),
                (float) tile.getX(), (float) tile.getCenterY(), new Color(255, 255, 255, 0)));
        g.fill(tile); // a little shine on the upper half; the lower half keeps its true colour
        g.setColor(TILE_EDGE);
        g.setStroke(new BasicStroke(Math.max(1f, b.width / 26f)));
        g.draw(tile);
        g.setStroke(new BasicStroke(1f));

        switch (square.kind()) {
            case QUESTION:
                ThemeArt.badge(g, b, questionColor(square.level()), NAVY, FOAM, false, "?");
                break;
            case SURPRISE:
                ThemeArt.badge(g, b, PURPLE, NAVY, FOAM, true, "!");
                break;
            case START:
                ThemeArt.drawCentred(g, square.symbol(), b, FOAM, 0.5);
                break;
            case PROTECTION:
                ThemeArt.drawCentred(g, square.symbol(), b, CORAL.darker(), 0.5);
                break;
            default:
                ThemeArt.drawCentred(g, square.symbol(), b, NAVY, 0.5);
                break;
        }
    }

    private Color fill(SquareInfo square) {
        switch (square.kind()) {
            case START:
                return playerColor(square.owner());
            case HOME:
                return ThemeArt.mix(playerColor(square.owner()), TILE, 0.25);
            case ARROW:
                return playerLight(square.owner());
            case PROTECTION:
                return SHELL;
            case QUESTION:
            case SURPRISE:
            case REGULAR:
            default:
                return TILE;
        }
    }

    @Override
    public void paintCentreTriangle(Graphics2D g, PlayerColor color, Polygon triangle) {
        g.setColor(playerColor(color));
        g.fillPolygon(triangle);
        g.setPaint(new GradientPaint(0, (float) triangle.getBounds().getY(), new Color(255, 255, 255, 60),
                0, (float) triangle.getBounds().getMaxY(), new Color(255, 255, 255, 0)));
        g.fillPolygon(triangle);
        g.setColor(NAVY);
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(triangle);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public void paintSymbol(Graphics2D g, String symbol, Rectangle bounds) {
        ThemeArt.drawCentred(g, symbol, bounds, FOAM, 0.5);
    }

    @Override
    public void paintPiece(Graphics2D g, PlayerColor color, Rectangle b, boolean highlighted) {
        ThemeArt.pawn(g, playerColor(color), b, highlighted, NAVY, SUNNY, new Color(90, 60, 20));
    }

    /** A Double Block: a navy frame with a white rope line, seen on any tile. */
    @Override
    public void paintDoubleBlock(Graphics2D g, Rectangle b) {
        float frame = Math.max(3, b.width / 8f);
        RoundRectangle2D outer = new RoundRectangle2D.Double(b.x + frame / 2, b.y + frame / 2,
                b.width - frame, b.height - frame, b.width / 4.0, b.width / 4.0);
        g.setStroke(new BasicStroke(frame));
        g.setColor(NAVY);
        g.draw(outer);
        g.setStroke(new BasicStroke(Math.max(1.5f, frame / 3), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] {frame * 0.9f, frame * 0.6f}, 0f));
        g.setColor(FOAM);
        g.draw(outer);
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------ game screen

    /** The board lies on a frame of driftwood planks, with foam where it meets the sea. */
    @Override
    public void paintBoardFrame(Graphics2D g, Rectangle board) {
        int frame = Math.max(12, board.width / 40);
        Rectangle outer = new Rectangle(board.x - frame, board.y - frame,
                board.width + 2 * frame, board.height + 2 * frame);
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(6f));
        g.draw(new RoundRectangle2D.Double(outer.x - 5, outer.y - 5, outer.width + 10, outer.height + 10, 26, 26));
        g.setColor(new Color(10, 40, 70, 110));
        g.fill(new RoundRectangle2D.Double(outer.x + 6, outer.y + 10, outer.width, outer.height, 18, 18));
        g.setPaint(PLANK_TEXTURE);
        g.fill(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 18, 18));
        g.setColor(new Color(110, 80, 45));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(outer.x, outer.y, outer.width, outer.height, 18, 18));
        g.setStroke(new BasicStroke(1f));
        g.setPaint(SAND_TEXTURE);
        g.fill(board);
    }

    /** A white die with navy dots; the Boost die is sunny yellow. */
    @Override
    public void paintDie(Graphics2D g, Rectangle bounds, int value, boolean multiplier) {
        DieDrawing.paint(g, bounds, value, multiplier, multiplier ? SUNNY : FOAM,
                NAVY, NAVY, titleFont(bounds.height * 0.5f), 4);
    }

    // ------------------------------------------------------------------ screens

    /** A sunny beach with palm trees (made for this game), a little darker at the edges. */
    @Override
    public void paintScreen(Graphics2D g, int width, int height) {
        g.setPaint(WATER_TEXTURE);
        g.fillRect(0, 0, width, height);
        ThemeImages.get("beach.jpg").ifPresent(image -> ThemeImages.drawCover(g, image, width, height));
        ThemeArt.vignette(g, width, height, new Color(5, 30, 55), 90, 185);
    }

    /** A white card with a sea-blue rim, a shadow and a small wave along the bottom. */
    @Override
    public void paintPanel(Graphics2D g, Rectangle b) {
        int shadow = 6;
        RoundRectangle2D card = new RoundRectangle2D.Double(b.x + 1, b.y + 1, b.width - 3,
                b.height - shadow - 2, 20, 20);
        g.setColor(new Color(10, 50, 80, 160));
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + shadow + 1, b.width - 3, b.height - shadow - 2, 20, 20));
        g.setColor(panelBackground());
        g.fill(card);
        Graphics2D w = (Graphics2D) g.create();
        w.clip(card);
        double base = b.y + b.height - shadow - 14;
        Path2D wave = new Path2D.Double();
        wave.moveTo(b.x, base);
        for (int x = 0; x <= b.width; x += 4) {
            wave.lineTo(b.x + x, base + Math.sin(x / 14.0) * 3);
        }
        wave.lineTo(b.x + b.width, b.y + b.height);
        wave.lineTo(b.x, b.y + b.height);
        wave.closePath();
        w.setColor(new Color(120, 200, 225, 120));
        w.fill(wave);
        w.dispose();
        g.setColor(SEA);
        g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(b.x + 2.5, b.y + 2.5, b.width - 6, b.height - shadow - 5, 18, 18));
        g.setStroke(new BasicStroke(1f));
    }

    /** A rounded button: coral for the main action, white for the others. */
    @Override
    public void paintButton(Graphics2D g, Rectangle b, boolean primary, ButtonState state) {
        int depth = state == ButtonState.PRESSED ? 1 : 4;
        int top = state == ButtonState.PRESSED ? 3 : 0;
        double w = b.width - 3;
        double h = b.height - 6;
        g.setColor(NAVY);
        g.fill(new RoundRectangle2D.Double(b.x + 1, b.y + top + depth + 1, w, h, h, h));
        Color face = primary ? new Color(222, 92, 64) : FOAM;
        if (state == ButtonState.HOVER) {
            face = primary ? CORAL : new Color(226, 244, 250);
        } else if (state == ButtonState.DISABLED) {
            face = new Color(210, 214, 218);
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(b.x + 1, b.y + top + 1, w, h, h, h);
        g.setColor(face);
        g.fill(body);
        g.setColor(NAVY);
        g.setStroke(new BasicStroke(2f));
        g.draw(body);
        g.setStroke(new BasicStroke(1f));
    }

    @Override
    public Color buttonText(boolean primary, ButtonState state) {
        if (state == ButtonState.DISABLED) {
            return new Color(120, 126, 132);
        }
        return primary ? FOAM : NAVY;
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
        return FOAM;
    }

    @Override
    public Color fieldBorder() {
        return SEA;
    }

    @Override
    public Color panelBackground() {
        return new Color(253, 248, 236);
    }

    @Override
    public Color panelText() {
        return NAVY;
    }

    @Override
    public Color errorText() {
        return new Color(180, 40, 30);
    }

    @Override
    public Color accent() {
        return SEA;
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
                return new Color(214, 72, 58);
            case GREEN:
                return new Color(46, 150, 96);
            case YELLOW:
                return new Color(238, 180, 30);
            case BLUE:
            default:
                return new Color(30, 104, 176);
        }
    }

    @Override
    public Color playerLight(PlayerColor color) {
        return ThemeArt.mix(playerColor(color), TILE, 0.62);
    }

    @Override
    public Color questionColor(QuestionLevel level) {
        switch (level) {
            case EASY:
                return new Color(52, 150, 96);
            case MEDIUM:
                return new Color(226, 158, 26);
            case HARD:
            default:
                return new Color(200, 64, 50);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** A five-armed starfish centred on (x, y). */
    private static void starfish(Graphics2D g, double x, double y, double r, Color color) {
        Path2D p = new Path2D.Double();
        for (int k = 0; k < 10; k++) {
            double rr = k % 2 == 0 ? r : r * 0.42;
            double a = -Math.PI / 2 + k * Math.PI / 5;
            if (k == 0) {
                p.moveTo(x + rr * Math.cos(a), y + rr * Math.sin(a));
            } else {
                p.lineTo(x + rr * Math.cos(a), y + rr * Math.sin(a));
            }
        }
        p.closePath();
        g.setColor(color);
        g.fill(p);
        g.setColor(new Color(120, 60, 30, 160));
        g.draw(p);
    }

    /** A scallop shell standing on (x, y). */
    private static void shell(Graphics2D g, double x, double y, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y + r * 0.7);
        p.lineTo(x - r, y - r * 0.1);
        p.quadTo(x, y - r * 1.3, x + r, y - r * 0.1);
        p.closePath();
        g.setColor(new Color(255, 236, 220));
        g.fill(p);
        g.setColor(new Color(200, 150, 120));
        for (int k = -2; k <= 2; k++) {
            g.draw(new Line2D.Double(x, y + r * 0.7, x + k * r * 0.42, y - r * 0.55 + Math.abs(k) * r * 0.18));
        }
        g.draw(p);
    }

    /** Sand: a warm base colour with fine light and dark grains. */
    private static TexturePaint sand() {
        int size = 128;
        return ThemeArt.texture(size, g -> {
            g.setColor(SAND);
            g.fillRect(0, 0, size, size);
            Random random = new Random(21);
            for (int i = 0; i < 1400; i++) {
                double x = random.nextDouble() * size;
                double y = random.nextDouble() * size;
                double r = 0.4 + random.nextDouble() * 0.9;
                g.setColor(random.nextBoolean() ? new Color(255, 248, 225, 120)
                        : new Color(170, 130, 70, 40 + random.nextInt(60)));
                ThemeArt.wrapped(g, size, () -> g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r)));
            }
        });
    }

    /** Sea water around the board: blue with light wave lines that join from tile to tile. */
    private static TexturePaint water() {
        int size = 160;
        return ThemeArt.texture(size, g -> {
            g.setColor(SEA);
            g.fillRect(0, 0, size, size);
            Random random = new Random(4);
            for (int i = 0; i < 28; i++) {
                double y0 = random.nextDouble() * size;
                double x0 = random.nextDouble() * size;
                double len = 20 + random.nextDouble() * 30;
                g.setStroke(new BasicStroke(1.2f + random.nextFloat() * 1.5f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.setColor(new Color(220, 245, 255, 50 + random.nextInt(70)));
                Path2D wave = new Path2D.Double();
                wave.moveTo(x0, y0);
                for (double t = 0; t <= len; t += 3) {
                    wave.lineTo(x0 + t, y0 + Math.sin(t / len * Math.PI * 2) * 2.5);
                }
                ThemeArt.wrapped(g, size, () -> g.draw(wave));
            }
        });
    }

    /** Driftwood planks with seams and a little grain. */
    private static TexturePaint planks() {
        int size = 96;
        return ThemeArt.texture(size, g -> {
            g.setColor(DRIFTWOOD);
            g.fillRect(0, 0, size, size);
            Random random = new Random(8);
            for (int i = 0; i < 60; i++) {
                double y = random.nextDouble() * size;
                double x = random.nextDouble() * size;
                double len = 12 + random.nextDouble() * 30;
                g.setColor(new Color(120, 90, 55, 40 + random.nextInt(50)));
                g.setStroke(new BasicStroke(0.8f));
                ThemeArt.wrapped(g, size, () -> g.draw(new Line2D.Double(x, y, x + len, y)));
            }
            g.setColor(new Color(110, 80, 45, 170));
            g.setStroke(new BasicStroke(2f));
            for (int y = 0; y < size; y += 24) {
                g.draw(new Line2D.Double(0, y, size, y));
            }
            g.draw(new Line2D.Double(size / 2.0, 0, size / 2.0, 24));
            g.draw(new Line2D.Double(size / 4.0, 24, size / 4.0, 48));
            g.draw(new Line2D.Double(size * 0.8, 48, size * 0.8, 72));
            g.draw(new Line2D.Double(size * 0.35, 72, size * 0.35, 96));
        });
    }
}
