package View;

import Model.Board;
import Model.BoardFactory;
import Model.Difficulty;
import Model.HomeSquare;
import Model.PlayerColor;
import Model.Square;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * The real Easy board of a theme on a slow turntable, with pieces standing on it and the
 * chosen die in front (bonus, FR-UI-09). {@link BoardView} draws the flat board once; then
 * every pixel of the picture looks up the place on that board that it shows.
 * The board turns only while it is on the screen.
 */
class BoardStage extends JComponent {

    private static final long serialVersionUID = 1L;
    /** The size of a cell and the room for the frame on the flat board, in pixels. */
    private static final int CELL = 44;
    private static final int ROOM = 24;
    /** How steeply the camera looks down, and how far away it is (half a board is 1). */
    private static final double PITCH = Math.toRadians(47);
    private static final double DISTANCE = 3.6;
    /** The thickness of the board. */
    private static final double THICK = 0.075;
    /** The size of the picture of a piece in pixels, and the height of its foot as a part of it. */
    private static final int FIGURE = 160;
    private static final double FOOT = 0.19;
    private static final double TURN_SECONDS = 48;
    /** Where pieces stand: progress of each colour, or -1 - n for place n of the castle. */
    private static final int[][] STANDING = {{6, 27, -1, -2}, {3, 19, -1, -3}, {9, 52, -2, -4}, {14, 33, -1, -4}};

    private record Look(BufferedImage board, int[] pixels, Map<PlayerColor, Figure> pieces, Color edge) { }

    /** A piece without its shadow, and where the middle of its foot is (0 = top of the picture, 1 = bottom). */
    record Figure(BufferedImage image, double foot) { }

    private record Standing(PlayerColor color, double x, double y) { }

    private final Map<String, Look> looks = new HashMap<>();
    private final List<Standing> standing = new ArrayList<>();
    private final Board board = BoardFactory.createEasy(new Random(9));
    private final BoardLayout layout = BoardLayout.forDifficulty(Difficulty.EASY);
    private final int side = CELL * layout.getGridSize() + 2 * ROOM;
    private Theme theme;
    private DiceDesign dice = DiceDesign.CLASSIC;
    private double angle = Math.toRadians(28);
    private BufferedImage picture;
    private final Timer timer = new Timer(20, e -> turn());
    private long last;

    BoardStage() {
        setPreferredSize(new Dimension(500, 460));
        setMinimumSize(new Dimension(200, 200));
        for (PlayerColor color : PlayerColor.values()) {
            for (int where : STANDING[color.ordinal()]) {
                Point p;
                if (where < 0) {
                    Point corner = layout.castleCorner(color);
                    int[] place = BoardView.CASTLE_PLACES[-1 - where];
                    p = new Point(corner.x + place[0], corner.y + place[1]);
                } else {
                    Square square = board.getSquareAtProgress(color, where);
                    p = square instanceof HomeSquare home ? layout.homeCell(home.getColor(), home.getIndex())
                            : layout.routeCell(square.getIndex());
                }
                standing.add(new Standing(color, toWorld((p.x + 0.5) * CELL + ROOM), toWorld((p.y + 0.5) * CELL + ROOM)));
            }
        }
    }

    private double toWorld(double pixel) {
        return pixel / side * 2 - 1;
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        repaint();
    }

    void setDice(DiceDesign dice) {
        this.dice = dice;
        repaint();
    }

    /** @param angle how far the board is turned, in radians */
    void setAngle(double angle) {
        this.angle = angle;
        repaint();
    }

