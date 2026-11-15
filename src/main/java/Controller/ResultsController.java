package Controller;

import Model.Game;
import View.ResultsView;

/**
 * Controller of the final-result screen (FR-UI-05). It reads the ranking of a finished
 * game from the Model ({@link Game#getRanking()}) and gives it to {@link ResultsView}.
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
     * @param game    a game that is over
     * @param seconds how long the game took
     */
    public void showResults(Game game, int seconds) {
        view.showResults(game.getRanking().getStandings(), game.getConfig().getDifficulty(),
                seconds);
    }
}
