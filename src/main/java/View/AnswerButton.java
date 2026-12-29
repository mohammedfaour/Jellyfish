package View;

import Model.MistakeFile;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * One of the four options on the review screen (bonus, FR-Q-10 proposed): its letter in a
 * circle, its text on as many lines as needed, and at the right what it is, such as "Right
 * answer". A right and a wrong option differ in colour, in sign and in words, so nobody
 * depends on the colour alone.
 */
class AnswerButton extends JButton {

    private static final long serialVersionUID = 1L;

    /** What is known about the option now. */
    enum Mark {
        NONE(null, null),
        RIGHT(new Color(200, 235, 200), new Color(30, 120, 50)),
        WRONG(new Color(245, 195, 195), new Color(180, 30, 30));

        private final Color fill;
        private final Color ink;

        Mark(Color fill, Color ink) {
            this.fill = fill;
            this.ink = ink;
        }
    }

    private static final int CIRCLE = 26;
    private static final int LEFT = 48;
    private static final int PADDING = 7;
    /** Text on the light green and the light red, which are the same in every theme. */
    private static final Color DARK = new Color(35, 35, 35);

    private final int index;
    private String option = "";
    private String note = "";
    private Mark mark = Mark.NONE;

    /** @param index 0 for A ... 3 for D */
    AnswerButton(int index) {
        this.index = index;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    /**
     * @param option     the text of the option
     * @param mark       right, wrong, or nothing known
     * @param note       a few words at the right, or an empty text
     * @param canBeChosen true if the player may choose it now
     */
    void show(String option, Mark mark, String note, boolean canBeChosen) {
        this.option = option;
        this.mark = mark;
        this.note = note;
        setEnabled(canBeChosen);
        setCursor(Cursor.getPredefinedCursor(canBeChosen ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        getAccessibleContext().setAccessibleName(MistakeFile.letter(index) + ". " + option
                + (note.isEmpty() ? "" : " (" + note + ")"));
        repaint();
    }

    Mark getMark() {
        return mark;
    }

    String getNote() {
        return note;
    }

    private FontMetrics metrics(int style, float size) {
        return getFontMetrics(ThemeManager.get().current().bodyFont(style, size));
    }

    private List<String> lines(int width) {
        int noteWidth = note.isEmpty() ? 0 : metrics(Font.BOLD, 13).stringWidth(note) + 44;
        return WrappedText.wrap(option, metrics(Font.PLAIN, 15), Math.max(40, width - LEFT - 14 - noteWidth));
    }

    /** @return the height the option needs in this width */
    int heightFor(int width) {
        return Math.max(CIRCLE, lines(width).size() * metrics(Font.PLAIN, 15).getHeight()) + 2 * PADDING;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Theme theme = ThemeManager.get().current();
        boolean pointed = isEnabled() && (getModel().isRollover() || isFocusOwner());
        Color fill = mark == Mark.NONE ? theme.fieldBackground() : mark.fill;
        Color text = mark == Mark.NONE ? theme.panelText() : DARK;
        Color edge = mark != Mark.NONE ? mark.ink : pointed ? theme.accent() : theme.fieldBorder();

        g.setColor(pointed ? ThemedTable.mix(fill, theme.accent(), 0.18) : fill);
        RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
        g.fill(shape);
        g.setColor(edge);
        g.setStroke(new BasicStroke(mark != Mark.NONE || pointed ? 2f : 1f));
        g.draw(shape);

        double top = (getHeight() - CIRCLE) / 2.0;
        g.setColor(mark == Mark.NONE ? ThemedTable.mix(theme.panelText(), fill, 0.15) : mark.ink);
        g.fill(new Ellipse2D.Double(11, top, CIRCLE, CIRCLE));
        FontMetrics bold = metrics(Font.BOLD, 14);
        g.setFont(bold.getFont());
        g.setColor(mark == Mark.NONE ? fill : Color.WHITE);
        String letter = MistakeFile.letter(index);
        g.drawString(letter, 11 + (CIRCLE - bold.stringWidth(letter)) / 2f,
                (float) (top + (CIRCLE - bold.getHeight()) / 2.0 + bold.getAscent()));

        FontMetrics plain = metrics(Font.PLAIN, 15);
        List<String> lines = lines(getWidth());
        int y = (getHeight() - lines.size() * plain.getHeight()) / 2 + plain.getAscent();
        g.setFont(plain.getFont());
        g.setColor(text);
        for (String line : lines) {
            g.drawString(line, LEFT, y);
            y += plain.getHeight();
        }
        if (!note.isEmpty()) {
            paintNote(g);
        }
        g.dispose();
    }

    /** The sign (a tick or a cross) and the words at the right. */
    private void paintNote(Graphics2D g) {
        FontMetrics small = metrics(Font.BOLD, 13);
        int x = getWidth() - 14 - small.stringWidth(note);
        g.setFont(small.getFont());
        g.setColor(mark == Mark.NONE ? ThemeManager.get().current().panelText() : mark.ink);
        g.drawString(note, x, (getHeight() - small.getHeight()) / 2 + small.getAscent());
        if (mark == Mark.NONE) {
            return;
        }
        double middle = getHeight() / 2.0;
        Path2D sign = new Path2D.Double();
        if (mark == Mark.RIGHT) {
            sign.moveTo(x - 20, middle);
            sign.lineTo(x - 15.5, middle + 5);
            sign.lineTo(x - 8, middle - 5);
        } else {
            sign.moveTo(x - 19, middle - 5);
            sign.lineTo(x - 9, middle + 5);
            sign.moveTo(x - 9, middle - 5);
            sign.lineTo(x - 19, middle + 5);
        }
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sign);
    }
}
