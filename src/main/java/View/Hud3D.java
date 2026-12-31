package View;

import Model.Game;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionLevel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.RadialGradientPaint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The see-through controls drawn over the 3D table (bonus), so the table can fill the whole
 * screen: the players at the top (whose turn it is glows), the game time, help and settings
 * at the top right, the live statistics on the left (they fold away), what just happened at
 * the bottom, and a big round Roll button at the bottom right.
 * <p>
 * Everything is measured from the size of the screen, so it fits a small laptop and a large
 * monitor; it is drawn as shapes and text at the screen's real resolution, so it stays sharp.
 * The controls only report what was pressed; {@link Source} (the game screen) does it.
 */
final class Hud3D {

    /** What the controls show and do; the game screen gives it. */
    interface Source {
        /** @return the text of the last message ("You rolled 6 ...") */
        String message();

        /** @return the game time, e.g. "01:25" */
        String time();

        /** @return true if a person may press Roll now */
        boolean canRoll();

        /** @return true if the computer plays this player */
        boolean isComputer(Player player);

        void roll();

        void backToMenu();

        /** Switches to the flat board. */
        void flatBoard();
    }

    /** The statistics shown in the panel. */
    static final class Stats {
        final Map<PlayerColor, int[]> captures;     // {captured, lost}
        final Map<PlayerColor, int[]> questions;    // {right, asked}

        Stats(Map<PlayerColor, int[]> captures, Map<PlayerColor, int[]> questions) {
            this.captures = captures;
            this.questions = questions;
        }
    }

    private Source source;
    private boolean statsOpen = true;
    private boolean statsChosen;
    private boolean settingsOpen;
    /** Whether the camera follows the players, and how to change it. */
    private java.util.function.BooleanSupplier cameraFollows = () -> true;
    private Runnable toggleCamera = () -> { };

    void setCamera(java.util.function.BooleanSupplier follows, Runnable toggle) {
        cameraFollows = follows;
        toggleCamera = toggle;
    }
    private boolean helpOpen;
    private final List<Object[]> buttons = new ArrayList<>();   // {Rectangle, String action}

    void setSource(Source source) {
        this.source = source;
    }

    boolean hasSource() {
        return source != null;
    }

    /** @return the size factor of the controls for a screen of this size */
    static double unit(int w, int h) {
        return Math.max(0.62, Math.min(1.35, Math.min(w / 1600.0, h / 900.0)));
    }

