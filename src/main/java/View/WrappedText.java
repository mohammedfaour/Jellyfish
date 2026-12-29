package View;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * A text in the theme's font that continues on the next line when the line is full. It can
 * say how high it is for a given width, so a screen can give every text the room it needs.
 */
class WrappedText extends JPanel {

    private static final long serialVersionUID = 1L;

    private final int style;
    private final float size;
    private final boolean framed;
    private String text = "";

    /**
     * @param style  {@link Font#PLAIN} or {@link Font#BOLD}
     * @param size   the font size
     * @param framed true for a box with the theme's accent colour at its left
     */
    WrappedText(int style, float size, boolean framed) {
        this.style = style;
        this.size = size;
        this.framed = framed;
        setOpaque(false);
    }

    void setText(String text) {
        this.text = text;
        getAccessibleContext().setAccessibleName(text);
        repaint();
    }

    String getText() {
        return text;
    }

    private FontMetrics metrics() {
        return getFontMetrics(ThemeManager.get().current().bodyFont(style, size));
    }

    /** @return the height this text needs in this width */
    int heightFor(int width) {
        if (text.isEmpty()) {
            return 0;
        }
        return wrap(text, metrics(), width - (framed ? 26 : 0)).size() * metrics().getHeight() + (framed ? 16 : 0);
    }

    /** @return the text in lines that are not wider than the width; a very long word is cut */
    static List<String> wrap(String text, FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\R")) {
            String line = "";
            for (String word : paragraph.trim().split("\\s+")) {
                String longer = line.isEmpty() ? word : line + " " + word;
                if (metrics.stringWidth(longer) <= width) {
                    line = longer;
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line);
                }
                line = word;
                while (metrics.stringWidth(line) > width && line.length() > 1) {
                    int end = line.length() - 1;
                    while (end > 1 && metrics.stringWidth(line.substring(0, end)) > width) {
                        end--;
                    }
                    lines.add(line.substring(0, end));
                    line = line.substring(end);
                }
            }
            lines.add(line);
        }
        return lines;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Theme theme = ThemeManager.get().current();
        int x = 0;
        int y = 0;
        if (framed && !text.isEmpty()) {
            g.setColor(theme.fieldBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(theme.accent());
            g.fillRect(0, 0, 4, getHeight());
            x = 14;
            y = 8;
        }
        FontMetrics metrics = metrics();
        g.setFont(metrics.getFont());
        Color colour = theme.panelText();
        g.setColor(colour);
        for (String line : wrap(text, metrics, getWidth() - (framed ? 26 : 0))) {
            g.drawString(line, x, y + metrics.getAscent());
            y += metrics.getHeight();
        }
        g.dispose();
    }
}
