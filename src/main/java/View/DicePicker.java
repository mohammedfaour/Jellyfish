package View;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.util.EnumMap;
import java.util.Map;

/**
 * A column with one card for each dice design (bonus, FR-UI-12 proposed). One is always chosen.
 * The column only shows the choice; the controller uses and saves it.
 */
public class DicePicker extends JPanel {

    private static final long serialVersionUID = 1L;
    /** The value on the dice of the cards. */
    private static final int SHOWN = 5;

    private final Map<DiceDesign, JToggleButton> cards = new EnumMap<>(DiceDesign.class);
    private final Map<DiceDesign, JLabel> names = new EnumMap<>(DiceDesign.class);
    private transient Theme theme = ThemeManager.get().current();

    public DicePicker() {
        super(new GridLayout(0, 1, 0, 7));
        setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (DiceDesign design : DiceDesign.values()) {
            JToggleButton card = card(design);
            cards.put(design, card);
            group.add(card);
            add(card);
        }
        choose(DiceDesign.CLASSIC);
        setTheme(theme);
    }

    private JToggleButton card(DiceDesign design) {
        JToggleButton card = new StageTile(design.displayName() + " dice");
        card.setLayout(new BorderLayout(8, 0));
        card.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 30));
        card.add(new Picture(design), BorderLayout.WEST);
        JLabel name = new JLabel(design.displayName(), SwingConstants.LEFT);
        names.put(design, name);
        card.add(name, BorderLayout.CENTER);
        return card;
    }

    /** Shows the cards in the look of this theme; the classic dice are the theme's own. */
    void setTheme(Theme theme) {
        this.theme = theme;
        for (DiceDesign design : DiceDesign.values()) {
            names.get(design).setFont(theme.bodyFont(Font.BOLD, 15));
            names.get(design).setForeground(Color.WHITE);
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
            setPreferredSize(new Dimension(44, 47));
            setMinimumSize(new Dimension(44, 47));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            design.paint(g, new Rectangle(0, (getHeight() - 47) / 2, 44, 47), SHOWN, theme);
            g.dispose();
        }
    }
}
