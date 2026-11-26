package Controller;

import Model.Game;
import Model.GameConfig;
import Model.GameListener;
import Model.Piece;
import View.GameView;

import javax.swing.JOptionPane;
import javax.swing.Timer;

/**
 * Controller of the game screen. It passes the user's actions to the game rules in the
 * Model ({@link Game}):
 * <ul>
 *   <li>"Roll Dice" calls {@link Game#roll()};</li>
 *   <li>clicking a highlighted piece calls {@link Game#move(Piece)};</li>
 *   <li>a timer shows how long the game has been running.</li>
 * </ul>
 * <b>Observer pattern.</b> The controller does not update the screen after a roll or a
 * move: the views are observers of the game and update themselves
 * ({@link GameView#watch(Game)}). The controller is an observer too, but only of the end
 * of the game, when it stops the timer and opens the results screen.
 */
public class GameController implements GameListener {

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
     * @param view            the game screen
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
                leaveGame();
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
        Game newGame;
        try {
            newGame = new Game(config);
        } catch (UnsupportedOperationException e) {
            JOptionPane.showMessageDialog(view, config.getDifficulty()
                    + " board is not available yet.\nPlease choose EASY.",
                    "Not available yet", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        leaveGame();
        game = newGame;
        seconds = 0;
        view.watch(game);          // the views observe the game
        game.addListener(this);    // the controller observes the end of the game
        timer.restart();
        return true;
    }

    private void rollDice() {
        if (game != null && game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.roll();
        }
    }

    private void movePiece(Piece piece) {
        if (game != null && game.getPhase() == Game.Phase.WAITING_FOR_MOVE) {
            game.move(piece);
        }
    }

    /** Observer: the game is over - stop the clock and show the results. */
    @Override
    public void gameOver(Game finished) {
        timer.stop();
        gameOverHandler.gameOver(finished, seconds);
    }

    /** Stops the clock and stops observing the current game, if there is one. */
    private void leaveGame() {
        timer.stop();
        if (game != null) {
            view.stopWatching(game);
            game.removeListener(this);
            game = null;
        }
    }

    private void tick() {
        seconds++;
        view.showTime(seconds);
    }
}
