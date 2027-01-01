package View;

import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** A dark glass tile to choose a board or dice; the chosen one gets a gold ring and a tick. */
class StageTile extends JToggleButton {
    private static final long serialVersionUID = 1L;
    private static final Color GOLD = new Color(255, 200, 70);

    StageTile(String name) {
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        getAccessibleContext().setAccessibleName(name);
    }

    private RoundRectangle2D shape(double in) {
        return new RoundRectangle2D.Double(in, in, getWidth() - 2 * in, getHeight() - 2 * in, 18 - in, 18 - in);
    }

    static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = smooth(graphics);
        g.setColor(new Color(8, 14, 22, isSelected() ? 205 : getModel().isRollover() ? 175 : 130));
        g.fill(shape(1));
        g.dispose();
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        Graphics2D g = smooth(graphics);
        if (isSelected()) {
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(3f));
            g.draw(shape(1.5));
            int x = getWidth() - 29;
            int y = 8;
            g.fillOval(x, y, 21, 21);
            g.setColor(new Color(40, 28, 4));
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D tick = new Path2D.Double();
            tick.moveTo(x + 5.5, y + 11);
            tick.lineTo(x + 9.2, y + 14.5);
            tick.lineTo(x + 15.4, y + 7.3);
            g.draw(tick);
        } else {
            g.setColor(new Color(255, 255, 255, getModel().isRollover() ? 190 : 55));
            g.setStroke(new BasicStroke(getModel().isRollover() ? 2f : 1f));
            g.draw(shape(1.5));
        }
        if (isFocusOwner()) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {4f, 3f}, 0f));
            g.draw(shape(5));
        }
        g.dispose();
    }
}
