package Controller;

import Model.Difficulty;
import Model.GameConfig;
import Model.PlayerColor;
import Model.PlayerType;
import View.SetupView;

import java.util.List;

/**
 * Controller of the game setup screen. Reads the values from {@link SetupView},
 * asks the Model ({@link GameConfig#validate}) whether they are valid (FR-G-01..03),
 * and either shows the error or starts the game.
 */
public class SetupController {

    /** What happens when the input is valid: the game screen is opened. */
    @FunctionalInterface
    public interface GameStarter {
        void start(GameConfig config);
    }

    private final SetupView view;
    private final GameStarter gameStarter;

    /**
     * @param view        the setup screen
     * @param backToMenu  what to do when "Back to Menu" is pressed
     * @param gameStarter what to do when "Start Game" is pressed and the input is valid
     */
    public SetupController(SetupView view, Runnable backToMenu, GameStarter gameStarter) {
        this.view = view;
        this.gameStarter = gameStarter;
        view.addBackListener(e -> backToMenu.run());
        view.addStartListener(e -> startGame());
    }

    private void startGame() {
        Difficulty difficulty = view.getDifficulty();
        List<String> names = view.getPlayerNames();
        List<PlayerColor> colors = view.getPlayerColors();

        // The setup rules live in the Model; the controller only shows the result.
        String error = GameConfig.validate(difficulty, names, colors);
        if (error != null) {
            view.showError(error);
            return;
        }
        view.clearError();
        List<PlayerType> types = view.getPlayerTypes();
        gameStarter.start(new GameConfig(difficulty, names, colors, types));
    }
}
