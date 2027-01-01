package View;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The "Choose a theme" screen (FR-UI-09), the first step of a new game: the boards on the
 * left, the dice on the right, and between them the {@link BoardStage} with the real board.
 * The whole screen takes the look of the card that is clicked. No card is chosen when the
 * screen opens, and "Next" stays disabled until the player clicks a card, so every game
 * starts with a theme the player picked.
 * <p>
 * The view only shows the cards and reports the buttons; the controller changes the theme.
 */
public class ThemeView extends ThemedPanel {

    private static final long serialVersionUID = 1L;
    private static final String NOTHING_CHOSEN = "Choose your board";
    /** The tiles grow with the window, but not past these heights. */
    private static final int BOARD_TILE = 150;
    private static final int DICE_TILE = 100;
    /** How long one scene fades into the next, in nanoseconds. */
    private static final float FADE = 350e6f;

    private final JPanel cards = new JPanel(new GridLayout(0, 1, 0, 9));
    private final Map<String, JToggleButton> cardById = new LinkedHashMap<>();
    /** The theme the screen shows now; the game changes its theme only after "Next". */
    private transient Theme shown = ThemeManager.get().current();
    private final JButton nextButton = new StageButton("Next", true);
    private final JButton backButton = new StageButton("Back to Menu", false);
    private ButtonGroup group = new ButtonGroup();
    /** The dice to choose from (bonus, FR-UI-12 proposed). */
    private final DicePicker dicePicker = new DicePicker();
    private final BoardStage stage = new BoardStage();
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel boardsLabel = new JLabel("Boards");
    private final JLabel diceLabel = new JLabel("Dice");
    /** The scene of the shown theme, and which theme and size it was made for. */
    private transient BufferedImage scene;
    private String sceneOf = "";
    /** The scene that fades away, or null. */
    private transient BufferedImage before;
    private long changedAt;
    private final Timer fade = new Timer(25, e -> repaint());

    public ThemeView() {
        super(new BorderLayout(14, 0), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        cards.setOpaque(false);
        add(column(boardsLabel, cards, 4 * BOARD_TILE, backButton), BorderLayout.WEST);
        add(column(diceLabel, dicePicker, DiceDesign.values().length * DICE_TILE, nextButton), BorderLayout.EAST);
        JPanel middle = new JPanel(new BorderLayout());
        middle.setOpaque(false);
        middle.add(title, BorderLayout.NORTH);
        middle.add(stage, BorderLayout.CENTER);
        add(middle, BorderLayout.CENTER);
        for (DiceDesign design : DiceDesign.values()) {
            dicePicker.getCard(design).addItemListener(e -> stage.setDice(dicePicker.getChosen()));
        }
        show(shown, NOTHING_CHOSEN);
    }

    /** A heading, tiles that grow with the window but not past a good height, and a button at the bottom. */
    private static JPanel column(JLabel label, JPanel tiles, int mostHeight, JButton button) {
        JPanel column = new JPanel(new BorderLayout(0, 9));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(196, 400));
        button.setPreferredSize(new Dimension(196, 52));
        column.add(label, BorderLayout.NORTH);
        JPanel holder = new JPanel(null) {
            private static final long serialVersionUID = 1L;

            @Override
            public void doLayout() {
                tiles.setBounds(0, 0, getWidth(), Math.min(getHeight(), mostHeight));
            }
        };
        holder.setOpaque(false);
        holder.add(tiles);
        column.add(holder, BorderLayout.CENTER);
        column.add(button, BorderLayout.SOUTH);
        return column;
    }

    /** Shows this theme behind, on the stage and on the buttons; the game still uses the old one. */
    private void show(Theme theme, String text) {
        if (theme != shown && isShowing()) {
            before = scene();
            changedAt = System.nanoTime();
            fade.start();
        }
        shown = theme;
        stage.setTheme(theme);
        dicePicker.setTheme(theme);
        title.setText(text);
        title.setFont(theme.titleFont(40));
        title.setForeground(Color.WHITE);
        for (JLabel label : new JLabel[] {boardsLabel, diceLabel}) {
            label.setFont(theme.bodyFont(Font.BOLD, 17));
            label.setForeground(Color.WHITE);
        }
        repaint();
    }

    /** The theme's own scene, a little darker so that the board and the tiles stand out; kept, as the board turns. */
    private BufferedImage scene() {
        String key = shown.id() + getWidth() + "x" + getHeight();
        if (!key.equals(sceneOf)) {
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = StageTile.smooth(image.getGraphics());
            shown.paintScreen(g, w, h);
            g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, Math.max(w, h) * 0.62f, new float[] {0f, 1f},
                    new Color[] {new Color(4, 10, 18, 70), new Color(4, 10, 18, 190)}));
            g.fillRect(0, 0, w, h);
            g.dispose();
            scene = image;
            sceneOf = key;
        }
        return scene;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = StageTile.smooth(graphics);
        g.drawImage(scene(), 0, 0, getWidth(), getHeight(), null);
        float left = before == null ? 0 : 1 - (System.nanoTime() - changedAt) / FADE;
        if (left > 0) {
            g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1, left)));
            g.drawImage(before, 0, 0, getWidth(), getHeight(), null);
        } else {
            before = null;
            fade.stop();
        }
        g.dispose();
    }

    /** A button in the look of the theme that is shown, not of the theme in use. */
    private final class StageButton extends ThemedButton {
        private static final long serialVersionUID = 1L;

        StageButton(String text, boolean primary) {
            super(text, primary, 17);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = StageTile.smooth(graphics);
            ButtonState state = ButtonState.of(getModel());
            shown.paintButton(g, new Rectangle(0, 0, getWidth(), getHeight()), isPrimary(), state);
            g.setFont(shown.bodyFont(Font.BOLD, 17));
            FontMetrics m = g.getFontMetrics();
            g.setColor(shown.buttonText(isPrimary(), state));
            int shift = state == ButtonState.PRESSED ? shown.pressedTextShift() : 0;
            g.drawString(getText(), (getWidth() - m.stringWidth(getText())) / 2,
                    (getHeight() - 4 - m.getHeight()) / 2 + m.getAscent() + shift);
            if (isFocusOwner()) {
                g.setColor(shown.accent());
                g.drawRoundRect(5, 5 + shift, getWidth() - 11, getHeight() - 16, 8, 8);
            }
            g.dispose();
        }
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
                    show(theme, theme.displayName());
                }
            });
        }
        show(ThemeManager.get().current(), NOTHING_CHOSEN);
        nextButton.setEnabled(false);
        cards.revalidate();
        cards.repaint();
    }

    /** @return true if "Next" can be pressed (a card is chosen) */
    public boolean isNextEnabled() {
        return nextButton.isEnabled();
    }

    private JToggleButton card(Theme theme) {
        JToggleButton card = new StageTile(theme.displayName());
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        card.add(new ThemePreview(theme), BorderLayout.CENTER);
        card.addItemListener(e -> nextButton.setEnabled(getChosenId() != null));
        return card;
    }

    /** Marks the card of this theme as chosen (does nothing for an unknown id). */
    public void choose(String id) {
        JToggleButton card = cardById.get(id);
        if (card != null) {
            card.setSelected(true);
        }
    }

    /** @return the big board in the middle (for tests) */
    BoardStage getStage() {
        return stage;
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
