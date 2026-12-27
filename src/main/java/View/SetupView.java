package View;

import Model.Difficulty;
import Model.PlayerColor;
import Model.PlayerType;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Game setup screen (FR-UI-02, FR-G-01..03): number of players (2-4), difficulty,
 * and a name, a colour and who plays (a person or the computer, bonus) for every player.
 * <p>
 * The view only collects and shows data. The controller reads the values through
 * the getters, checks them, and calls {@link #showError(String)} when needed.
 */
public class SetupView extends ThemedPanel {

    private static final long serialVersionUID = 1L;

    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;


    private final JComboBox<Integer> playerCountBox = new JComboBox<>(new Integer[] {2, 3, 4});
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());
    private final ArrayList<PlayerRow> rows = new ArrayList<>();
    private final JLabel errorLabel = new ThemedLabel(" ", ThemedLabel.Role.ERROR, 14, true,
            SwingConstants.LEFT);
    private final JButton startButton = new ThemedButton("Start Game", true, 17);
    private final JButton backButton = new ThemedButton("Back to Menu", false, 17);

    public SetupView() {
        super(new BorderLayout(0, 18), Kind.SCREEN);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        add(new ThemedLabel("New Game", ThemedLabel.Role.TITLE, 34, false, SwingConstants.CENTER),
                BorderLayout.NORTH);

        // The form sits on a card in the middle of the screen (FR-UI-09).
        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        ThemedPanel card = new ThemedPanel(new BorderLayout(), Kind.CARD);
        card.add(createForm(), BorderLayout.CENTER);
        middle.add(card);
        add(middle, BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        playerCountBox.addActionListener(e -> updateVisibleRows());
        updateVisibleRows();
    }

    private JPanel createForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(label("Number of players:"), c);
        c.gridx = 1;
        ThemedInputs.style(playerCountBox);
        form.add(playerCountBox, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(label("Difficulty:"), c);
        c.gridx = 1;
        ThemedInputs.style(difficultyBox);
        form.add(difficultyBox, c);

        JPanel rowsPanel = new JPanel();
        // BoxLayout gives no space to hidden rows, so the form stays compact.
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        rowsPanel.setOpaque(false);
        PlayerColor[] colors = PlayerColor.values();
        for (int i = 0; i < MAX_PLAYERS; i++) {
            PlayerRow row = new PlayerRow(i + 1, colors[i]); // different default colour per row
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            rows.add(row);
            rowsPanel.add(row);
        }
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        c.insets = new Insets(16, 0, 6, 0);
        form.add(rowsPanel, c);

        c.gridy = 3;
        form.add(errorLabel, c);
        return form;
    }

    private JPanel createButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {backButton, startButton}) {
            button.setPreferredSize(new Dimension(190, 50));
            buttons.add(button);
        }
        return buttons;
    }

    private static JLabel label(String text) {
        return new ThemedLabel(text, ThemedLabel.Role.STRONG, 15, true, SwingConstants.LEFT);
    }

    /** Shows one row per selected player and hides the rest. */
    private void updateVisibleRows() {
        int count = getPlayerCount();
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setVisible(i < count);
        }
        revalidate();
        repaint();
    }

    /** @return the selected number of players (2-4) */
    public int getPlayerCount() {
        return (Integer) playerCountBox.getSelectedItem();
    }

    /** @return the selected difficulty */
    public Difficulty getDifficulty() {
        return (Difficulty) difficultyBox.getSelectedItem();
    }

    /** @return the names of the active players, in order */
    public List<String> getPlayerNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < getPlayerCount(); i++) {
            names.add(rows.get(i).getPlayerName());
        }
        return names;
    }

    /** @return the colours of the active players, in order */
    public List<PlayerColor> getPlayerColors() {
        List<PlayerColor> colors = new ArrayList<>();
        for (int i = 0; i < getPlayerCount(); i++) {
            colors.add(rows.get(i).getSelectedColor());
        }
        return colors;
    }

    /** @return who plays for each active player, in order */
    public List<PlayerType> getPlayerTypes() {
        List<PlayerType> types = new ArrayList<>();
        for (int i = 0; i < getPlayerCount(); i++) {
            types.add(rows.get(i).getPlayerType());
        }
        return types;
    }

    /** @return the row of a player (0-3), for tests */
    PlayerRow getRow(int index) {
        return rows.get(index);
    }

    /** @param count the number of players to show (2-4), for tests */
    void setPlayerCount(int count) {
        playerCountBox.setSelectedItem(count);
    }

    /** Shows an error message under the player rows. */
    public void showError(String message) {
        errorLabel.setText(message);
    }

    /** Removes the error message. */
    public void clearError() {
        errorLabel.setText(" ");
    }

    /** Restores the screen to its initial state (used each time "New Game" is pressed). */
    public void reset() {
        playerCountBox.setSelectedIndex(0);
        difficultyBox.setSelectedIndex(0);
        PlayerColor[] colors = PlayerColor.values();
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).reset(colors[i]);
        }
        clearError();
        updateVisibleRows();
    }

    /** @param listener called when "Start Game" is pressed */
    public void addStartListener(ActionListener listener) {
        startButton.addActionListener(listener);
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addBackListener(ActionListener listener) {
        backButton.addActionListener(listener);
    }
}
