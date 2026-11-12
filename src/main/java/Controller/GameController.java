package Controller;

import Model.Board;
import Model.BoardFactory;
import Model.Dice;
import Model.Difficulty;
import Model.PlayerColor;
import Model.RegularDie;
import View.GameView;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Controller of the game screen. Creates the board for the chosen difficulty,
 * keeps whose turn it is, rolls the die and runs the game timer.
 * <p>
 * Moving pieces is the next Iteration 1 task; it needs the Model classes for
 * pieces and turns (Game, Player, Piece). Until then a roll only passes the turn.
 */
public class GameController {

    private final GameView view;
    private final Dice die = new RegularDie();
    private final Timer timer = new Timer(1000, e -> tick());

    private final List<String> names = new ArrayList<>();
    private final List<PlayerColor> colors = new ArrayList<>();
    private int currentPlayer;
    private int seconds;

    /**
     * @param view       the game screen
     * @param backToMenu what to do when the player leaves the game
     */
    public GameController(GameView view, Runnable backToMenu) {
        this.view = view;
        view.addRollListener(e -> rollDice());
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
    public boolean startGame(Difficulty difficulty, List<String> playerNames,
                             List<PlayerColor> playerColors) {
        Board board;
        try {
            board = BoardFactory.createBoard(difficulty, new Random());
        } catch (UnsupportedOperationException e) {
            JOptionPane.showMessageDialog(view, difficulty + " board will be added in Iteration 2.\n"
                    + "Please choose EASY.", "Not available yet", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        names.clear();
        names.addAll(playerNames);
        colors.clear();
        colors.addAll(playerColors);
        currentPlayer = 0;
        seconds = 0;

        view.showGame(board, colors);
        showCurrentPlayer();
        timer.restart();
        return true;
    }

    private void rollDice() {
        view.showDiceValue(die.roll());
        currentPlayer = (currentPlayer + 1) % names.size();
        showCurrentPlayer();
    }

    private void showCurrentPlayer() {
        view.showCurrentPlayer(names.get(currentPlayer), colors.get(currentPlayer));
    }

    private void tick() {
        seconds++;
        view.showTime(seconds);
    }
}
