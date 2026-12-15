package View;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import java.awt.Font;

/**
 * Tooltips - the explanations shown when the mouse rests on something - in the colours and
 * font of the theme in use (FR-UI-09, FR-UI-10 proposed).
 */
public final class ThemedToolTips {

    static {
        // Show the explanation soon, and keep it long enough to read.
        ToolTipManager.sharedInstance().setInitialDelay(350);
        ToolTipManager.sharedInstance().setDismissDelay(20_000);
    }

    private ThemedToolTips() {
    }

    /** @return a tooltip for the component, styled by the theme in use */
    public static JToolTip create(JComponent owner) {
        Theme theme = ThemeManager.get().current();
        JToolTip tip = new JToolTip();
        tip.setComponent(owner);
        tip.setFont(theme.bodyFont(Font.PLAIN, 14));
        tip.setBackground(theme.fieldBackground());
        tip.setForeground(theme.panelText());
        tip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.fieldBorder(), 2),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        return tip;
    }
}
