package View;

import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;

/**
 * A label whose font and colour come from the theme in use (FR-UI-09), so it changes with
 * the theme without the screen having to set them again.
 */
public class ThemedLabel extends JLabel {

    private static final long serialVersionUID = 1L;

    /** What the label is, which decides its font. */
    public enum Role {
        /** A screen title, in the theme's title font. */
        TITLE,
        /** Ordinary text. */
        BODY,
        /** Bold text, for field names. */
        STRONG,
        /** An error message, in the theme's error colour. */
        ERROR,
        /**
         * A message whose colour the screen sets itself (for example red for a problem and
         * green for a success); only the font comes from the theme.
         */
        STATUS
    }

    private final Role role;
    private final float size;
    private final boolean onPanel;

    /**
     * @param text      the text
     * @param role      what the label is
     * @param size      the font size
     * @param onPanel   true if the label sits on a panel (not straight on the screen)
     * @param alignment {@link javax.swing.SwingConstants#LEFT}, CENTER ...
     */
    public ThemedLabel(String text, Role role, float size, boolean onPanel, int alignment) {
        super(text, alignment);
        this.role = role;
        this.size = size;
        this.onPanel = onPanel;
        // JLabel builds HTML text before the fields above are set, so with the plain font:
        // set the text again to build it with the theme's font.
        setText(text);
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
        if (role == null) { // JLabel's own constructor asks before the fields are set
            return super.getFont();
        }
        switch (role) {
            case TITLE:
                return theme().titleFont(size);
            case BODY:
                return theme().bodyFont(Font.PLAIN, size);
            case STRONG:
            case ERROR:
            case STATUS:
            default:
                return theme().bodyFont(Font.BOLD, size);
        }
    }

    @Override
    public Color getForeground() {
        if (role == null) {
            return super.getForeground();
        }
        if (role == Role.ERROR) {
            return theme().errorText();
        }
        if (role == Role.STATUS) {
            return super.getForeground();
        }
        return onPanel ? theme().panelText() : theme().screenText();
    }
}
