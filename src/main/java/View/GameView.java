package View;

import Model.Game;
import Model.GameListener;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.QuestionEffectResult;
import Model.RollResult;
import Model.SurpriseEvent;
import Model.SurpriseResult;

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
    /** The Boost or UltraBoost die on Medium and Hard (FR-G-06); hidden on Easy. */
    private final JLabel multiplierLabel = new JLabel("-", JLabel.CENTER);
    private final JLabel diceCaption = new JLabel(" ");
    /** Surprise event 6 was drawn: the next roll shows the UltraBoost die (FR-S-08). */
    private boolean specialRollNext;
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
        multiplierLabel.setFont(new Font("Arial", Font.BOLD, 40));
        multiplierLabel.setOpaque(true);
        multiplierLabel.setBackground(new Color(255, 236, 179));
        multiplierLabel.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 2));
        multiplierLabel.setPreferredSize(new Dimension(70, 70));
        diceCaption.setFont(new Font("Arial", Font.PLAIN, 13));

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
        JPanel diceRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        diceRow.setOpaque(false);
        diceRow.add(diceLabel);
        diceRow.add(Box.createHorizontalStrut(10));
        diceRow.add(multiplierLabel);
        diceRow.setMaximumSize(new Dimension(300, 70));
        addLeft(side, diceRow);
        addLeft(side, diceCaption);
        side.add(Box.createVerticalStrut(6));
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
        multiplierLabel.setText("-");
        specialRollNext = false;
        showDiceCaption(game, false);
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
        showDiceCaption(game, specialRollNext);
        specialRollNext = false;
        diceLabel.setText(String.valueOf(roll.value()));
        String name = roll.player().getName();
        String rolled = String.valueOf(roll.value());
        if (roll.hasMultiplier()) {
            multiplierLabel.setText(String.valueOf(roll.multiplierValue()));
            rolled += " and " + roll.multiplierValue();
        }
        switch (roll.outcome()) {
            case CHOOSE_PIECE:
                showMessage(name + " rolled " + rolled + stepsText(game, roll)
                        + ". Click a highlighted piece.");
                break;
            case ROLL_AGAIN:
                // After a special roll (FR-S-08) the extra roll comes from the earlier 6.
                showMessage(roll.value() == 6
                        ? name + " rolled a 6 but no piece can move. Roll again."
                        : name + " rolled " + rolled + " - no piece can move. Roll again.");
                break;
            case TURN_FORFEITED:
                showMessage(name + " rolled three 6s in a row and loses the turn. "
                        + nextTurnText(game));
                break;
            case TURN_PASSED:
            default:
                showMessage(name + " rolled " + rolled + " - no piece can move. "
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
        if (game.getPhase() == Game.Phase.WAITING_FOR_ANSWER) {
            // FR-Q-03: the question window opens now; the turn text follows the answer.
            message.append(" Question square - ").append(mover.getName())
                   .append(" must answer a question.");
        } else if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
            // FR-S-04: the choice window opens now; the outcome follows the choice.
            message.append(" Surprise square - ").append(mover.getName())
                   .append(" must choose an opponent's piece to push back.");
        } else if (!game.isOver()) {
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

    /**
     * Observer: say which Surprise event happened and what it did, and whose turn it is now
     * (FR-S-09, QUAL-07). The board view draws the moved pieces.
     */
    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        StringBuilder message = new StringBuilder(SurpriseDialog.describe(game, result));
        if (result.event() == SurpriseEvent.SPECIAL_ROLL) {
            specialRollNext = true;
        } else if (!game.isOver()) {
            message.append(" ").append(game.getCurrentPlayer() == result.player()
                    ? result.player().getName() + " rolls again."
                    : nextTurnText(game));
        }
        showMessage(message.toString());
        rollButton.setEnabled(game.getPhase() == Game.Phase.WAITING_FOR_ROLL);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /**
     * Shows which dice are rolled: the regular die and, on Medium and Hard, the Boost or
     * UltraBoost die (FR-G-06); for the special roll of Surprise event 6, the UltraBoost die
     * on every level (FR-S-08).
     */
    private void showDiceCaption(Game game, boolean specialRoll) {
        boolean multiplier = specialRoll || game.getDice().hasMultiplierDie();
        multiplierLabel.setVisible(multiplier);
        if (specialRoll) {
            diceCaption.setText("Special roll: regular die  and  UltraBoost");
        } else {
            diceCaption.setText(multiplier
                    ? "Regular die  and  " + game.getDice().getMultiplierDie().get().getName()
                    : "Regular die");
        }
    }

    /** Observer: say what the answered question did to the piece (FR-Q-06..09, QUAL-07). */
    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        String answer = result.correct() ? "Correct answer" : "Wrong answer";
        String move;
        switch (result.limit()) {
            case STOPPED_AT_START:
                move = "the piece went back to its Start square";
                break;
            case STOPPED_BEFORE_BLOCK:
                move = "the piece stopped before a Double Block";
                break;
            case OVERSHOOT_NO_MOVE:
                move = "the piece cannot pass the finish, so it stays";
                break;
            case NONE:
            default:
                int steps = result.stepsMoved();
                move = steps == 0 ? "the piece stays"
                        : "the piece moves " + (steps > 0 ? "forward " : "back ")
                          + Math.abs(steps) + (Math.abs(steps) == 1 ? " step" : " steps");
                break;
        }
        StringBuilder message = new StringBuilder(answer + ": " + move + ".");
        if (result.capturedAny()) {
            message.append(" Captured ").append(result.captured().size()).append(" piece(s)!");
        }
        if (result.finished()) {
            message.append(" A piece reached home!");
        }
        if (!game.isOver()) {
            message.append(" ").append(nextTurnText(game));
        }
        showMessage(message.toString());
        rollButton.setEnabled(game.getPhase() == Game.Phase.WAITING_FOR_ROLL);
        showCurrentPlayer(game.getCurrentPlayer());
    }

    /**
     * On Medium and Hard: the number of steps the Model gives for this roll (FR-G-11), e.g.
     * " (8 steps)". Empty on Easy, where the die value is the number of steps.
     * <p>
     * The steps are counted for a legal piece that is already on the board. A piece in its
     * castle has no step count: it enters with the regular 6 (FR-G-12), and asking the Model
     * for its steps throws. When only castle pieces can move, the text is empty.
     */
    static String stepsText(Game game, RollResult roll) {
        if (!roll.hasMultiplier()) {
            return "";
        }
        for (Piece piece : roll.legalMoves()) {
            if (!piece.isInCastle()) {
                int steps = game.stepsFor(piece);
                return " (" + steps + (steps == 1 ? " step" : " steps") + ")";
            }
        }
        return "";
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
