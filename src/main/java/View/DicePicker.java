package View;

import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.util.EnumMap;
import java.util.Map;

/**
 * A row with one card for each dice design (bonus, FR-UI-12 proposed). One is always chosen.
 * The row only shows the choice; the controller uses and saves it.
 */
public class DicePicker extends JPanel {

    private static final long serialVersionUID = 1L;
    /** The value on the dice of the cards. */
    private static final int SHOWN = 5;

    private final Map<DiceDesign, JToggleButton> cards = new EnumMap<>(DiceDesign.class);
    private final Map<DiceDesign, JLabel> names = new EnumMap<>(DiceDesign.class);
    private transient Theme theme = ThemeManager.get().current();

    public DicePicker() {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        add(new ThemedLabel("Choose the dice", ThemedLabel.Role.STRONG, 17, false, SwingConstants.CENTER),
                BorderLayout.NORTH);
        JPanel row = new JPanel(new GridLayout(1, 0, 8, 0));
        row.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (DiceDesign design : DiceDesign.values()) {
            JToggleButton card = card(design);
            cards.put(design, card);
            group.add(card);
            row.add(card);
        }
        add(row, BorderLayout.CENTER);
        choose(DiceDesign.CLASSIC);
        setTheme(theme);
    }

    private JToggleButton card(DiceDesign design) {
        JToggleButton card = new JToggleButton();
        card.setLayout(new BorderLayout(6, 0));
        card.setFocusPainted(false);
        card.setContentAreaFilled(false); // like the theme cards: the gold frame is enough
        card.setOpaque(true);
        card.getAccessibleContext().setAccessibleName(design.displayName() + " dice");
        card.add(new Picture(design), BorderLayout.WEST);
        JLabel name = new JLabel(design.displayName(), SwingConstants.CENTER);
        names.put(design, name);
        card.add(name, BorderLayout.CENTER);
        card.addItemListener(e -> ThemeView.markChosen(card));
        ThemeView.markChosen(card);
        return card;
    }

    /** Shows the cards in the look of this theme; the classic dice are the theme's own. */
    void setTheme(Theme theme) {
        this.theme = theme;
        for (DiceDesign design : DiceDesign.values()) {
            cards.get(design).setBackground(theme.panelBackground());
            names.get(design).setFont(theme.titleFont(15));
            names.get(design).setForeground(theme.panelText());
        }
        repaint();
    }

    /** Marks the card of this design as chosen. */
    public void choose(DiceDesign design) {
        cards.get(design).setSelected(true);
    }

    /** @return the chosen design */
    public DiceDesign getChosen() {
        for (Map.Entry<DiceDesign, JToggleButton> entry : cards.entrySet()) {
            if (entry.getValue().isSelected()) {
                return entry.getKey();
            }
        }
        return DiceDesign.CLASSIC;
    }

    /** @return the card of this design (for tests) */
    JToggleButton getCard(DiceDesign design) {
        return cards.get(design);
    }

    /** One die, as the flat board will show it. */
    private final class Picture extends JComponent {

        private static final long serialVersionUID = 1L;

        private final DiceDesign design;

        Picture(DiceDesign design) {
            this.design = design;
            setPreferredSize(new Dimension(52, 56));
            setMinimumSize(new Dimension(52, 56));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            design.paint(g, new Rectangle(0, (getHeight() - 56) / 2, 52, 56), SHOWN, theme);
            g.dispose();
        }
    }
}
