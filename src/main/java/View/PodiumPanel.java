package View;

import Model.PlayerStatistics;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * The winners' podium of the statistics screen (bonus, FR-H-08 proposed): the best three
 * players on gold, silver and bronze steps, with a cup over the first one. With fewer than
 * three players the other steps stay empty.
 * <p>
 * Everything is painted, so it stays sharp at any size and needs no picture file.
 */
class PodiumPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** How many players stand on the podium. */
    static final int STEPS = 3;

    static final Color GOLD = new Color(240, 185, 40);
    static final Color SILVER = new Color(186, 192, 200);
    static final Color BRONZE = new Color(205, 133, 74);

    /** The place that stands at the left, in the middle and at the right. */
    private static final int[] PLACE_AT = {2, 1, 3};
    /** Height of the step of each place, as a share of the first one. */
    private static final double[] HEIGHT = {1.0, 0.72, 0.52};

    private transient List<PlayerStatistics> players = List.of();
    private double growth = 1;

    PodiumPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 210));
    }

    /** @param players the players, best first; only the first three are shown */
    void setPlayers(List<PlayerStatistics> players) {
        this.players = List.copyOf(players.subList(0, Math.min(STEPS, players.size())));
        getAccessibleContext().setAccessibleDescription(describe());
        repaint();
    }

    /** @param growth how far the steps have grown, from 0 (flat) to 1 (full height) */
    void setGrowth(double growth) {
        this.growth = Math.max(0, Math.min(1, growth));
        repaint();
    }

    /** @return the podium in words, e.g. "1. Dana, 3 wins; 2. Noy, 1 win" */
    String describe() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            text.append(i == 0 ? "" : "; ").append(i + 1).append(". ").append(players.get(i).name())
                    .append(", ").append(wins(players.get(i)));
        }
        return text.toString();
    }

    static String wins(PlayerStatistics player) {
        return player.wins() == 1 ? "1 win" : player.wins() + " wins";
    }

    private static Color colourOf(int place) {
        return place == 1 ? GOLD : place == 2 ? SILVER : BRONZE;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();

        int stepWidth = Math.min(130, getWidth() / STEPS);
        int left = (getWidth() - stepWidth * STEPS) / 2;
        int base = getHeight() - 4;
        FontMetrics nameMetrics = g.getFontMetrics(theme.bodyFont(Font.BOLD, 15));
        FontMetrics winsMetrics = g.getFontMetrics(theme.bodyFont(Font.PLAIN, 13));
        int labels = nameMetrics.getHeight() + winsMetrics.getHeight() + 6;
        int cup = Math.max(24, Math.min(58, (int) (getHeight() * 0.26)));
        int highest = Math.max(30, base - labels - cup - 6);

        for (int column = 0; column < STEPS; column++) {
            int place = PLACE_AT[column];
            int x = left + column * stepWidth;
            int height = (int) Math.round(highest * HEIGHT[place - 1] * growth);
            paintStep(g, theme, x, base - height, stepWidth, height, place);
            if (place > players.size()) {
                continue; // nobody in this place yet: the step stays empty
            }
            PlayerStatistics player = players.get(place - 1);
            int y = base - height - 6 - winsMetrics.getDescent();
            g.setColor(theme.panelText());
            g.setFont(winsMetrics.getFont());
            drawCentred(g, wins(player), x, stepWidth, y);
            y -= winsMetrics.getHeight();
            g.setFont(nameMetrics.getFont());
            drawCentred(g, fit(player.name(), nameMetrics, stepWidth - 6), x, stepWidth, y);
            if (place == 1) {
                paintCup(g, x + (stepWidth - cup) / 2.0, y - nameMetrics.getAscent() - cup - 2, cup);
            }
        }
        g.dispose();
    }

    private static void paintStep(Graphics2D g, Theme theme, int x, int y, int width, int height, int place) {
        if (height < 2) {
            return;
        }
        Color colour = colourOf(place);
        g.setPaint(new GradientPaint(0, y, ThemedTable.mix(colour, Color.WHITE, 0.35), 0, y + height, colour));
        g.fill(new RoundRectangle2D.Double(x + 2, y, width - 4, height, 10, 10));
        g.fillRect(x + 2, y + height / 2, width - 4, height - height / 2); // square at the floor
        g.setColor(ThemedTable.mix(colour, Color.WHITE, 0.6));
        g.fill(new RoundRectangle2D.Double(x + 2, y, width - 4, Math.min(6, height), 8, 8));
        Font font = theme.titleFont(Math.min(44, height * 0.5f));
        FontMetrics metrics = g.getFontMetrics(font);
        if (metrics.getAscent() < height) {
            g.setFont(font);
            g.setColor(ThemedTable.mix(colour, Color.BLACK, 0.55));
            drawCentred(g, String.valueOf(place), x, width, y + (height + metrics.getAscent()
                    - metrics.getDescent()) / 2);
        }
    }

    /** A gold cup with two handles. */
    static void paintCup(Graphics2D graphics, double x, double y, double size) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size, size);
        Color edge = ThemedTable.mix(GOLD, Color.BLACK, 0.35);
        g.setStroke(new BasicStroke(0.07f));
        g.setColor(edge);
        g.draw(new Arc2D.Double(0.06, 0.14, 0.32, 0.30, 90, 180, Arc2D.OPEN));
        g.draw(new Arc2D.Double(0.62, 0.14, 0.32, 0.30, 270, 180, Arc2D.OPEN));
        Path2D bowl = new Path2D.Double();
        bowl.moveTo(0.22, 0.08);
        bowl.lineTo(0.78, 0.08);
        bowl.curveTo(0.78, 0.48, 0.64, 0.60, 0.50, 0.60);
        bowl.curveTo(0.36, 0.60, 0.22, 0.48, 0.22, 0.08);
        bowl.closePath();
        g.setPaint(new GradientPaint(0.22f, 0, ThemedTable.mix(GOLD, Color.WHITE, 0.45), 0.78f, 0, GOLD));
        g.fill(bowl);
        g.fill(new RoundRectangle2D.Double(0.45, 0.58, 0.10, 0.20, 0.03, 0.03));
        g.fill(new RoundRectangle2D.Double(0.28, 0.77, 0.44, 0.13, 0.05, 0.05));
        g.setStroke(new BasicStroke(0.025f));
        g.setColor(edge);
        g.draw(bowl);
        g.draw(new RoundRectangle2D.Double(0.28, 0.77, 0.44, 0.13, 0.05, 0.05));
        g.dispose();
    }

    private static void drawCentred(Graphics2D g, String text, int x, int width, int baseline) {
        g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    /** @return the text, cut with "..." if it is wider than the space */
    static String fit(String text, FontMetrics metrics, int width) {
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        String cut = text;
        while (!cut.isEmpty() && metrics.stringWidth(cut + "...") > width) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }
}
