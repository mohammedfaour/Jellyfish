package View;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Font;

/**
 * Gives a table the colours and fonts of the theme in use, and gives them again every time
 * the player chooses another theme (FR-UI-09). The table stays light, so long text is
 * always easy to read on any theme.
 */
public final class ThemedTable {

    private ThemedTable() {
    }

    /**
     * Styles the table now and after every change of theme.
     *
     * @param table  the table
     * @param scroll the scroll pane around it
     */
    public static void style(JTable table, JScrollPane scroll) {
        apply(table, scroll, ThemeManager.get().current());
        ThemeManager.get().addListener(theme -> apply(table, scroll, theme));
    }

    static void apply(JTable table, JScrollPane scroll, Theme theme) {
        Color cells = mix(theme.panelBackground(), Color.WHITE, 0.6);
        table.setFont(theme.bodyFont(Font.PLAIN, 15));
        table.setBackground(cells);
        table.setForeground(theme.panelText());
        table.setGridColor(mix(theme.panelText(), theme.panelBackground(), 0.75));
        table.setSelectionBackground(mix(theme.accent(), Color.WHITE, 0.45));
        table.setSelectionForeground(theme.panelText());
        table.setRowHeight(Math.max(26, table.getFontMetrics(table.getFont()).getHeight() + 8));
        JTableHeader header = table.getTableHeader();
        header.setFont(theme.bodyFont(Font.BOLD, 15));
        header.setBackground(mix(theme.panelBackground(), theme.panelText(), 0.15));
        header.setForeground(theme.panelText());
        scroll.getViewport().setBackground(cells);
        scroll.setBorder(javax.swing.BorderFactory.createLineBorder(
                mix(theme.panelText(), theme.panelBackground(), 0.5)));
        table.repaint();
        header.repaint();
    }

    /**
     * @param share how much of {@code b} to use, from 0 (only {@code a}) to 1 (only {@code b})
     * @return a colour between {@code a} and {@code b}
     */
    static Color mix(Color a, Color b, double share) {
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * share),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * share),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * share));
    }
}
