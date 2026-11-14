package Controller;

import Model.Difficulty;
import Model.PlayerColor;
import View.SetupView;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Controller of the game setup screen. Reads the values from {@link SetupView},
 * checks them (FR-G-01..03) and either shows an error or starts the game.
 * <p>
 * Note: these input checks will move to the Model class GameConfig once it is
 * added (Model task of Iteration 1); this controller will then only call it.
 */
public class SetupController {

    /** Maximum length of a player name. */
    public static final int MAX_NAME_LENGTH = 15;

    /** What happens when the input is valid: the game screen is opened. */
    @FunctionalInterface
    public interface GameStarter {
        void start(Difficulty difficulty, List<String> names, List<PlayerColor> colors);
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
        List<String> names = view.getPlayerNames();
        List<PlayerColor> colors = view.getPlayerColors();

        String error = validate(names, colors);
        if (error != null) {
            view.showError(error);
            return;
        }
        view.clearError();

        gameStarter.start(view.getDifficulty(), names, colors);
    }

    /**
     * Checks the setup input.
     *
     * @return an error message, or {@code null} when the input is valid
     */
    static String validate(List<String> names, List<PlayerColor> colors) {
        Set<String> usedNames = new HashSet<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (name.isEmpty()) {
                return "Player " + (i + 1) + ": please enter a name.";
            }
            if (name.length() > MAX_NAME_LENGTH) {
                return "Player " + (i + 1) + ": the name can have at most "
                        + MAX_NAME_LENGTH + " characters.";
            }
            if (!usedNames.add(name.toLowerCase(Locale.ROOT))) {
                return "Each player needs a different name (\"" + name + "\" is used twice).";
            }
        }
        if (new HashSet<>(colors).size() < colors.size()) {
            return "Each player needs a different colour.";
        }
        return null;
    }
}
