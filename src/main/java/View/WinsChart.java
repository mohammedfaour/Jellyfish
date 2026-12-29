package View;

import Model.Difficulty;
import Model.PlayerStatistics;

import javax.swing.JPanel;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The bar chart of the statistics screen (bonus, FR-H-08 proposed): one bar of wins for each
 * of the best players, divided into the levels they won on. The number at the end of a bar is
 * all the wins; resting the mouse on a part says what it is.
 * <p>
 * The colours of the levels were checked for players who see colours differently, and the
 * legend and the mouse texts say in words what every colour means.
 */
class WinsChart extends JPanel {

    private static final long serialVersionUID = 1L;

    /** How many players the chart has room for; the table shows all of them. */
    static final int MAX_BARS = 5;
    /** Space between two parts of a bar, in pixels. */
    private static final int GAP = 2;
    private static final int MAX_THICKNESS = 22;

    /** One coloured part of a bar and what it means. */
    record Part(Rectangle bounds, Difficulty level, String text) {
    }

    private transient List<PlayerStatistics> players = List.of();
    private double growth = 1;

    WinsChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 210));
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** @param players the players, best first; the first {@link #MAX_BARS} are shown */
    void setPlayers(List<PlayerStatistics> players) {
        this.players = List.copyOf(players.subList(0, Math.min(MAX_BARS, players.size())));
        repaint();
    }

    /** @param growth how far the bars have grown, from 0 (nothing) to 1 (full length) */
    void setGrowth(double growth) {
        this.growth = Math.max(0, Math.min(1, growth));
        repaint();
    }

    /** @return the colour of a level in the chart */
    static Color colourOf(Difficulty level) {
        return switch (level) {
            case EASY -> new Color(0x1F9D6B);
            case MEDIUM -> new Color(0xEDA100);
            case HARD -> new Color(0xC2352B);
        };
    }

    /** @return e.g. "Easy" */
    static String nameOf(Difficulty level) {
        return level.name().charAt(0) + level.name().substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private FontMetrics nameMetrics() {
        return getFontMetrics(ThemeManager.get().current().bodyFont(Font.BOLD, 14));
    }

    private FontMetrics textMetrics() {
        return getFontMetrics(ThemeManager.get().current().bodyFont(Font.PLAIN, 13));
    }

    private int legendHeight() {
        return textMetrics().getHeight() + 12;
    }

    private int nameWidth() {
        int widest = 0;
        for (PlayerStatistics player : players) {
            widest = Math.max(widest, nameMetrics().stringWidth(player.name()));
        }
        return Math.min(widest, getWidth() / 3) + 10;
    }

    /** The middle of the row of a player. */
    private int rowCentre(int index) {
        int rowHeight = rowHeight();
        return legendHeight() + index * rowHeight + rowHeight / 2;
    }

    private int rowHeight() {
        return Math.min(44, (getHeight() - legendHeight()) / Math.max(1, players.size()));
    }

    /** @return the parts of every bar at full length, for painting, the mouse and the tests */
    List<Part> parts() {
        List<Part> parts = new ArrayList<>();
        int most = players.stream().mapToInt(PlayerStatistics::wins).max().orElse(0);
        if (most == 0) {
            return parts;
        }
        int left = nameWidth();
        int room = getWidth() - left - textMetrics().stringWidth("000") - 10; // the number after the bar
        int thickness = Math.max(6, Math.min(MAX_THICKNESS, rowHeight() - 8));
        for (int i = 0; i < players.size(); i++) {
            PlayerStatistics player = players.get(i);
            int before = 0;
            for (Difficulty level : Difficulty.values()) {
                int wins = player.wins(level);
                if (wins > 0) {
                    int start = left + (int) Math.round((double) before / most * room);
                    int end = left + (int) Math.round((double) (before + wins) / most * room);
                    parts.add(new Part(new Rectangle(start, rowCentre(i) - thickness / 2,
                            Math.max(1, end - start), thickness), level,
                            player.name() + ": " + (wins == 1 ? "1 win" : wins + " wins") + " on " + nameOf(level)));
                }
                before += wins;
            }
        }
        return parts;
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        for (Part part : parts()) {
            Rectangle target = new Rectangle(part.bounds());
            target.grow(0, 6); // a little bigger than the bar, so it is easy to point at
            if (target.contains(event.getPoint())) {
                return part.text();
            }
        }
        return null;
    }

    @Override
    public JToolTip createToolTip() {
        return ThemedToolTips.create(this);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        paintLegend(g, theme);

        int left = nameWidth();
        g.setColor(ThemedTable.mix(theme.panelText(), theme.panelBackground(), 0.6));
        g.drawLine(left - 1, legendHeight(), left - 1, legendHeight() + players.size() * rowHeight());

        List<Part> parts = parts();
        for (Part part : parts) {
            paintPart(g, part, left, parts);
        }
        for (int i = 0; i < players.size(); i++) {
            PlayerStatistics player = players.get(i);
            FontMetrics names = nameMetrics();
            int baseline = rowCentre(i) + (names.getAscent() - names.getDescent()) / 2;
            g.setColor(theme.panelText());
            g.setFont(names.getFont());
            String name = PodiumPanel.fit(player.name(), names, left - 10);
            g.drawString(name, left - 8 - names.stringWidth(name), baseline);
            int end = left;
            for (Part part : parts) {
                if (part.bounds().contains(part.bounds().x, rowCentre(i))) {
                    end = Math.max(end, part.bounds().x + part.bounds().width);
                }
            }
            g.setFont(textMetrics().getFont());
            g.drawString(String.valueOf(player.wins()), left + (int) ((end - left) * growth) + 7, baseline);
        }
        g.dispose();
    }

    private void paintPart(Graphics2D g, Part part, int left, List<Part> parts) {
        Rectangle b = part.bounds();
        boolean last = parts.stream().noneMatch(p -> p.bounds().y == b.y && p.bounds().x > b.x);
        int x = left + (int) ((b.x - left) * growth);
        int width = (int) (b.width * growth) - (last ? 0 : GAP);
        if (width < 1) {
            return;
        }
        g.setColor(colourOf(part.level()));
        if (last && width > 8) { // only the end of the bar is round
            Shape clip = g.getClip();
            g.clipRect(x, b.y, width, b.height);
            g.fill(new RoundRectangle2D.Double(x - 10, b.y, width + 10, b.height, 8, 8));
            g.setClip(clip);
        } else {
            g.fillRect(x, b.y, width, b.height);
        }
    }

    private void paintLegend(Graphics2D g, Theme theme) {
        FontMetrics metrics = textMetrics();
        int baseline = metrics.getAscent();
        int x = 0;
        g.setFont(theme.bodyFont(Font.BOLD, 14));
        g.setColor(theme.panelText());
        g.drawString("Wins by level", x, baseline);
        x += g.getFontMetrics().stringWidth("Wins by level") + 18;
        g.setFont(metrics.getFont());
        for (Difficulty level : Difficulty.values()) {
            g.setColor(colourOf(level));
            g.fill(new RoundRectangle2D.Double(x, baseline - 10, 11, 11, 4, 4));
            g.setColor(theme.panelText());
            g.drawString(nameOf(level), x + 16, baseline);
            x += 16 + metrics.stringWidth(nameOf(level)) + 14;
        }
    }
}