    void paint(Graphics2D g0, int w, int h, Game game, Theme theme, Stats stats, java.util.function.ToIntFunction<Player> home,
               java.util.function.ToDoubleFunction<Player> progress, java.util.function.ToIntFunction<Player> placeOf, long now) {
        if (source == null || game == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        buttons.clear();
        double u = unit(w, h);
        if (!statsChosen) {
            statsOpen = w >= 1100;     // folded on a small window until the player opens it
        }
        int m = (int) (18 * u);
        Font bold = theme.bodyFont(Font.BOLD, (float) (17 * u));
        Font small = theme.bodyFont(Font.PLAIN, (float) (13 * u));
        Font tiny = theme.bodyFont(Font.PLAIN, (float) (11.5 * u));

        // ---- time, top left
        int th = (int) (42 * u);
        glass(g, m, m, (int) (112 * u), th, th / 2.0, 0.45, null);
        g.setFont(bold);
        g.setColor(new Color(255, 248, 235));
        drawCentred(g, source.time(), m + 56 * u, m + th / 2.0);

        // ---- help and settings, top right
        int bs = th;
        int sxp = w - m - bs, hxp = sxp - bs - (int) (12 * u);
        glass(g, sxp, m, bs, bs, bs / 2.0, settingsOpen ? 0.7 : 0.45, null);
        glass(g, hxp, m, bs, bs, bs / 2.0, helpOpen ? 0.7 : 0.45, null);
        gear(g, sxp + bs / 2.0, m + bs / 2.0, bs * 0.27);
        g.setFont(theme.bodyFont(Font.BOLD, (float) (21 * u)));
        g.setColor(new Color(255, 248, 235));
        drawCentred(g, "?", hxp + bs / 2.0, m + bs / 2.0);
        buttons.add(new Object[] {new Rectangle(sxp, m, bs, bs), "settings"});
        buttons.add(new Object[] {new Rectangle(hxp, m, bs, bs), "help"});

        // ---- players, top centre
        List<Player> players = game.getPlayers();
        Player current = game.getCurrentPlayer();
        int n = players.size();
        int gap = (int) (12 * u);
        int free = hxp - (m + (int) (112 * u)) - 4 * gap;
        int cw = (int) Math.min(232 * u, (free - (n - 1) * gap) / (double) n);
        int ch = (int) (60 * u);
        int x0 = (w - (n * cw + (n - 1) * gap)) / 2;
        for (int i = 0; i < n; i++) {
            Player p = players.get(i);
            Color col = theme.playerColor(p.getColor());
            boolean cur = p == current;
            int x = x0 + i * (cw + gap), y = m;
            if (cur) {
                for (int k = 3; k >= 1; k--) {
                    int e = (int) (k * 3 * u);
                    glass(g, x - e, y - e, cw + 2 * e, ch + 2 * e, 18 * u + e, 0, new Color(col.getRed(), col.getGreen(), col.getBlue(), 28 + 18 * (3 - k)));
                }
            }
            int place = placeOf.applyAsInt(p);
            if (place > 0) {
                // a finished player's card: a gold edge
                for (int k = 2; k >= 1; k--) {
                    int e = (int) (k * 2.5 * u);
                    glass(g, x - e, y - e, cw + 2 * e, ch + 2 * e, 18 * u + e, 0, new Color(255, 200, 70, 40 + 30 * (2 - k)));
                }
            }
            glass(g, x, y, cw, ch, 18 * u, cur ? 0.58 : 0.42, cur ? col : place > 0 ? new Color(255, 200, 70) : null);
            double ax = x + 32 * u, ay = y + ch / 2.0, ar = 20 * u;
            g.setColor(col);
            g.fill(new Ellipse2D.Double(ax - ar, ay - ar, 2 * ar, 2 * ar));
            g.setColor(new Color(20, 15, 12));
            g.fill(new Ellipse2D.Double(ax - ar * 0.82, ay - ar * 0.82, ar * 1.64, ar * 1.64));
            g.setColor(col);
            g.setFont(bold);
            String name = p.getName();
            drawCentred(g, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(), ax, ay);
            int tx = (int) (x + 62 * u);
            g.setColor(new Color(255, 248, 235));
            g.setFont(bold);
            g.drawString(fit(g, name, cw - 62 * u - 70 * u), tx, (int) (y + 27 * u));
            g.setFont(small);
            if (place > 0) {
                Celebration.trophy(g, tx + 7 * u, y + 42 * u, 14 * u);
                g.setFont(theme.bodyFont(Font.BOLD, (float) (13.5 * u)));
                g.setColor(new Color(255, 208, 80));
                g.drawString(Celebration.ordinal(place) + " place", (int) (tx + 19 * u), (int) (y + 47 * u));
            } else {
                g.setColor(cur ? brighter(col) : new Color(255, 255, 255, 150));
                g.drawString(cur ? (source.isComputer(p) ? "Playing..." : "Your turn") : (source.isComputer(p) ? "Computer" : "Waiting"),
                        tx, (int) (y + 47 * u));
            }
            int done = home.applyAsInt(p);
            for (int k = 0; k < 4; k++) {
                double dx = x + cw - 62 * u + k * 13 * u, dy = y + 43 * u, r = 4.2 * u;
                if (k < done) {
                    g.setColor(col);
                    g.fill(new Ellipse2D.Double(dx - r, dy - r, 2 * r, 2 * r));
                } else {
                    g.setColor(new Color(255, 255, 255, 110));
                    g.setStroke(new BasicStroke((float) (1.3 * u)));
                    g.draw(new Ellipse2D.Double(dx - r, dy - r, 2 * r, 2 * r));
                }
            }
        }

        // ---- live statistics, left
        int px = m, py = m + th + (int) (16 * u);
        if (statsOpen) {
            int pw = (int) (292 * u), rowH = (int) (56 * u), ph = (int) (78 * u) + n * rowH;
            glass(g, px, py, pw, ph, 18 * u, 0.5, null);
            g.setFont(bold);
            g.setColor(new Color(255, 248, 235));
            g.drawString("Live stats", (int) (px + 20 * u), (int) (py + 34 * u));
            g.setFont(tiny);
            g.setColor(new Color(255, 255, 255, 130));
            g.drawString("race to home", (int) (px + 20 * u), (int) (py + 55 * u));
            g.setFont(theme.bodyFont(Font.BOLD, (float) (18 * u)));
            drawCentred(g, "\u2039", px + pw - 26 * u, py + 28 * u);
            buttons.add(new Object[] {new Rectangle(px + pw - (int) (48 * u), py + (int) (8 * u), (int) (40 * u), (int) (40 * u)), "stats"});
            for (int i = 0; i < n; i++) {
                Player p = players.get(i);
                Color col = theme.playerColor(p.getColor());
                int y = (int) (py + 84 * u + i * rowH);
                g.setColor(col);
                g.fill(new Ellipse2D.Double(px + 20 * u, y - 10 * u, 11 * u, 11 * u));
                g.setFont(theme.bodyFont(Font.BOLD, (float) (15 * u)));
                g.setColor(new Color(255, 248, 235));
                g.drawString(fit(g, p.getName(), 120 * u), (int) (px + 38 * u), y);
                int[] cap = stats.captures.getOrDefault(p.getColor(), new int[2]);
                int[] q = stats.questions.getOrDefault(p.getColor(), new int[2]);
                g.setFont(tiny);
                g.setColor(new Color(255, 255, 255, 185));
                String right = "captured " + cap[0] + "   right " + q[0] + "/" + q[1];
                g.drawString(right, (int) (px + pw - 20 * u - g.getFontMetrics().stringWidth(right)), y);
                double prog = Math.max(0, Math.min(1, progress.applyAsDouble(p)));
                int bx = (int) (px + 20 * u), by = (int) (y + 10 * u), bw = (int) (pw - 40 * u), bh = Math.max(4, (int) (6 * u));
                g.setColor(new Color(255, 255, 255, 30));
                g.fill(new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh));
                g.setPaint(new GradientPaint(bx, 0, new Color(col.getRed(), col.getGreen(), col.getBlue(), 150), bx + bw, 0, col));
                g.fill(new RoundRectangle2D.Double(bx, by, Math.max(bh, bw * prog), bh, bh, bh));
                g.setColor(new Color(255, 255, 255, 150));
                g.setFont(tiny);
                String pc = Math.round(prog * 100) + "%";
                g.drawString(pc, (int) Math.min(bx + bw - g.getFontMetrics().stringWidth(pc), bx + bw * prog + 6 * u), (int) (by + bh + 13 * u));
            }
        } else {
            int pw = (int) (104 * u), ph = (int) (38 * u);
            glass(g, px, py, pw, ph, ph / 2.0, 0.45, null);
            g.setFont(theme.bodyFont(Font.BOLD, (float) (14 * u)));
            g.setColor(new Color(255, 248, 235));
            drawCentred(g, "Stats \u203a", px + pw / 2.0, py + ph / 2.0);
            buttons.add(new Object[] {new Rectangle(px, py, pw, ph), "stats"});
        }

        // ---- message, bottom centre
        String msg = plain(source.message());
        if (!msg.isEmpty()) {
            g.setFont(theme.bodyFont(Font.BOLD, (float) (17 * u)));
            FontMetrics fm = g.getFontMetrics();
            int maxW = (int) (w * 0.55);
            String shown = fit(g, msg, maxW);
            int tw = fm.stringWidth(shown), mh = (int) (48 * u);
            int mx = (w - tw) / 2 - (int) (26 * u), my = h - m - mh;
            glass(g, mx, my, tw + (int) (52 * u), mh, mh / 2.0, 0.55, null);
            g.setColor(new Color(255, 248, 235));
            drawCentred(g, shown, w / 2.0, my + mh / 2.0);
        }

        // ---- roll, bottom right
        double rr = 58 * u, rx = w - m - rr, ry = h - m - rr;
        boolean can = source.canRoll();
        if (can) {
            double pulse = 0.5 + 0.5 * Math.sin(now / 1e9 * 3.2);
            for (int k = 3; k >= 1; k--) {
                double e = (k * 6 + pulse * 4) * u;
                g.setColor(new Color(255, 196, 70, 22 + 10 * (3 - k)));
                g.fill(new Ellipse2D.Double(rx - rr - e, ry - rr - e, 2 * (rr + e), 2 * (rr + e)));
            }
            g.setPaint(new RadialGradientPaint(new Point2D.Double(rx - rr * 0.3, ry - rr * 0.35), (float) (rr * 1.2),
                    new float[] {0f, 1f}, new Color[] {new Color(255, 222, 120), new Color(196, 128, 28)}));
        } else {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(rx - rr * 0.3, ry - rr * 0.35), (float) (rr * 1.2),
                    new float[] {0f, 1f}, new Color[] {new Color(120, 110, 100, 220), new Color(60, 52, 46, 220)}));
        }
        g.fill(new Ellipse2D.Double(rx - rr, ry - rr, 2 * rr, 2 * rr));
        g.setColor(new Color(255, 255, 255, can ? 90 : 40));
        g.setStroke(new BasicStroke((float) (1.5 * u)));
        g.draw(new Ellipse2D.Double(rx - rr, ry - rr, 2 * rr, 2 * rr));
        double ds = 34 * u;
        g.setColor(new Color(255, 255, 255, can ? 245 : 120));
        g.fill(new RoundRectangle2D.Double(rx - ds / 2, ry - ds / 2 - 9 * u, ds, ds, 9 * u, 9 * u));
        g.setColor(can ? new Color(70, 40, 8) : new Color(60, 55, 50));
        for (double[] pip : new double[][] {{-0.27, -0.27}, {0, 0}, {0.27, 0.27}}) {
            double r = 3.6 * u;
            g.fill(new Ellipse2D.Double(rx + pip[0] * ds - r, ry - 9 * u + pip[1] * ds - r, 2 * r, 2 * r));
        }
        g.setFont(theme.bodyFont(Font.BOLD, (float) (14 * u)));
        g.setColor(can ? new Color(70, 40, 8) : new Color(200, 195, 190, 150));
        drawCentred(g, "ROLL", rx, ry + 27 * u);
        if (can) {
            buttons.add(0, new Object[] {new Rectangle((int) (rx - rr), (int) (ry - rr), (int) (2 * rr), (int) (2 * rr)), "roll"});
        }

        // ---- the settings menu and the help panel, over everything else
        if (settingsOpen) {
            String[] items = settingsItems();
            String[] actions = {"music", "sounds", "camera", "flat", "menu"};
            int iw = (int) (236 * u), ih = (int) (44 * u);
            int mx = w - m - iw, my = m + bs + (int) (10 * u);
            glass(g, mx, my, iw, ih * items.length + (int) (12 * u), 16 * u, 0.72, null);
            g.setFont(theme.bodyFont(Font.BOLD, (float) (15 * u)));
            for (int i = 0; i < items.length; i++) {
                int iy = my + (int) (6 * u) + i * ih;
                if (i == items.length - 1) {
                    g.setColor(new Color(255, 255, 255, 30));
                    g.fillRect(mx + (int) (14 * u), iy, iw - (int) (28 * u), 1);
                }
                g.setColor(new Color(255, 248, 235));
                g.drawString(items[i], (int) (mx + 20 * u), (int) (iy + ih / 2.0 + 5 * u));
                buttons.add(0, new Object[] {new Rectangle(mx, iy, iw, ih), actions[i]});
            }
        }
        if (helpOpen) {
            paintHelp(g, w, h, u, theme);
        }
        g.dispose();
    }

    /** @return the lines of the settings menu; each one says how it is now, not what a click does */
    String[] settingsItems() {
        return new String[] {"Music: " + (SoundManager.get().isMusicOn() ? "On" : "Off"),
            "Sounds: " + (SoundManager.get().isSoundsOn() ? "On" : "Off"),
            "Camera: " + (cameraFollows.getAsBoolean() ? "follows player" : "stays still"),
            GameView.viewText(true), "Back to Menu"};
    }

    private void paintHelp(Graphics2D g, int w, int h, double u, Theme theme) {
        Object[][] rows = {
            {new SquareInfo(SquareKind.START, PlayerColor.RED, null, "#"), "Start - pieces enter here (safe)"},
            {new SquareInfo(SquareKind.PROTECTION, null, null, "\u2605"), "Protection - piece can't be captured"},
            {new SquareInfo(SquareKind.ARROW, PlayerColor.RED, null, "\u2191"), "Arrow - turn into your home path"},
            {new SquareInfo(SquareKind.HOME, PlayerColor.RED, null, ""), "Home path - only your colour (safe)"},
            {new SquareInfo(SquareKind.HOME, PlayerColor.RED, null, "\u2302"), "Finish - the piece is done"},
            {new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.EASY, "?"), "Easy question - 1 step"},
            {new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.MEDIUM, "?"), "Medium question - 2 steps"},
            {new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.HARD, "?"), "Hard question - 3 steps"},
            {new SquareInfo(SquareKind.SURPRISE, null, null, "!"), "Surprise (safe)"}};
        String[] keys = {"Space - roll the dice, 1 to 4 - move that piece", "A to D - answer a question, F11 - full screen",
            "H - a hint: a good move and why"};
        int rowH = (int) (36 * u), pw = (int) (380 * u), keysTop = (int) (58 * u) + rows.length * rowH;
        int ph = keysTop + (int) ((30 + 24 * keys.length) * u);
        int px = (w - pw) / 2, py = Math.max((int) (90 * u), (h - ph) / 2);
        glass(g, px, py, pw, ph, 20 * u, 0.82, null);
        g.setFont(theme.bodyFont(Font.BOLD, (float) (18 * u)));
        g.setColor(new Color(255, 248, 235));
        g.drawString("The squares", (int) (px + 22 * u), (int) (py + 38 * u));
        g.setFont(theme.bodyFont(Font.BOLD, (float) (18 * u)));
        drawCentred(g, "\u00d7", px + pw - 26 * u, py + 30 * u);
        buttons.add(0, new Object[] {new Rectangle(px + pw - (int) (48 * u), py + (int) (8 * u), (int) (40 * u), (int) (40 * u)), "help"});
        buttons.add(new Object[] {new Rectangle(px, py, pw, ph), "none"});
        g.setFont(theme.bodyFont(Font.PLAIN, (float) (14.5 * u)));
        int sq = (int) (26 * u);
        for (int i = 0; i < rows.length; i++) {
            int y = (int) (py + 58 * u + i * rowH);
            theme.paintSquare(g, (SquareInfo) rows[i][0], new Rectangle((int) (px + 22 * u), y, sq, sq));
            g.setColor(new Color(255, 248, 235));
            g.drawString((String) rows[i][1], (int) (px + 22 * u + sq + 14 * u), (int) (y + sq * 0.72));
        }
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRect((int) (px + 22 * u), py + keysTop + (int) (4 * u), pw - (int) (44 * u), 1);
        g.setColor(new Color(255, 248, 235));
        for (int i = 0; i < keys.length; i++) {     // the keyboard (bonus, FR-UI-13 proposed)
            g.drawString(keys[i], (int) (px + 22 * u), (int) (py + keysTop + (27 + 24 * i) * u));
        }
    }

    /**
     * A click on the controls.
     *
     * @return true if the controls took it (it must not reach the pieces)
     */
    boolean click(int x, int y) {
        if (source == null) {
            return false;
        }
        for (Object[] b : buttons) {
            if (!((Rectangle) b[0]).contains(x, y)) {
                continue;
            }
            String action = (String) b[1];
            switch (action) {
                case "roll":
                    source.roll();
                    break;
                case "settings":
                    settingsOpen = !settingsOpen;
                    helpOpen = false;
                    break;
                case "help":
                    helpOpen = !helpOpen;
                    settingsOpen = false;
                    break;
                case "stats":
                    statsOpen = !statsOpen;
                    statsChosen = true;
                    break;
                case "music":
                    SoundManager.get().setMusicOn(!SoundManager.get().isMusicOn());
                    break;
                case "sounds":
                    SoundManager.get().setSoundsOn(!SoundManager.get().isSoundsOn());
                    break;
                case "camera":
                    toggleCamera.run();
                    break;
                case "flat":
                    settingsOpen = false;
                    source.flatBoard();
                    break;
                case "menu":
                    settingsOpen = false;
                    source.backToMenu();
                    break;
                default:
                    break;
            }
            return true;
        }
        if (settingsOpen || helpOpen) {     // a click elsewhere closes the open menu
            settingsOpen = false;
            helpOpen = false;
            return true;
        }
        return false;
    }

    /** @return true if (x, y) is on a control (the mouse shows a hand there) */
    boolean over(int x, int y) {
        for (Object[] b : buttons) {
            if (((Rectangle) b[0]).contains(x, y) && !"none".equals(b[1])) {
                return true;
            }
        }
        return false;
    }

    /** @return true if (x, y) is on any part of the controls (no explanations of the board there) */
    boolean covers(int x, int y) {
        for (Object[] b : buttons) {
            if (((Rectangle) b[0]).contains(x, y)) {
                return true;
            }
        }
        return false;
    }

    /** @return the open and closed parts, to know when the controls must be drawn again */
    String stateKey() {
        return (statsOpen ? "S" : "s") + (statsChosen ? "C" : "c") + (settingsOpen ? "O" : "o") + (helpOpen ? "H" : "h");
    }

    /** @return the game screen behind the controls, or null */
    Source source() {
        return source;
    }

    boolean isStatsOpen() {
        return statsOpen;
    }

    /** @return the place of a control by its action name (tests), or null */
    Rectangle where(String action) {
        for (Object[] b : buttons) {
            if (action.equals(b[1])) {
                return (Rectangle) b[0];
            }
        }
        return null;
    }

    // ---------- drawing helpers

    private static void glass(Graphics2D g, double x, double y, double w, double h, double r, double alpha, Color border) {
        RoundRectangle2D.Double shape = new RoundRectangle2D.Double(x, y, w, h, 2 * r, 2 * r);
        if (alpha > 0) {
            g.setPaint(new GradientPaint(0, (float) y, new Color(26, 20, 17, (int) (255 * Math.min(1, alpha + 0.08))),
                    0, (float) (y + h), new Color(10, 8, 7, (int) (255 * alpha))));
            g.fill(shape);
        }
        g.setColor(border != null ? border : new Color(255, 255, 255, 36));
        g.setStroke(new BasicStroke(border != null && alpha > 0 ? 2f : 1.2f));
        g.draw(shape);
    }

    private static void gear(Graphics2D g, double cx, double cy, double r) {
        g.setColor(new Color(255, 248, 235));
        java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
        int teeth = 8;
        for (int i = 0; i < teeth * 2; i++) {
            double a = i * Math.PI / teeth, rad = i % 2 == 0 ? r * 1.25 : r * 0.95;
            double a2 = (i + 1) * Math.PI / teeth;
            double x1 = cx + Math.cos(a) * rad, y1 = cy + Math.sin(a) * rad;
            double x2 = cx + Math.cos(a2) * rad, y2 = cy + Math.sin(a2) * rad;
            if (i == 0) {
                p.moveTo(x1, y1);
            } else {
                p.lineTo(x1, y1);
            }
            p.lineTo(x2, y2);
        }
        p.closePath();
        java.awt.geom.Area area = new java.awt.geom.Area(p);
        area.subtract(new java.awt.geom.Area(new Ellipse2D.Double(cx - r * 0.45, cy - r * 0.45, r * 0.9, r * 0.9)));
        g.fill(area);
    }

    private static void drawCentred(Graphics2D g, String s, double cx, double cy) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    private static String fit(Graphics2D g, String s, double max) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= max) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && fm.stringWidth(t + "...") > max) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }

    private static Color brighter(Color c) {
        return new Color(Math.min(255, c.getRed() + 60), Math.min(255, c.getGreen() + 60), Math.min(255, c.getBlue() + 60));
    }

    /** The text of a label without HTML. */
    static String plain(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("<br\\s*/?>", "  ").replaceAll("<[^>]*>", "").replace("&nbsp;", " ")
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").trim();
    }
}
