package View;

import Model.Difficulty;
import Model.Standing;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.List;

/**
 * Final-result screen (FR-UI-05): the place of every player, the chosen difficulty
 * and how long the game took, with buttons for a new game or the main menu.
 * <p>
 * The view only shows the results the controller gives it.
 */
public class ResultsView extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(245, 247, 250);

    private final JLabel winnerLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel standingsPanel = new JPanel(new GridLayout(0, 1, 0, 8));
    private final JLabel difficultyLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel durationLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton newGameButton = new JButton("New Game");
    private final JButton menuButton = new JButton("Main Menu");

    public ResultsView() {
        setLayout(new BorderLayout());
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("Game Over", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 36));
        add(title, BorderLayout.NORTH);

        // Centre the content block in the middle of the screen.
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(createContent());
        add(centre, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {menuButton, newGameButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 17));
            button.setFocusPainted(false);
            buttons.add(button);
        }
        add(buttons, BorderLayout.SOUTH);
    }

    private JPanel createContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        winnerLabel.setFont(new Font("Arial", Font.BOLD, 24));
        standingsPanel.setOpaque(false);
        standingsPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        difficultyLabel.setFont(new Font("Arial", Font.PLAIN, 17));
        durationLabel.setFont(new Font("Arial", Font.PLAIN, 17));

        for (JComponent component : new JComponent[] {winnerLabel, standingsPanel,
                difficultyLabel, durationLabel}) {
            component.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(component);
        }
        return content;
    }

    /**
     * Shows the results of a finished game.
     *
     * @param standings  one line per player, first place first
     * @param difficulty the difficulty that was played
     * @param seconds    how long the game took
     */
    public void showResults(List<Standing> standings, Difficulty difficulty, int seconds) {
        winnerLabel.setText(standings.isEmpty() ? " "
                : standings.get(0).player().getName() + " wins!");
        standingsPanel.removeAll();
        for (Standing standing : standings) {
            standingsPanel.add(createStandingRow(standing));
        }
        difficultyLabel.setText("Difficulty: " + difficulty);
        durationLabel.setText(String.format("Game time: %02d:%02d", seconds / 60, seconds % 60));
        revalidate();
        repaint();
    }

    /** One line: place, a square in the player's colour, and the name. */
    private static JPanel createStandingRow(Standing standing) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        row.setOpaque(false);

        JLabel place = new JLabel(ordinal(standing.rank()));
        place.setFont(new Font("Arial", Font.BOLD, 20));
        place.setPreferredSize(new Dimension(50, 28));

        JLabel colour = new JLabel();
        colour.setOpaque(true);
        colour.setBackground(BoardColors.strong(standing.player().getColor()));
        colour.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        colour.setPreferredSize(new Dimension(24, 24));

        JLabel name = new JLabel(standing.player().getName() + " ("
                + standing.player().getColor().getDisplayName() + ")");
        name.setFont(new Font("Arial", Font.PLAIN, 20));
        name.setPreferredSize(new Dimension(260, 28));

        row.add(place);
        row.add(colour);
        row.add(name);
        return row;
    }

    /** @return 1st, 2nd, 3rd or 4th */
    private static String ordinal(int rank) {
        switch (rank) {
            case 1:
                return "1st";
            case 2:
                return "2nd";
            case 3:
                return "3rd";
            default:
                return rank + "th";
        }
    }

    /** @param listener called when "New Game" is pressed */
    public void addNewGameListener(ActionListener listener) {
        newGameButton.addActionListener(listener);
    }

    /** @param listener called when "Main Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }
}