    /** @return true while the board turns */
    boolean isTurning() {
        return timer.isRunning();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        last = System.nanoTime();
        timer.start();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void turn() {
        long now = System.nanoTime();
        if (isShowing()) {
            setAngle(angle + Math.min(0.1, (now - last) / 1e9) * 2 * Math.PI / TURN_SECONDS);
        }
        last = now;
    }

    private Look look() {
        return looks.computeIfAbsent(theme.id(), id -> {
            // A manager with only this theme: the theme of the game does not change, and no file is read.
            BoardView view = new BoardView(new ThemeManager(List.of(theme), Path.of("no-such-settings-file")));
            view.board = board;
            view.layout = layout;
            BufferedImage flat = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = flat.createGraphics();
            hints(g);
            g.translate(ROOM, ROOM);
            view.paintBoard(g, CELL, false);
            g.dispose();
            Map<PlayerColor, Figure> pieces = new HashMap<>();
            for (PlayerColor color : PlayerColor.values()) {
                pieces.put(color, figure(theme, color));
            }
            Color edge = edgeColor(flat.getRGB(side / 2, ROOM - 8));
            return new Look(flat, ((DataBufferInt) flat.getRaster().getDataBuffer()).getData(), pieces, edge);
        });
    }

    /** The side of a very dark board would not be seen, so it is made lighter. */
    private static Color edgeColor(int rgb) {
        Color c = new Color(rgb | 0xff000000);
        int most = Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()));
        double k = most < 130 ? 130.0 / Math.max(20, most) : 1;
        return new Color(Math.min(255, (int) (c.getRed() * k)), Math.min(255, (int) (c.getGreen() * k)),
                Math.min(255, (int) (c.getBlue() * k)));
    }

    private static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private double focal;
    private double midX;
    private double midY;

    /** @return x, y on the screen and the size of one unit there */
    private double[] project(double bx, double by, double z) {
        double x = bx * Math.cos(angle) - by * Math.sin(angle);
        double y = bx * Math.sin(angle) + by * Math.cos(angle);
        double depth = DISTANCE - y * Math.cos(PITCH) - z * Math.sin(PITCH);
        double k = focal / depth;
        return new double[] {midX + x * k, midY + (y * Math.sin(PITCH) - z * Math.cos(PITCH)) * k, k};
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (theme == null || getWidth() < 50 || getHeight() < 50) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        hints(g);
        AffineTransform t = g.getTransform();
        double scale = Math.min(Math.max(1, Math.min(2, t.getScaleX())), 1000.0 / Math.max(getWidth(), getHeight()));
        int w = (int) Math.round(getWidth() * scale);
        int h = (int) Math.round(getHeight() * scale);
        if (picture == null || picture.getWidth() != w || picture.getHeight() != h) {
            picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        }
        Look look = look();
        double size = Math.min(w, h * 1.2);
        focal = size * 1.25;
        midX = w / 2.0;
        midY = h * 0.44;
        Graphics2D p = picture.createGraphics();
        hints(p);
        p.setComposite(AlphaComposite.Clear);
        p.fillRect(0, 0, w, h);
        p.setComposite(AlphaComposite.SrcOver);
        // the shadow under the board
        double r = focal / DISTANCE * 1.62;
        Graphics2D s = (Graphics2D) p.create();
        s.translate(midX, midY + r * 0.17);
        s.scale(1, 0.72);
        s.setPaint(new RadialGradientPaint(0, 0, (float) r, new float[] {0.45f, 1f},
                new Color[] {new Color(0, 0, 0, 150), new Color(0, 0, 0, 0)}));
        s.fill(new Ellipse2D.Double(-r, -r, 2 * r, 2 * r));
        s.dispose();
        sides(p, look.edge);
        top(look, w, h);
        pieces(p, look);
        p.dispose();
        g.drawImage(picture, 0, 0, getWidth(), getHeight(), null);
        int die = Math.max(44, Math.min(70, getHeight() / 8));
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(getWidth() / 2.0 - die * 0.62, getHeight() - die * 0.3, die * 1.24, die * 0.28));
        dice.paint(g, new Rectangle((getWidth() - die) / 2, getHeight() - die - 8, die, die + 4), 5, theme);
        g.dispose();
    }

    private double edge() {
        return 1 - 2.0 * (ROOM - 12) / side;
    }

    private void sides(Graphics2D g, Color color) {
        double e = edge();
        double[][] corners = {{-e, -e}, {e, -e}, {e, e}, {-e, e}};
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % 4];
            double nx = (a[0] + b[0]) / 2;
            double ny = (a[1] + b[1]) / 2;
            double facing = (nx * Math.sin(angle) + ny * Math.cos(angle)) / e;
            if (facing <= 0.02) {
                continue;
            }
            Path2D face = new Path2D.Double();
            double[][] around = {project(a[0], a[1], 0), project(b[0], b[1], 0),
                project(b[0], b[1], -THICK), project(a[0], a[1], -THICK)};
            face.moveTo(around[0][0], around[0][1]);
            for (int k = 1; k < 4; k++) {
                face.lineTo(around[k][0], around[k][1]);
            }
            face.closePath();
            double light = 0.38 + 0.3 * facing;
            g.setColor(new Color((int) (color.getRed() * light), (int) (color.getGreen() * light),
                    (int) (color.getBlue() * light)));
            g.fill(face);
        }
    }

    /** Every pixel of the picture looks up the place on the flat board that it shows. */
    private void top(Look look, int w, int h) {
        int[] out = ((DataBufferInt) picture.getRaster().getDataBuffer()).getData();
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double cp = Math.cos(PITCH);
        double sp = Math.sin(PITCH);
        IntStream.range(0, h).parallel().forEach(row -> {
            double v = (row + 0.5 - midY) / focal;
            double y = v * DISTANCE / (sp + v * cp);
            double depth = DISTANCE - y * cp;
            if (Math.abs(y) > 1.5 || depth < 0.5) {
                return;
            }
            double dx = depth / focal;
            for (int col = 0; col < w; col++) {
                double x = (col + 0.5 - midX) * dx;
                double bx = x * cos + y * sin;
                double by = -x * sin + y * cos;
                if (Math.abs(bx) >= 1 || Math.abs(by) >= 1) {
                    continue;
                }
                int c = sample(look.pixels, (bx + 1) / 2 * side - 0.5, (by + 1) / 2 * side - 0.5);
                int a = c >>> 24;
                if (a == 0) {
                    continue;
                }
                int i = row * w + col;
                int under = out[i];
                int rest = 255 - a;
                int ra = a + (under >>> 24) * rest / 255;
                int rr = (c >> 16 & 255) + (under >> 16 & 255) * rest / 255;
                int rg = (c >> 8 & 255) + (under >> 8 & 255) * rest / 255;
                int rb = (c & 255) + (under & 255) * rest / 255;
                out[i] = ra << 24 | Math.min(255, rr) << 16 | Math.min(255, rg) << 8 | Math.min(255, rb);
            }
        });
    }

    /** @return the colour between the four nearest pixels, already multiplied by its alpha */
    private int sample(int[] px, double x, double y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        double fx = x - x0;
        double fy = y - y0;
        double a = 0;
        double r = 0;
        double g = 0;
        double b = 0;
        for (int j = 0; j < 2; j++) {
            for (int i = 0; i < 2; i++) {
                int xx = x0 + i;
                int yy = y0 + j;
                if (xx < 0 || yy < 0 || xx >= side || yy >= side) {
                    continue;
                }
                int c = px[yy * side + xx];
                double k = (i == 0 ? 1 - fx : fx) * (j == 0 ? 1 - fy : fy) * (c >>> 24) / 255.0;
                a += k * 255;
                r += k * (c >> 16 & 255);
                g += k * (c >> 8 & 255);
                b += k * (c & 255);
            }
        }
        return (int) a << 24 | (int) r << 16 | (int) g << 8 | (int) b;
    }

    /**
     * Lets the theme draw a piece and takes its shadow away. That shadow belongs to the flat
     * board: it lies under the foot, so on the turning board the piece would seem to hover.
     */
    static Figure figure(Theme theme, PlayerColor color) {
        BufferedImage image = new BufferedImage(FIGURE, FIGURE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        hints(g);
        theme.paintPiece(g, color, new Rectangle(4, 4, FIGURE - 8, FIGURE - 8), false);
        g.dispose();
        int bottom = 0;
        for (int y = 0; y < FIGURE; y++) {
            int solid = 0;
            for (int x = 0; x < FIGURE; x++) {
                int c = image.getRGB(x, y);
                int brightest = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
                if (c >>> 24 < 130 && brightest < 70) { // dark and half transparent: a shadow
                    image.setRGB(x, y, 0);
                } else if (c >>> 24 > 200) {
                    solid++;
                }
            }
            if (solid >= FIGURE / 8) {
                bottom = y;
            }
        }
        return new Figure(image, (bottom + 1.0) / FIGURE - FOOT / 2);
    }

    /** Draws every piece with the middle of its foot on the middle of its square, the far ones first. */
    private void pieces(Graphics2D g, Look look) {
        List<Standing> order = new ArrayList<>(standing);
        order.sort(Comparator.comparingDouble(s -> s.x * Math.sin(angle) + s.y * Math.cos(angle)));
        double cell = 2.0 * CELL / side;
        for (Standing s : order) {
            double[] at = project(s.x, s.y, 0);
            double size = cell * at[2] * 1.42;
            // one shadow that touches the foot: wide and soft, then narrow and dark
            shadow(g, at[0] + size * 0.05, at[1] + size * 0.015, size * 0.76, size * 0.29, 45);
            shadow(g, at[0] + size * 0.015, at[1] + size * 0.01, size * 0.64, size * 0.225, 110);
            Figure figure = look.pieces.get(s.color);
            AffineTransform place = AffineTransform.getTranslateInstance(at[0] - size / 2,
                    at[1] - size * figure.foot);
            place.scale(size / FIGURE, size / FIGURE);
            g.drawImage(figure.image, place, null);
        }
    }

    private static void shadow(Graphics2D g, double x, double y, double width, double height, int strength) {
        g.setColor(new Color(0, 0, 0, strength));
        g.fill(new Ellipse2D.Double(x - width / 2, y - height / 2, width, height));
    }
}
