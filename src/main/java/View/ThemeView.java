package View;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The "Choose a theme" screen (FR-UI-09): one card per theme, each with a small board
 * drawn by that theme. The player picks a card and presses "Use this theme".
 * <p>
 * The view only shows the cards and reports the buttons; the controller changes the theme.
 */
public class ThemeView extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color CHOSEN = new Color(217, 166, 46);
    private static final Color NOT_CHOSEN = new Color(200, 200, 200);

    private final JPanel cards = new JPanel(new GridLayout(1, 0, 18, 0));
    private final Map<String, JToggleButton> cardById = new LinkedHashMap<>();
    private final JButton useButton = new JButton("Use this theme");
    private final JButton backButton = new JButton("Back to Menu");
    private final JLabel currentLabel = new JLabel(" ", SwingConstants.CENTER);
    private ButtonGroup group = new ButtonGroup();

    public ThemeView() {
        setLayout(new GridBagLayout()); // keeps the content centred in the window
        setBackground(BACKGROUND);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.setOpaque(false);
        JLabel title = new JLabel("Choose a theme", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 30));
        JLabel subtitle = new JLabel("The whole game changes look. Your choice is saved for next time.",
                SwingConstants.CENTER);
        subtitle.setFont(new Font("Arial", Font.PLAIN, 15));
        currentLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        header.add(title);
        header.add(subtitle);
        header.add(currentLabel);

        cards.setOpaque(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {backButton, useButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 16));
            button.setFocusPainted(false);
            button.setPreferredSize(new Dimension(200, 44));
            buttons.add(button);
        }

        content.add(header, BorderLayout.NORTH);
        content.add(cards, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        add(content);
    }

    /**
     * Shows one card per theme and marks the theme in use.
     *
     * @param themes    the themes to offer, in the order to show them
     * @param currentId the id of the theme in use now
     */
    public void showThemes(List<Theme> themes, String currentId) {
        cards.removeAll();
        cardById.clear();
        group = new ButtonGroup();
        String currentName = "";
        for (Theme theme : themes) {
            JToggleButton card = card(theme);
            group.add(card);
            cards.add(card);
            cardById.put(theme.id(), card);
            if (theme.id().equals(currentId)) {
                currentName = theme.displayName();
            }
        }
        currentLabel.setText("In use now: " + currentName);
        choose(currentId);
        cards.revalidate();
        cards.repaint();
    }

    private JToggleButton card(Theme theme) {
        JToggleButton card = new JToggleButton();
        card.setLayout(new BorderLayout(0, 8));
        card.setFocusPainted(false);
        // The look and feel would paint a chosen toggle button blue; the gold frame is enough.
        card.setContentAreaFilled(false);
        card.setOpaque(true);
        card.setBackground(Color.WHITE);
        card.getAccessibleContext().setAccessibleName(theme.displayName());
        ThemePreview preview = new ThemePreview(theme);
        JLabel name = new JLabel(theme.displayName(), SwingConstants.CENTER);
        name.setFont(new Font("Arial", Font.BOLD, 16));
        card.add(preview, BorderLayout.CENTER);
        card.add(name, BorderLayout.SOUTH);
        card.addItemListener(e -> markChosen(card));
        markChosen(card);
        return card;
    }

    /** A thick gold frame around the chosen card, a thin grey one around the others. */
    private static void markChosen(JToggleButton card) {
        boolean chosen = card.isSelected();
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(chosen ? CHOSEN : NOT_CHOSEN, chosen ? 4 : 1),
                BorderFactory.createEmptyBorder(chosen ? 8 : 11, chosen ? 8 : 11, chosen ? 8 : 11,
                        chosen ? 8 : 11)));
    }

    /** Marks the card of this theme as chosen (does nothing for an unknown id). */
    public void choose(String id) {
        JToggleButton card = cardById.get(id);
        if (card != null) {
            card.setSelected(true);
        }
    }

    /** @return the id of the chosen card, or null if no card is chosen */
    public String getChosenId() {
        for (Map.Entry<String, JToggleButton> entry : cardById.entrySet()) {
            if (entry.getValue().isSelected()) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** @return the ids of the themes on the screen, in order */
    public List<String> getThemeIds() {
        return List.copyOf(cardById.keySet());
    }

    /** @param listener called when "Use this theme" is pressed */
    public void addUseListener(ActionListener listener) {
        useButton.addActionListener(listener);
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }
}
