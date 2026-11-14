package View;

import Model.Difficulty;
import Model.PlayerColor;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Game setup screen (FR-UI-02, FR-G-01..03): number of players (2-4), difficulty,
 * and a name and colour for every player.
 * <p>
 * The view only collects and shows data. The controller reads the values through
 * the getters, checks them, and calls {@link #showError(String)} when needed.
 */
public class SetupView extends JPanel {

    private static final long serialVersionUID = 1L;

    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 15);

    private final JComboBox<Integer> playerCountBox = new JComboBox<>(new Integer[] {2, 3, 4});
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());
    private final ArrayList<PlayerRow> rows = new ArrayList<>();
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton startButton = new JButton("Start Game");
    private final JButton backButton = new JButton("Back to Menu");

    public SetupView() {
        setLayout(new BorderLayout());
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("New Game", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 32));
        add(title, BorderLayout.NORTH);

        add(createForm(), BorderLayout.CENTER);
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
        playerCountBox.setFont(LABEL_FONT);
        form.add(playerCountBox, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(label("Difficulty:"), c);
        c.gridx = 1;
        difficultyBox.setFont(LABEL_FONT);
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
        errorLabel.setForeground(new Color(190, 30, 30));
        errorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        form.add(errorLabel, c);
        return form;
    }

    private JPanel createButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {backButton, startButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 17));
            button.setFocusPainted(false);
            buttons.add(button);
        }
        return buttons;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        return label;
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
