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
    /** The winner screen: "sad_theme" from "Party and Gameover loop" by gilzoide, CC0. */
    RESULTS("music-results.wav");

    private final String file;

    Music(String file) {
        this.file = file;
    }

    /** @return the file name inside {@code /sounds/} */
    public String getFile() {
        return file;
    }
}
