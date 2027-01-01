package View;

import Model.PlayerMatchStats;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * The comparison of the Match Report (bonus, Exercise 7): for a few numbers, one bar for every
 * player in the player's colour, with the number written beside it. The longest bar of a group
 * is its largest number; a player who answered no question has no accuracy bar but "N/A".
 */
class MatchChart extends JPanel {

    private static final long serialVersionUID = 1L;

    /** One group of bars: a title and how to read the number of a player (-1: no number). */
    record Group(String title, ToIntFunction<PlayerMatchStats> value, boolean percent) {
    }

    static final List<Group> GROUPS = List.of(
            new Group("Pieces captured", PlayerMatchStats::captures, false),
            new Group("Question accuracy", p -> p.accuracyPercent().orElse(-1), true),
            new Group("Sixes rolled", PlayerMatchStats::sixesRolled, false));

    /** Height of a group title and the space after the group. */
    static final int GROUP_SPACE = 30;
    private static final int GAP = 3;

    private transient List<PlayerMatchStats> players = List.of();

    MatchChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(400, 200));
    }

    void setPlayers(List<PlayerMatchStats> players) {
        this.players = List.copyOf(players);
        int perGroup = GROUP_SPACE + players.size() * 12;
        setPreferredSize(new Dimension(400, GROUPS.size() * perGroup));
        revalidate();
        repaint();
    }

    /**
     * The bars get thinner when there is little room, so all groups always fit (four
     * players on the 1000 x 700 window), and thicker up to a limit when there is more.
     *
     * @param height  the height of the chart
     * @param players how many players
     * @return the height of one line: a bar and the gap under it, 9 to 15 pixels
     */
    static int rowHeight(int height, int players) {
        int free = (height - GROUPS.size() * GROUP_SPACE) / (GROUPS.size() * Math.max(1, players));
        return Math.max(9, Math.min(15, free));
    }

    /** @return the text written beside a bar, e.g. "3", "67%" or "N/A" */
    static String label(Group group, PlayerMatchStats player) {
        int value = group.value().applyAsInt(player);
        if (value < 0) {
            return "N/A";
        }
        return value + (group.percent() ? "%" : "");
    }

    /** @return the length of a bar, 0 to {@code width}; a group with only zeros has no bars */
    static int length(Group group, PlayerMatchStats player, List<PlayerMatchStats> all, int width) {
        int max = group.percent() ? 100 : 0;
        for (PlayerMatchStats other : all) {
            max = Math.max(max, group.value().applyAsInt(other));
        }
        int value = group.value().applyAsInt(player);
        return max <= 0 || value <= 0 ? 0 : (int) Math.round((double) width * value / max);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        Font titleFont = theme.bodyFont(Font.BOLD, 14);
        int row = rowHeight(getHeight(), players.size());
        int bar = row - GAP;
        Font nameFont = theme.bodyFont(Font.PLAIN, Math.min(13, row));
        FontMetrics names = g.getFontMetrics(nameFont);
        int nameWidth = 0;
        for (PlayerMatchStats player : players) {
            nameWidth = Math.max(nameWidth, names.stringWidth(player.name()));
        }
        int barX = nameWidth + 10;
        int barWidth = Math.max(40, getWidth() - barX - 46);
        int y = 0;
        for (Group group : GROUPS) {
            g.setFont(titleFont);
            g.setColor(theme.panelText());
            y += 16;
            g.drawString(group.title(), 0, y);
            y += 6;
            for (PlayerMatchStats player : players) {
                g.setFont(nameFont);
                g.setColor(theme.panelText());
                g.drawString(player.name(), 0, y + bar - 1);
                Color colour = theme.playerColor(player.color());
                g.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 50));
                g.fill(new RoundRectangle2D.Double(barX, y, barWidth, bar, bar, bar));
                int length = length(group, player, players, barWidth);
                if (length > 0) {
                    g.setColor(colour);
                    g.fill(new RoundRectangle2D.Double(barX, y, Math.max(bar, length), bar, bar, bar));
                }
                g.setColor(theme.panelText());
                g.drawString(label(group, player), barX + barWidth + 6, y + bar - 1);
                y += row;
            }
            y += 8;
        }
        g.dispose();
    }
}
