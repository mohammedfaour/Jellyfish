package Controller;

import View.ThemeManager;
import View.ThemeView;

/**
 * Controls the "Choose a theme" screen, the first step of a new game (FR-UI-09).
 * The screen opens with no theme chosen; "Next" switches the whole game to the chosen
 * theme and goes on to the game setup. "Back to Menu" leaves without changing anything.
 */
public class ThemeController {

    private final ThemeView view;
    private final ThemeManager themes;
    private final Runnable onNext;

    /**
     * @param view   the screen
     * @param themes keeps and saves the theme in use
     * @param onBack called when the player presses "Back to Menu"
     * @param onNext called after the chosen theme is in use (opens the game setup)
     */
    public ThemeController(ThemeView view, ThemeManager themes, Runnable onBack, Runnable onNext) {
        this.view = view;
        this.themes = themes;
        this.onNext = onNext;
        view.addNextListener(e -> useChosenTheme());
        view.addBackListener(e -> onBack.run());
    }

    /** Fills the screen with every theme, none of them chosen yet. */
    public void open() {
        view.showThemes(themes.themes());
    }

    /**
     * Switches to the chosen theme and goes on to the setup. Without a chosen theme
     * nothing happens (the Next button is disabled then anyway).
     */
    void useChosenTheme() {
        String chosen = view.getChosenId();
        if (chosen == null) {
            return;
        }
        themes.select(chosen);
        onNext.run();
    }
}
