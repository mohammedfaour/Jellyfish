package View;

import Model.PlayerColor;
import Model.PlayerType;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * One row of the game setup screen: the player's number, a name field, a colour picker
 * (FR-G-03) and who plays: a person or the computer (bonus). The row only collects input;
 * checking it is the controller's job.
 */
public class PlayerRow extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField nameField = new JTextField(14);
    private final JComboBox<PlayerColor> colorBox = new JComboBox<>(PlayerColor.values());
    private final JComboBox<PlayerType> typeBox = new JComboBox<>(PlayerType.values());
    private final int number;

    /**
     * @param number       the player's number shown to the user (1-4)
     * @param defaultColor the colour selected when the screen opens
     */
    public PlayerRow(int number, PlayerColor defaultColor) {
        this.number = number;
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        setOpaque(false);

        JLabel label = new ThemedLabel("Player " + number + ":", ThemedLabel.Role.STRONG, 15, true,
                SwingConstants.LEFT);
        label.setPreferredSize(new Dimension(75, 24)); // same width on every row, so the fields line up
        ThemedInputs.style(nameField);
        ThemedInputs.style(colorBox);
        ThemedInputs.style(typeBox);

        colorBox.setSelectedItem(defaultColor);
        // Show "Red" instead of the enum constant "RED".
        colorBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PlayerColor color) {
                    setText(color.getDisplayName());
                }
                return this;
            }
        });
        // Show "Computer (smart)" instead of "COMPUTER_SMART".
        typeBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PlayerType type) {
                    setText(type.getDisplayName());
                }
                return this;
            }
        });
        typeBox.setToolTipText("Who plays for this player: a person or the computer");
        // A computer player with no name yet gets one, so the game can start at once.
        typeBox.addActionListener(e -> {
            if (getPlayerType().isComputer() && getPlayerName().isEmpty()) {
                nameField.setText("Computer " + this.number);
            }
        });

        add(label);
        add(nameField);
        add(colorBox);
        add(typeBox);
    }

    /** @return the name typed by the user, without leading or trailing spaces */
    public String getPlayerName() {
        return nameField.getText().trim();
    }

    /** @return the colour chosen for this player */
    public PlayerColor getSelectedColor() {
        return (PlayerColor) colorBox.getSelectedItem();
    }

    /** @return who plays for this player */
    public PlayerType getPlayerType() {
        return (PlayerType) typeBox.getSelectedItem();
    }

    /** @param type who plays for this player (used by tests and by reset) */
    public void setPlayerType(PlayerType type) {
        typeBox.setSelectedItem(type);
    }

    /** @param name the name to show in the name field (used by tests) */
    public void setPlayerName(String name) {
        nameField.setText(name);
    }

    /** Clears the name, restores the default colour and makes the player a person again. */
    public void reset(PlayerColor defaultColor) {
        nameField.setText("");
        colorBox.setSelectedItem(defaultColor);
        typeBox.setSelectedItem(PlayerType.HUMAN);
    }
}
