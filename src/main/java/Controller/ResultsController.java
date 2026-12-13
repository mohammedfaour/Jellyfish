package Controller;

import Model.Game;
import Model.WinnerSummary;
import View.ResultsView;

import java.util.OptionalInt;

/**
 * Controller of the winner screen, the final-result screen (FR-UI-05). It asks the Model
 * for the {@link WinnerSummary} of a finished game and gives it to {@link ResultsView}.
 */
public class ResultsController {

    private final ResultsView view;

    /**
     * @param view    the results screen
     * @param newGame what to do when "New Game" is pressed
     * @param menu    what to do when "Main Menu" is pressed
     */
    public ResultsController(ResultsView view, Runnable newGame, Runnable menu) {
        this.view = view;
        view.addNewGameListener(e -> newGame.run());
        view.addMenuListener(e -> menu.run());
    }

    /**
     * Shows the results of a finished game.
     *
     * @param game        a game that is over
     * @param seconds     how long the game took
     * @param savedGameId the Game History number of the game, or empty if it was not saved
     */
    public void showResults(Game game, int seconds, OptionalInt savedGameId) {
        view.showResults(WinnerSummary.of(game, seconds, savedGameId));
    }
}
