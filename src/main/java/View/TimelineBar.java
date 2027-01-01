package View;

import Model.Timeline;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * The bar of the Time Travel screen (bonus, FR-TT-02 proposed): the whole game from left to
 * right, a coloured mark for every key moment, a small dot for every choice a person made,
 * and a handle at the step shown. Clicking or dragging on the bar goes to that step.
 */
final class TimelineBar extends JComponent {

    private static final long serialVersionUID = 1L;
    static final int SIDE = 14;
    private static final int TRACK_HEIGHT = 10;

    private transient List<Timeline.Moment> moments = List.of();
    private transient Set<Integer> decisions = Set.of();
    private int position;
    private transient IntConsumer stepListener = step -> { };

    TimelineBar() {
        setPreferredSize(new Dimension(600, 46));
        setToolTipText("Click or drag to travel to any moment of the game");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                stepListener.accept(stepAt(e.getX()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                stepListener.accept(stepAt(e.getX()));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** The colour of the mark of a key moment; the same colours as the legend. */
    static Color colorOf(Timeline.Moment moment) {
        return switch (moment) {
            case CAPTURE -> new Color(205, 52, 52);
            case RIGHT_ANSWER -> new Color(46, 160, 67);
            case WRONG_ANSWER -> new Color(232, 140, 30);
            case SURPRISE -> new Color(142, 68, 173);
            case FINISH -> new Color(212, 170, 20);
            default -> new Color(150, 150, 150);
        };
    }

    /**
     * @param moments   the moment of every step, step 1 first
     * @param decisions the steps at which a person had a choice
     */
    void show(List<Timeline.Moment> moments, Set<Integer> decisions) {
        this.moments = List.copyOf(moments);
        this.decisions = Set.copyOf(decisions);
        position = 0;
        repaint();
    }

    void setPosition(int step) {
        position = Math.max(0, Math.min(step, moments.size()));
        repaint();
    }

    int getPosition() {
        return position;
    }

    void setStepListener(IntConsumer listener) {
        stepListener = listener;
    }

    /** @return the number of steps the bar shows */
    int stepCount() {
        return moments.size();
    }

    /** @return the step under an x position: 0 at the left end, the last step at the right end */
    int stepAt(int x) {
        int width = Math.max(1, getWidth() - 2 * SIDE);
        double part = (x - SIDE) / (double) width;
        return (int) Math.round(Math.max(0, Math.min(1, part)) * moments.size());
    }

    /** @return the x position of a step */
    double xOf(int step) {
        int width = Math.max(1, getWidth() - 2 * SIDE);
        return SIDE + (moments.isEmpty() ? 0 : width * step / (double) moments.size());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        int middle = getHeight() / 2 + 4;
        RoundRectangle2D track = new RoundRectangle2D.Double(SIDE, middle - TRACK_HEIGHT / 2.0,
                getWidth() - 2.0 * SIDE, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
        g.setColor(new Color(255, 255, 255, 200));
        g.fill(track);
        // the part already watched, in the theme's colour
        g.setColor(theme.accent());
        g.fill(new RoundRectangle2D.Double(SIDE, middle - TRACK_HEIGHT / 2.0,
                Math.max(TRACK_HEIGHT, xOf(position) - SIDE), TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT));
        g.setColor(new Color(90, 90, 90));
        g.draw(track);

        g.setStroke(new BasicStroke(2.4f));
        for (int step = 1; step <= moments.size(); step++) {
            Timeline.Moment moment = moments.get(step - 1);
            if (moment.isKey()) {
                double x = xOf(step);
                g.setColor(colorOf(moment));
                g.drawLine((int) x, middle - TRACK_HEIGHT, (int) x, middle + TRACK_HEIGHT);
            }
        }
        g.setColor(theme.panelText());
        for (int step : decisions) {
            double x = xOf(step);
            g.fill(new Ellipse2D.Double(x - 2.5, middle - TRACK_HEIGHT - 9, 5, 5));
        }
        double knob = xOf(position);
        g.setStroke(new BasicStroke(2f));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(knob - 9, middle - 9, 18, 18));
        g.setColor(theme.accent().darker());
        g.draw(new Ellipse2D.Double(knob - 9, middle - 9, 18, 18));
        g.dispose();
    }
}
