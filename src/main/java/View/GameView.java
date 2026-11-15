package View;

import Model.Board;
import Model.Piece;
import Model.PlayerColor;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.function.Consumer;

/**
 * The game screen: the board in the middle and a side panel (FR-UI-03) with the
 * current player, the last dice value, a message about what to do next, the game
 * time and the legend (FR-UI-07).
 * <p>
 * The view only shows what the controller tells it to show.
 */
public class GameView extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(245, 247, 250);

    private final BoardView boardView = new BoardView();
    private final JLabel difficultyLabel = new JLabel(" ");
    private final JLabel currentPlayerLabel = new JLabel(" ");
    private final JLabel diceLabel = new JLabel("-", JLabel.CENTER);
    private final JLabel messageLabel = new JLabel(" ");
    private final JLabel timerLabel = new JLabel("00:00");
    private final JButton rollButton = new JButton("Roll Dice");
    private final JButton menuButton = new JButton("Back to Menu");

    public GameView() {
        setLayout(new BorderLayout(10, 0));
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(boardView, BorderLayout.CENTER);
        add(createSidePanel(), BorderLayout.EAST);
    }

    private JPanel createSidePanel() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(300, 0));

        difficultyLabel.setFont(new Font("Arial", Font.BOLD, 16));
        currentPlayerLabel.setFont(new Font("Arial", Font.BOLD, 20));
        currentPlayerLabel.setOpaque(true);
        currentPlayerLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        timerLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        messageLabel.setPreferredSize(new Dimension(280, 40));
        messageLabel.setMaximumSize(new Dimension(280, 40));

        diceLabel.setFont(new Font("Arial", Font.BOLD, 40));
        diceLabel.setOpaque(true);
        diceLabel.setBackground(Color.WHITE);
        diceLabel.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 2));
        diceLabel.setPreferredSize(new Dimension(70, 70));
        diceLabel.setMaximumSize(new Dimension(70, 70));

        for (JButton button : new JButton[] {rollButton, menuButton}) {
            button.setFont(new Font("Arial", Font.BOLD, 16));
            button.setFocusPainted(false);
        }

        addLeft(side, difficultyLabel);
        side.add(Box.createVerticalStrut(12));
        JLabel turnTitle = new JLabel("Current turn:");
        turnTitle.setFont(new Font("Arial", Font.PLAIN, 15));
        addLeft(side, turnTitle);
        addLeft(side, currentPlayerLabel);
        side.add(Box.createVerticalStrut(12));
        addLeft(side, diceLabel);
        side.add(Box.createVerticalStrut(8));
        addLeft(side, rollButton);
        side.add(Box.createVerticalStrut(6));
        addLeft(side, messageLabel);
        side.add(Box.createVerticalStrut(6));
        addLeft(side, timerLabel);
        side.add(Box.createVerticalStrut(12));
        addLeft(side, new LegendPanel());
        side.add(Box.createVerticalGlue());
        addLeft(side, menuButton);
        return side;
    }

    private static void addLeft(JPanel panel, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
    }

    /** Shows a new game: the board, all the pieces, and the difficulty. */
    public void showGame(Board board, List<Piece> pieces) {
        boardView.setBoard(board);
        boardView.setPieces(pieces);
        boardView.setHighlighted(List.of());
        difficultyLabel.setText("Difficulty: " + board.getDifficulty());
        diceLabel.setText("-");
        messageLabel.setText(" ");
        timerLabel.setText("Time: 00:00");
        setRollEnabled(true);
    }

    /** Redraws the pieces where they stand now. */
    public void showPieces(List<Piece> pieces) {
        boardView.setPieces(pieces);
    }

    /** Highlights the pieces the current player may move (empty list: none). */
    public void highlightPieces(List<Piece> movable) {
        boardView.setHighlighted(movable);
    }

    /** Shows a short message under the dice, e.g. what the player should do now. */
    public void showMessage(String message) {
        // HTML lets a long message wrap onto a second line; escape names like "<Bob>".
        String text = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        messageLabel.setText("<html>" + text + "</html>");
    }

    /** Turns the "Roll Dice" button on or off (off while the player must choose a piece). */
    public void setRollEnabled(boolean enabled) {
        rollButton.setEnabled(enabled);
    }

    /** Shows whose turn it is, in the player's colour. */
    public void showCurrentPlayer(String name, PlayerColor color) {
        currentPlayerLabel.setText(name + " (" + color.getDisplayName() + ")");
        currentPlayerLabel.setBackground(BoardColors.light(color));
    }

    /** Shows the value of the last dice roll. */
    public void showDiceValue(int value) {
        diceLabel.setText(String.valueOf(value));
    }

    /** Shows the game time, e.g. 75 seconds as "01:15". */
    public void showTime(int seconds) {
        timerLabel.setText(String.format("Time: %02d:%02d", seconds / 60, seconds % 60));
    }

    /** @param listener called when "Roll Dice" is pressed */
    public void addRollListener(ActionListener listener) {
        rollButton.addActionListener(listener);
    }

    /** @param listener called with the piece when a highlighted piece is clicked */
    public void setPieceClickListener(Consumer<Piece> listener) {
        boardView.setPieceClickListener(listener);
    }

    /** @param listener called when "Back to Menu" is pressed */
    public void addMenuListener(ActionListener listener) {
        menuButton.addActionListener(listener);
    }
}
