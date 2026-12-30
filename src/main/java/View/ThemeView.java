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
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The "Choose a theme" screen (FR-UI-09), the first step of a new game: one card per
 * theme, each with a small board drawn by that theme. No card is chosen when the screen
 * opens, and "Next" stays disabled until the player clicks a card, so every game starts
 * with a theme the player picked.
 * <p>
 * The view only shows the cards and reports the buttons; the controller changes the theme.
 */
public class ThemeView extends ThemedPanel {

    private static final long serialVersionUID = 1L;
    private static final Color CHOSEN = new Color(217, 166, 46);
    private static final Color NOT_CHOSEN = new Color(170, 170, 170);

    private final JPanel cards = new JPanel(new GridLayout(1, 0, 18, 0));
    private final Map<String, JToggleButton> cardById = new LinkedHashMap<>();
    private final JButton nextButton = new ThemedButton("Next", true, 16);
    private final JButton backButton = new ThemedButton("Back to Menu", false, 16);
    private ButtonGroup group = new ButtonGroup();
    /** The dice to choose from, under the themes (bonus, FR-UI-12 proposed). */
    private final DicePicker dicePicker = new DicePicker();

    public ThemeView() {
        super(new GridBagLayout(), Kind.SCREEN); // keeps the content centred in the window

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.setOpaque(false);
        JLabel title = new ThemedLabel("Choose a theme", ThemedLabel.Role.TITLE, 32, false,
                SwingConstants.CENTER);
        JLabel subtitle = new ThemedLabel("Pick the board and the dice for this game, then press Next.",
                ThemedLabel.Role.BODY, 16, false, SwingConstants.CENTER);
        header.add(title);
        header.add(subtitle);

        cards.setOpaque(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {backButton, nextButton}) {
            button.setPreferredSize(new Dimension(200, 50));
            buttons.add(button);
        }

        content.add(header, BorderLayout.NORTH);
        JPanel choices = new JPanel(new BorderLayout(0, 14));
        choices.setOpaque(false);
        choices.add(cards, BorderLayout.CENTER);
        choices.add(dicePicker, BorderLayout.SOUTH);
        content.add(choices, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        add(content);
    }

    /**
     * Shows one card per theme, none of them chosen, and disables "Next" until the
     * player chooses one.
     *
     * @param themes the themes to offer, in the order to show them
     */
    public void showThemes(List<Theme> themes) {
        cards.removeAll();
        cardById.clear();
        group = new ButtonGroup();
        for (Theme theme : themes) {
            JToggleButton card = card(theme);
            group.add(card);
            cards.add(card);
            cardById.put(theme.id(), card);
            card.addItemListener(e -> {
                if (card.isSelected()) {
                    dicePicker.setTheme(theme); // the classic dice are the ones of this theme
                }
            });
        }
        dicePicker.setTheme(ThemeManager.get().current());
        nextButton.setEnabled(false);
        cards.revalidate();
        cards.repaint();
    }

    /** @return true if "Next" can be pressed (a card is chosen) */
    public boolean isNextEnabled() {
        return nextButton.isEnabled();
    }

    private JToggleButton card(Theme theme) {
        JToggleButton card = new JToggleButton();
        card.setLayout(new BorderLayout(0, 8));
        card.setFocusPainted(false);
        // The look and feel would paint a chosen toggle button blue; the gold frame is enough.
        card.setContentAreaFilled(false);
        card.setOpaque(true);
        card.setBackground(theme.panelBackground());
        card.getAccessibleContext().setAccessibleName(theme.displayName());
        ThemePreview preview = new ThemePreview(theme);
        // Each card's name is written in its own theme's font, a first taste of the theme.
        JLabel name = new JLabel(theme.displayName(), SwingConstants.CENTER);
        name.setFont(theme.titleFont(18));
        name.setForeground(theme.panelText());
        card.add(preview, BorderLayout.CENTER);
        card.add(name, BorderLayout.SOUTH);
        card.addItemListener(e -> {
            markChosen(card);
            nextButton.setEnabled(getChosenId() != null);
        });
        markChosen(card);
        return card;
    }

    /** A thick gold frame around the chosen card, a thin grey one around the others. */
    static void markChosen(JToggleButton card) {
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

    /** @return the dice to choose from; one design is always chosen (bonus, FR-UI-12 proposed) */
    public DicePicker getDicePicker() {
        return dicePicker;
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

    /** @param listener called when "Next" is pressed */
    public void addNextListener(ActionListener listener) {
        nextButton.addActionListener(listener);
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }
}
