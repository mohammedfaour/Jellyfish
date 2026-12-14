package Controller;

import View.ThemeManager;
import View.ThemeView;

/**
 * Controls the "Choose a theme" screen (FR-UI-09): fills it with the themes, and on
 * "Use this theme" switches the whole game to the chosen theme and returns to the menu.
 * "Back to Menu" leaves without changing anything.
 */
public class ThemeController {

    private final ThemeView view;
    private final ThemeManager themes;
    private final Runnable onDone;

    /**
     * @param view   the screen
     * @param themes keeps and saves the theme in use
     * @param onDone called when the player leaves the screen (both buttons)
     */
    public ThemeController(ThemeView view, ThemeManager themes, Runnable onDone) {
        this.view = view;
        this.themes = themes;
        this.onDone = onDone;
        view.addUseListener(e -> useChosenTheme());
        view.addBackListener(e -> onDone.run());
    }

    /** Fills the screen: every theme, with the one in use already chosen. */
    public void open() {
        view.showThemes(themes.themes(), themes.current().id());
    }

    /** Switches to the chosen theme (nothing changes if no card is chosen) and leaves. */
    void useChosenTheme() {
        String chosen = view.getChosenId();
        if (chosen != null) {
            themes.select(chosen);
        }
        onDone.run();
    }
}
