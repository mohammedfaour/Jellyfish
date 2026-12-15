package View;

import Model.PlayerColor;
import Model.QuestionLevel;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.function.Consumer;

/**
 * Explains the board symbols to the players (FR-UI-07): what each special square
 * looks like and what it does.
 */
public class LegendPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public LegendPanel() {
        setLayout(new GridLayout(0, 1, 0, 4));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        add(new ThemedLabel("Legend", ThemedLabel.Role.STRONG, 14, true, javax.swing.SwingConstants.LEFT));

        // Red is used as the example colour; every colour has the same squares.
        // Each sample is drawn by the current theme, so it matches the board (FR-UI-09).
        PlayerColor red = PlayerColor.RED;
        add(entry(new SquareInfo(SquareKind.START, red, null, "#"), "Start - pieces enter here (safe)"));
        add(entry(new SquareInfo(SquareKind.PROTECTION, null, null, "\u2605"),
                "Protection - piece can't be captured"));
        add(entry(new SquareInfo(SquareKind.ARROW, red, null, "\u2191"), "Arrow - turn into your home path"));
        add(entry(new SquareInfo(SquareKind.HOME, red, null, ""), "Home path - only your colour (safe)"));
        add(entry(new SquareInfo(SquareKind.HOME, red, null, "\u2302"), "Finish - the piece is done"));
        add(entry(new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.EASY, "?"), "Easy question - 1 step"));
        add(entry(new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.MEDIUM, "?"),
                "Medium question - 2 steps"));
        add(entry(new SquareInfo(SquareKind.QUESTION, null, QuestionLevel.HARD, "?"), "Hard question - 3 steps"));
        add(entry(new SquareInfo(SquareKind.SURPRISE, null, null, "!"), "Surprise (safe)"));
        add(entry(null, "Double Block - can't be passed"));
    }

    /** @param square the square to draw, or null for the Double Block mark */
    private static JPanel entry(SquareInfo square, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);

        SampleSquare sample = new SampleSquare(square);
        String explanation = "<html><div style='width:240px'>" + BoardHints.describeKind(square)
                + "</div></html>";
        sample.setToolTipText(explanation); // shown when the mouse rests on it (FR-UI-10)

        JLabel label = new ThemedLabel(text, ThemedLabel.Role.BODY, 13, true, javax.swing.SwingConstants.LEFT);

        label.setToolTipText(explanation);
        row.add(sample);
        row.add(label);
        return row;
    }

    /** One square of the legend, drawn by the theme in use; redrawn when the theme changes. */
    private static final class SampleSquare extends JComponent {

        private static final long serialVersionUID = 1L;

        private final transient SquareInfo square;
        private final transient Consumer<Theme> repaintOnChange = theme -> repaint();

        @Override
        public javax.swing.JToolTip createToolTip() {
            return ThemedToolTips.create(this);
        }

        SampleSquare(SquareInfo square) {
            this.square = square;
            setPreferredSize(new Dimension(24, 24));
        }

        @Override
        public void addNotify() {
            super.addNotify();
            ThemeManager.get().addListener(repaintOnChange);
        }

        @Override
        public void removeNotify() {
            ThemeManager.get().removeListener(repaintOnChange);
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme theme = ThemeManager.get().current();
            Rectangle bounds = new Rectangle(0, 0, getWidth() - 1, getHeight() - 1);
            if (square == null) {
                theme.paintSquare(g, new SquareInfo(SquareKind.REGULAR, null, null, ""), bounds);
                theme.paintDoubleBlock(g, bounds);
            } else {
                theme.paintSquare(g, square, bounds);
            }
            g.dispose();
        }
    }
}
