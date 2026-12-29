package View;

import java.util.List;

/**
 * The short sounds of the game (FR-UI-11, proposed). The files are inside the JAR
 * ({@code /sounds/...}). Most are recordings and jingles from Kenney's free sound packs
 * (CC0, see CREDITS.txt), so there is no copyright problem.
 */
public enum Sound {
    /** A new game begins: a short rising steel-drum tune. */
    GAME_START("game-start.wav"),
    /** The die is thrown on the table: one of four real recordings, so it never sounds the same twice. */
    DICE("dice-1.wav", "dice-2.wav", "dice-3.wav", "dice-4.wav"),
    /** The die shows 6: a short happy pizzicato. */
    SIX("six.wav"),
    /** A piece moves. */
    MOVE("move.wav"),
    /** A piece captures an opponent's piece: a hard wooden knock and a falling "oh no" tune. */
    CAPTURE("capture.wav"),
    /** A piece reaches home: a rising tune with a little chime. */
    PIECE_HOME("piece-home.wav"),
    /** The turn passes to the next player: a soft bell. */
    TURN("turn.wav"),
    /** A question was answered correctly. */
    CORRECT("correct.wav"),
    /** A question was answered wrongly: an "oops" sound. */
    WRONG("wrong.wav"),
    /** A Surprise square was reached. */
    SURPRISE("surprise.wav"),
    /** The game is over. */
    WIN("win.wav");

    private final List<String> files;

    Sound(String... files) {
        this.files = List.of(files);
    }

    /** @return the (first) file name inside {@code /sounds/} */
    public String getFile() {
        return files.get(0);
    }

    /** @return every file of this sound; one of them is played each time */
    public List<String> getFiles() {
        return files;
    }
}
