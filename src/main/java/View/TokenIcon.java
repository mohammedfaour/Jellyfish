package View;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** A gold coin with a jellyfish: the sign of the tokens (bonus, FR-T-01 proposed). */
final class TokenIcon implements Icon {

    private static final Color GOLD = new Color(244, 196, 48);
    private static final Color EDGE = new Color(150, 104, 14);
    private static final Color LIGHT = new Color(255, 232, 150);

    private final int size;

    TokenIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        g.scale(size / 100.0, size / 100.0);
        g.setColor(EDGE);
        g.fill(new Ellipse2D.Double(2, 2, 96, 96));
        g.setColor(GOLD);
        g.fill(new Ellipse2D.Double(8, 8, 84, 84));
        g.setColor(LIGHT);
        g.setStroke(new BasicStroke(5));
        g.draw(new Ellipse2D.Double(15, 15, 70, 70));

        g.setColor(EDGE);
        Path2D head = new Path2D.Double();
        head.moveTo(29, 52);
        head.curveTo(29, 20, 71, 20, 71, 52);
        head.closePath();
        g.fill(head);
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int left : new int[] {36, 50, 64}) {
            Path2D arm = new Path2D.Double();
            arm.moveTo(left, 54);
            arm.curveTo(left - 7, 61, left + 7, 67, left, 75);
            g.draw(arm);
        }
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
