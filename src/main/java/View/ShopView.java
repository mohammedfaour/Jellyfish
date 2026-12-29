package View;

import Model.PieceCharacter;
import Model.PlayerColor;
import Model.TokenShop;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The token shop (bonus, FR-T-02 proposed): the characters with their prices, and the tokens
 * of the chosen player.
 * <p>
 * The view only shows what the {@link TokenShop} says and tells the controller what was
 * pressed. The screen is drawn by the theme in use (FR-UI-09).
 */
public class ShopView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    private static final String CHARACTERS = "CHARACTERS";
    private static final String MESSAGE = "MESSAGE";
    /** How tokens are earned; shown until something is bought or used. */
    static final String HINT = "Finish a game for 10 tokens, and 20 more for every player behind you. "
            + "Medium counts double, Hard three times.";

    private final JComboBox<String> playerBox = ThemedInputs.style(new JComboBox<>());
    private final JLabel balanceLabel = new ThemedLabel(" ", ThemedLabel.Role.STRONG, 20, false,
            SwingConstants.RIGHT);
    private final List<CharacterCard> characters = new ArrayList<>();
    private final JLabel noteLabel = new ThemedLabel(HINT, ThemedLabel.Role.BODY, 14, true, SwingConstants.CENTER);
    private final JLabel messageLabel = new ThemedLabel(" ", ThemedLabel.Role.BODY, 18, true, SwingConstants.CENTER);
    private final CardLayout cards = new CardLayout();
    private final JPanel centre = new JPanel(cards);
    private final JButton backButton = new ThemedButton("Back", false, 17);

    /** True while the controller fills the list of players: that is not a choice. */
    private boolean filling;
    private transient Consumer<PieceCharacter> characterListener = character -> { };

    public ShopView() {
        super(new BorderLayout(0, 10), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(16, 30, 12, 30));
        add(createTop(), BorderLayout.NORTH);
        centre.setOpaque(false);
        centre.add(createCharacters(), CHARACTERS);
        ThemedPanel message = new ThemedPanel(new BorderLayout(), Kind.CARD);
        message.add(messageLabel, BorderLayout.CENTER);
        centre.add(message, MESSAGE);
        add(centre, BorderLayout.CENTER);

        backButton.setPreferredSize(new Dimension(190, 46));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        buttons.add(backButton);
        add(buttons, BorderLayout.SOUTH);
        showMessage("The shop is closed.");
    }

    private JPanel createTop() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        left.setOpaque(false);
        playerBox.setToolTipText("Who is buying");
        left.add(playerBox);
        // Both sides are equally wide, so the title is in the middle of the screen.
        left.setPreferredSize(new Dimension(230, 46));
        balanceLabel.setPreferredSize(new Dimension(230, 46));
        balanceLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        balanceLabel.setIconTextGap(8);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(left, BorderLayout.WEST);
        top.add(new ThemedLabel("Token Shop", ThemedLabel.Role.TITLE, 32, false, SwingConstants.CENTER),
                BorderLayout.CENTER);
        top.add(balanceLabel, BorderLayout.EAST);
        return top;
    }

    private JPanel createCharacters() {
        JPanel grid = new JPanel(new GridLayout(2, 0, 12, 12));
        grid.setOpaque(false);
        PlayerColor[] colours = PlayerColor.values();
        for (PieceCharacter character : PieceCharacter.values()) {
            // Every colour is shown: a character takes the colour the player chooses for the game.
            int shift = character.ordinal() / colours.length;
            CharacterCard card = new CharacterCard(character,
                    colours[(character.ordinal() + shift) % colours.length]);
            card.getButton().addActionListener(e -> characterListener.accept(character));
            characters.add(card);
            grid.add(card);
        }
        ThemedPanel panel = new ThemedPanel(new BorderLayout(0, 8), Kind.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 28, 18, 28));
        panel.add(grid, BorderLayout.CENTER);
        panel.add(noteLabel, BorderLayout.SOUTH);
        return panel;
    }

    /**
     * Fills the list of players.
     *
     * @param names    everyone who has tokens or characters
     * @param selected the player to show first; one of the names
     */
    public void setPlayers(List<String> names, String selected) {
        filling = true;
        playerBox.removeAllItems();
        names.forEach(playerBox::addItem);
        playerBox.setSelectedItem(selected);
        playerBox.setVisible(!names.isEmpty());
        ThemedInputs.apply(playerBox, ThemeManager.get().current()); // as wide as the longest name
        filling = false;
    }

    /** Shows the tokens of a player and what the player can do with every character. */
    public void showShop(TokenShop shop, String player) {
        int balance = shop.balance(player);
        balanceLabel.setIcon(new TokenIcon(26));
        balanceLabel.setText(balance == 1 ? "1 token" : balance + " tokens");
        for (CharacterCard card : characters) {
            card.show(shop.offer(player, card.getCharacter()), shop.missing(player, card.getCharacter()));
        }
        cards.show(centre, CHARACTERS);
    }

    /** @param note the line under the characters, for example what was bought now */
    public void showNote(String note) {
        noteLabel.setText(note);
    }

    /** Shows the line that says how tokens are earned. */
    public void showHint() {
        showNote(HINT);
    }

    /** Shows a message instead of the characters. */
    public void showMessage(String message) {
        // HTML, so that a long message continues on the next line.
        messageLabel.setText("<html><div style='text-align:center'>" + message + "</div></html>");
        balanceLabel.setIcon(null);
        balanceLabel.setText(" ");
        cards.show(centre, MESSAGE);
    }

    /** @param listener called with the character whose button was pressed */
    public void setCharacterListener(Consumer<PieceCharacter> listener) {
        characterListener = listener;
    }

    /** @param listener called with the player chosen in the list */
    public void addPlayerListener(Consumer<String> listener) {
        playerBox.addActionListener(e -> {
            if (!filling && playerBox.getSelectedItem() != null) {
                listener.accept((String) playerBox.getSelectedItem());
            }
        });
    }

    /** @param listener called when "Back" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }

    // ------------------------------------------------------------------ for the tests

    /** @return the button of a character, e.g. with the text "Buy" */
    public JButton getButton(PieceCharacter character) {
        return characters.get(character.ordinal()).getButton();
    }

    /** @return the player shown now, or null if the list is empty */
    public String getPlayer() {
        return (String) playerBox.getSelectedItem();
    }

    /** Chooses a player in the list, as the user does. */
    public void choosePlayer(String name) {
        playerBox.setSelectedItem(name);
    }

    /** @return for example "310 tokens" */
    public String getBalanceText() {
        return balanceLabel.getText();
    }

    public String getNote() {
        return noteLabel.getText();
    }

    /** @return the message shown instead of the characters, or an empty text */
    public String getMessage() {
        return messageLabel.isShowing() || messageLabel.getParent().isVisible() ? messageLabel.getText() : "";
    }

    public void pressBack() {
        backButton.doClick(0);
    }
}
