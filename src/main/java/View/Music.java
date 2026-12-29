package View;

/**
 * The background music of the game (FR-UI-11, proposed). Both pieces are free to use;
 * see {@code /sounds/CREDITS.txt}.
 */
public enum Music {
    /**
     * Menus and the game: "Pleasant Creek" by Matthew Pablo (www.matthewpablo.com),
     * licensed under CC-BY 3.0. The looped version, so it repeats without a jump.
     */
    GAME("music-game.wav"),
    /** In a game in the wooden house: lively and warm. Made for this game by group Jellyfish. */
    GAME_WOOD("music-wood.wav"),
    /** In a game in the forest: calm and soothing. Made for this game by group Jellyfish. */
    GAME_FOREST("music-forest.wav"),
    /** In a game on the beach: tropical summer. Made for this game by group Jellyfish. */
    GAME_BEACH("music-beach.wav"),
    /** The winner screen: "sad_theme" from "Party and Gameover loop" by gilzoide, CC0. */
    RESULTS("music-results.wav");

    private final String file;

    Music(String file) {
        this.file = file;
    }

    /**
     * @param themeId the theme of the game ("wood", "forest", "beach")
     * @return the music played during a game in that theme
     */
    public static Music forTheme(String themeId) {
        if ("forest".equals(themeId)) {
            return GAME_FOREST;
        }
        if ("beach".equals(themeId)) {
            return GAME_BEACH;
        }
        return GAME_WOOD;
    }

    /** @return the file name inside {@code /sounds/} */
    public String getFile() {
        return file;
    }
}
