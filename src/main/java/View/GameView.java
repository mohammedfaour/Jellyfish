package View;

import Model.Game;
import Model.GameListener;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.RollResult;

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
 * <b>Observer pattern.</b> The game screen observes the {@link Game}: {@link #watch(Game)}
 * registers the side panel (this class) and the board ({@link BoardView}) as
 * {@link GameListener}s. After every roll and move the game tells them, and each one
 * updates itself from the game. The controller only passes the user's actions to the
 * game and never updates the screen itself.
 */
public class GameView extends JPanel implements GameListener {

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

    /**
     * Shows a new game and starts observing it: the side panel and the board register
     * with the game as listeners.
     */
    public void watch(Game game) {
        boardView.showGame(game);
        difficultyLabel.setText("Difficulty: " + game.getBoard().getDifficulty());
        diceLabel.setText("-");
        timerLabel.setText("Time: 00:00");
        rollButton.setEnabled(true);
        showCurrentPlayer(game.getCurrentPlayer());
        showMessage("Roll the dice. You need a 6 to bring a piece out.");
        game.addListener(this);
        game.addListener(boardView);
    }

    /** Stops observing the game, e.g. when the players leave it. */
    public void stopWatching(Game game) {
        game.removeListener(this);
        game.removeListener(boardView);
    }

    /** Observer: show the roll, whose turn it is, and what to do next. */
    @Override
    public void diceRolled(Game game, RollResult roll) {
        diceLabel.setText(String.valueOf(roll.value()));
        String name = roll.player().getName();
        switch (roll.outcome()) {
            case CHOOSE_PIECE:
                showMessage(name + " rolled " + roll.value() + ". Click a highlighted piece.");
                break;
            case ROLL_AGAIN:
                showMessage(name + " rolled a 6 but no piece can move. Roll again.");
                break;
            case TURN_FORFEITED:
                showMessage(name + " rolled three 6s in a row and loses the turn. "
                        + nextTurnText(game));
                break;
            case TURN_PASSED:
            default:
                showMessage(name + " rolled " + roll.value() + " - no piece can move. "
                        + nextTurnText(game));
                break;
        }
        // While a piece must be chosen, the only allowed action is a click on the board.
        rollButton.setEnabled(game.getPhase() == Game.Phase.WAITING_FOR_ROLL);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /** Observer: describe the move and show whose turn it is now. */
    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        StringBuilder message = new StringBuilder(mover.getName() + " moved.");
        if (result.capturedAny()) {
            message.append(" Captured ").append(result.captured().size()).append(" piece(s)!");
        }
        if (game.getRanking().isRanked(mover)) {
            message.append(" ").append(mover.getName()).append(" finished in place ")
                   .append(game.getRanking().getRank(mover)).append("!");
        } else if (result.finished()) {
            message.append(" A piece reached home!");
        }
        if (!game.isOver()) {
            if (game.getCurrentPlayer() == mover) {
                message.append(" Rolled a 6 - roll again.");
            } else {
                message.append(" ").append(nextTurnText(game));
            }
        }
        showMessage(message.toString());
        rollButton.setEnabled(game.getPhase() == Game.Phase.WAITING_FOR_ROLL);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /** Observer: no more rolls once the game is over. */
    @Override
    public void gameOver(Game game) {
        rollButton.setEnabled(false);
        showMessage(game.getWinner().getName() + " won the game!");
    }

    /** @return e.g. "Now it is Amjad's turn." */
    private static String nextTurnText(Game game) {
        return "Now it is " + game.getCurrentPlayer().getName() + "'s turn.";
    }

    /** Shows a short message under the dice, e.g. what the player should do now. */
    private void showMessage(String message) {
        // HTML lets a long message wrap onto a second line; escape names like "<Bob>".
        String text = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        messageLabel.setText("<html>" + text + "</html>");
    }

    /** Shows whose turn it is, in the player's colour. */
    private void showCurrentPlayer(Player player) {
        currentPlayerLabel.setText(player.getName() + " (" + player.getColor().getDisplayName() + ")");
        currentPlayerLabel.setBackground(BoardColors.light(player.getColor()));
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
