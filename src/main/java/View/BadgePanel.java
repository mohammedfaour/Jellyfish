package View;

import Model.Badge;
import Model.PlayerStatistics;

import javax.swing.JPanel;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Set;

/**
 * The badges of one player (bonus, FR-H-09 proposed). A badge the player has is shown in
 * colour; one still to earn is grey with a lock. Resting the mouse on a badge says how to
 * earn it.
 */
class BadgePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int COLUMNS = 3;
    private static final Color LOCKED = new Color(150, 150, 150);

    private transient Set<Badge> earned = Set.of();

    BadgePanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(270, 180));
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** @param player whose badges to show, or null for nobody */
    void setPlayer(PlayerStatistics player) {
        earned = player == null ? Set.of() : Badge.earnedBy(player);
        repaint();
    }

    /** @return true if the badge is shown in colour now */
    boolean isShownAsEarned(Badge badge) {
        return earned.contains(badge);
    }

    /** @return the area of one badge with its title */
    Rectangle boundsOf(Badge badge) {
        int rows = (Badge.values().length + COLUMNS - 1) / COLUMNS;
        int width = getWidth() / COLUMNS;
        int height = getHeight() / rows;
        return new Rectangle(badge.ordinal() % COLUMNS * width, badge.ordinal() / COLUMNS * height, width, height);
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        for (Badge badge : Badge.values()) {
            if (boundsOf(badge).contains(event.getPoint())) {
                return badge.title() + (earned.contains(badge) ? " (earned): " : " (not yet): ") + badge.howToEarn();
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
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Theme theme = ThemeManager.get().current();
        FontMetrics metrics = g.getFontMetrics(theme.bodyFont(Font.BOLD, 13));
        for (Badge badge : Badge.values()) {
            Rectangle area = boundsOf(badge);
            boolean has = earned.contains(badge);
            int size = Math.max(16, Math.min(area.width - 12, area.height - metrics.getHeight() - 8));
            int top = area.y + Math.max(0, (area.height - size - metrics.getHeight() - 2) / 2);
            paintBadge(g, badge, has, area.x + (area.width - size) / 2.0, top, size);
            g.setFont(metrics.getFont());
            g.setColor(has ? theme.panelText()
                    : ThemedTable.mix(theme.panelText(), theme.panelBackground(), 0.3));
            String title = PodiumPanel.fit(badge.title(), metrics, area.width - 4);
            g.drawString(title, area.x + (area.width - metrics.stringWidth(title)) / 2,
                    top + size + 2 + metrics.getAscent());
        }
        g.dispose();
    }

    private static Color colourOf(Badge badge) {
        return switch (badge) {
            case FIRST_WIN -> new Color(0xD99A00);
            case HAT_TRICK -> new Color(0x7A4FBF);
            case LIGHTNING -> new Color(0x2F7FD1);
            case HARD_HERO -> new Color(0xC2352B);
            case ALL_ROUNDER -> new Color(0x1F8F62);
            case VETERAN -> new Color(0x8A5A2B);
        };
    }

    /** A round medal with the sign of the badge in the middle. */
    private static void paintBadge(Graphics2D graphics, Badge badge, boolean has, double x, double y, double size) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size, size);
        Color colour = has ? colourOf(badge) : LOCKED;
        Composite full = g.getComposite();
        if (!has) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        }
        g.setColor(ThemedTable.mix(colour, Color.BLACK, 0.3));
        g.fill(new Ellipse2D.Double(0.02, 0.02, 0.96, 0.96));
        g.setColor(colour);
        g.fill(new Ellipse2D.Double(0.07, 0.07, 0.86, 0.86));
        g.setStroke(new BasicStroke(0.025f));
        g.setColor(ThemedTable.mix(colour, Color.WHITE, 0.55));
        g.draw(new Ellipse2D.Double(0.12, 0.12, 0.76, 0.76));
        g.setColor(Color.WHITE);
        paintSign(g, badge, colour);
        g.setComposite(full);
        if (!has) {
            paintLock(g);
        }
        g.dispose();
    }

    private static void paintSign(Graphics2D g, Badge badge, Color colour) {
        switch (badge) {
            case FIRST_WIN -> g.fill(star(0.5, 0.5, 0.31));
            case HAT_TRICK -> {
                g.fill(star(0.5, 0.35, 0.16));
                g.fill(star(0.33, 0.62, 0.16));
                g.fill(star(0.67, 0.62, 0.16));
            }
            case LIGHTNING -> g.fill(shape(0.57, 0.18, 0.30, 0.55, 0.47, 0.55, 0.42, 0.82, 0.71, 0.43, 0.53, 0.43));
            case HARD_HERO -> g.fill(shape(0.26, 0.68, 0.22, 0.34, 0.38, 0.48, 0.50, 0.26, 0.62, 0.48, 0.78, 0.34,
                    0.74, 0.68));
            case ALL_ROUNDER -> { // three steps, one for each board
                g.fill(new Rectangle2D.Double(0.25, 0.56, 0.14, 0.16));
                g.fill(new Rectangle2D.Double(0.43, 0.42, 0.14, 0.30));
                g.fill(new Rectangle2D.Double(0.61, 0.27, 0.14, 0.45));
            }
            case VETERAN -> { // a die that shows five
                g.fill(new java.awt.geom.RoundRectangle2D.Double(0.27, 0.27, 0.46, 0.46, 0.12, 0.12));
                g.setColor(colour);
                double[][] dots = {{0.38, 0.38}, {0.62, 0.38}, {0.5, 0.5}, {0.38, 0.62}, {0.62, 0.62}};
                for (double[] dot : dots) {
                    g.fill(new Ellipse2D.Double(dot[0] - 0.04, dot[1] - 0.04, 0.08, 0.08));
                }
            }
        }
    }

    private static void paintLock(Graphics2D g) {
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(0.64, 0.62, 0.36, 0.36));
        g.setColor(new Color(90, 90, 90));
        g.setStroke(new BasicStroke(0.035f));
        g.draw(new java.awt.geom.Arc2D.Double(0.755, 0.675, 0.13, 0.17, 0, 180, java.awt.geom.Arc2D.OPEN));
        g.fill(new Rectangle2D.Double(0.73, 0.775, 0.18, 0.13));
    }

    /** @param points x and y of every corner, one after the other */
    private static Path2D shape(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }

    private static Path2D star(double x, double y, double radius) {
        double[] points = new double[20];
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? radius : radius * 0.42;
            double angle = Math.toRadians(-90 + 36 * i);
            points[2 * i] = x + r * Math.cos(angle);
            points[2 * i + 1] = y + r * Math.sin(angle);
        }
        return shape(points);
    }
}
