package View;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * A button drawn by the theme in use (FR-UI-09). It asks the theme for its look every
 * time it is painted, so it changes as soon as the player chooses another theme.
 * It is still a normal {@link JButton}: listeners, keyboard and focus work as usual.
 */
public class ThemedButton extends JButton {

    private static final long serialVersionUID = 1L;

    private final boolean primary;
    private final float fontSize;

    /**
     * @param text     the text on the button
     * @param primary  true for the main action of the screen (drawn stronger)
     * @param fontSize the size of the text
     */
    public ThemedButton(String text, boolean primary, float fontSize) {
        super(text);
        this.primary = primary;
        this.fontSize = fontSize;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    /** @return true if this is the main action of its screen */
    public boolean isPrimary() {
        return primary;
    }

    /** Tooltips in the theme's colours and font (FR-UI-10, proposed). */
    @Override
    public javax.swing.JToolTip createToolTip() {
        return ThemedToolTips.create(this);
    }

    private Theme theme() {
        return ThemeManager.get().current();
    }

    @Override
    public Font getFont() {
        // Called by JButton's own constructor too, before the fields are set.
        return fontSize == 0 ? super.getFont() : theme().bodyFont(Font.BOLD, fontSize);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        FontMetrics metrics = getFontMetrics(getFont());
        return new Dimension(metrics.stringWidth(getText()) + 44, metrics.getHeight() + 22);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = theme();
        ButtonState state = ButtonState.of(getModel());
        theme.paintButton(g, new Rectangle(0, 0, getWidth(), getHeight()), primary, state);

        g.setFont(getFont());
        FontMetrics metrics = g.getFontMetrics();
        int shift = state == ButtonState.PRESSED ? theme.pressedTextShift() : 0;
        int x = (getWidth() - metrics.stringWidth(getText())) / 2;
        int y = (getHeight() - 4 - metrics.getHeight()) / 2 + metrics.getAscent() + shift;
        g.setColor(theme.buttonText(primary, state));
        g.drawString(getText(), x, y);

        if (isFocusOwner()) {
            // Keyboard users must see which button Enter or Space will press.
            g.setColor(theme.accent());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
                    new float[] {4f, 3f}, 0f));
            g.drawRoundRect(5, 5 + shift, getWidth() - 11, getHeight() - 16, 8, 8);
        }
        g.dispose();
    }
}
