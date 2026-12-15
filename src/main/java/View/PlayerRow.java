package View;

import Model.PlayerColor;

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
import java.awt.Font;

/**
 * One row of the game setup screen: the player's number, a name field and a
 * colour picker (FR-G-03). The row only collects input; checking it is the
 * controller's job.
 */
public class PlayerRow extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField nameField = new JTextField(14);
    private final JComboBox<PlayerColor> colorBox = new JComboBox<>(PlayerColor.values());

    /**
     * @param number       the player's number shown to the user (1-4)
     * @param defaultColor the colour selected when the screen opens
     */
    public PlayerRow(int number, PlayerColor defaultColor) {
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        setOpaque(false);

        JLabel label = new ThemedLabel("Player " + number + ":", ThemedLabel.Role.STRONG, 15, true,
                SwingConstants.LEFT);
        label.setPreferredSize(new Dimension(75, 24)); // same width on every row, so the fields line up
        nameField.setFont(new Font("Arial", Font.PLAIN, 15));
        colorBox.setFont(new Font("Arial", Font.PLAIN, 15));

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

        add(label);
        add(nameField);
        add(colorBox);
    }

    /** @return the name typed by the user, without leading or trailing spaces */
    public String getPlayerName() {
        return nameField.getText().trim();
    }

    /** @return the colour chosen for this player */
    public PlayerColor getSelectedColor() {
        return (PlayerColor) colorBox.getSelectedItem();
    }

    /** Clears the name and restores the default colour. */
    public void reset(PlayerColor defaultColor) {
        nameField.setText("");
        colorBox.setSelectedItem(defaultColor);
    }
}
