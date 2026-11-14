package Controller;

import Model.Game;
import Model.GameConfig;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.RollResult;
import View.GameView;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller of the game screen. It connects the game screen ({@link GameView}) to the
 * game rules in the Model ({@link Game}):
 * <ul>
 *   <li>"Roll Dice" calls {@link Game#roll()} and highlights the pieces that may move;</li>
 *   <li>clicking a highlighted piece calls {@link Game#move(Piece)} and redraws the board;</li>
 *   <li>a timer shows how long the game has been running.</li>
 * </ul>
 * The controller makes no rule decisions itself; it only shows what the Model returns.
 * When the game is over it hands the finished game to the results screen.
 */
public class GameController {

    /** What happens when the game is over: the results screen is opened. */
    @FunctionalInterface
    public interface GameOverHandler {
        void gameOver(Game game, int seconds);
    }

    private final GameView view;
    private final GameOverHandler gameOverHandler;
    private final Timer timer = new Timer(1000, e -> tick());

    private Game game;
    private int seconds;

    /**
     * @param view       the game screen
     * @param backToMenu      what to do when the player leaves the game
     * @param gameOverHandler what to do when the game is over
     */
    public GameController(GameView view, Runnable backToMenu, GameOverHandler gameOverHandler) {
        this.view = view;
        this.gameOverHandler = gameOverHandler;
        view.addRollListener(e -> rollDice());
        view.setPieceClickListener(this::movePiece);
        view.addMenuListener(e -> {
            int answer = JOptionPane.showConfirmDialog(view, "Leave this game?", "Back to Menu",
                    JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                timer.stop();
                backToMenu.run();
            }
        });
    }

    /**
     * Starts a new game.
     *
     * @return false if the board for this difficulty is not ready yet (Medium, Hard)
     */
    public boolean startGame(GameConfig config) {
        try {
            game = new Game(config);
        } catch (UnsupportedOperationException e) {
            JOptionPane.showMessageDialog(view, config.getDifficulty()
                    + " board will be added in Iteration 2.\nPlease choose EASY.",
                    "Not available yet", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        seconds = 0;
        view.showGame(game.getBoard(), allPieces());
        showTurn();
        view.showMessage("Roll the dice. You need a 6 to bring a piece out.");
        timer.restart();
        return true;
    }

    private void rollDice() {
        if (game == null || game.getPhase() != Game.Phase.WAITING_FOR_ROLL) {
            return;
        }
        RollResult roll = game.roll();
        view.showDiceValue(roll.value());
        String name = roll.player().getName();
        switch (roll.outcome()) {
            case CHOOSE_PIECE:
                view.setRollEnabled(false);
                view.highlightPieces(roll.legalMoves());
                view.showMessage(name + " rolled " + roll.value() + ". Click a highlighted piece.");
                break;
            case ROLL_AGAIN:
                view.showMessage(name + " rolled a 6 but no piece can move. Roll again.");
                break;
            case TURN_FORFEITED:
                view.showMessage(name + " rolled three 6s in a row and loses the turn. "
                        + nextTurnText());
                break;
            case TURN_PASSED:
            default:
                view.showMessage(name + " rolled " + roll.value() + " - no piece can move. "
                        + nextTurnText());
                break;
        }
        showTurn();
    }

    private void movePiece(Piece piece) {
        if (game == null || game.getPhase() != Game.Phase.WAITING_FOR_MOVE) {
            return;
        }
        Player mover = game.getCurrentPlayer();
        MoveResult result = game.move(piece);
        view.highlightPieces(List.of());
        view.showPieces(allPieces());

        if (game.isOver()) {
            timer.stop();
            view.setRollEnabled(false);
            gameOverHandler.gameOver(game, seconds);
            return;
        }

        view.setRollEnabled(true);
        showTurn();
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
        if (game.getCurrentPlayer() == mover) {
            message.append(" Rolled a 6 - roll again.");
        } else {
            message.append(" ").append(nextTurnText());
        }
        view.showMessage(message.toString());
    }

    /** @return e.g. "Now it is Amjad's turn." */
    private String nextTurnText() {
        return "Now it is " + game.getCurrentPlayer().getName() + "'s turn.";
    }

    private void showTurn() {
        Player player = game.getCurrentPlayer();
        view.showCurrentPlayer(player.getName(), player.getColor());
    }

    private List<Piece> allPieces() {
        List<Piece> pieces = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            pieces.addAll(player.getPieces());
        }
        return pieces;
    }

    private void tick() {
        seconds++;
        view.showTime(seconds);
    }
}
