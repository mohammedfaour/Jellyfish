package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Each moment of the game has its own sound, heard when it is seen on the board (FR-UI-11). */
class SoundEffectsTest {

    /** What was played, and how many milliseconds after the event. */
    private final List<String> heard = new ArrayList<>();
    private int delay;

    private SoundEffects effects(int landingMs) {
        return new SoundEffects(sound -> heard.add(sound + "@" + delay), result -> landingMs,
                (millis, action) -> {
                    delay = millis;
                    action.run();
                    delay = 0;
                });
    }

    private static Game game(Integer... rolls) {
        GameConfig cfg = new GameConfig(Difficulty.EASY, List.of("A", "B"), List.of(PlayerColor.RED, PlayerColor.YELLOW));
        return new Game(cfg, new Board3DViewTest.FixedDie(rolls), new java.util.Random(1));
    }

    @Test
    void aSixIsHeardWhenTheDieStops() {
        Game game = game(6);
        game.addListener(effects(0));
        game.roll();
        assertEquals(List.of("DICE@0", "SIX@" + SoundEffects.SIX_DELAY_MS), heard);
    }

    @Test
    void whenNoPieceCanMoveTheTurnBellRings() {
        Game game = game(3);
        game.addListener(effects(0));
        game.roll();     // all pieces are in the castle: the turn passes
        assertEquals(List.of("DICE@0", "TURN@" + SoundEffects.NO_MOVE_TURN_MS), heard);
    }

    @Test
    void afterASixTheSamePlayerGoesOnWithNoBell() {
        Game game = game(6, 2);
        game.addListener(effects(300));
        game.roll();
        game.move(game.getLegalMoves().get(0));
        assertTrue(heard.contains("MOVE@0"));
        assertFalse(heard.stream().anyMatch(s -> s.startsWith("TURN")), heard.toString());
    }

    @Test
    void aCaptureAndAPieceHomeAreHeardWhenThePieceLands() {
        Game game = game();
        SoundEffects sounds = effects(500);
        Player red = game.getPlayers().get(0);
        Piece mine = red.getPieces().get(0);
        Piece theirs = game.getPlayers().get(1).getPieces().get(0);
        sounds.pieceMoved(game, red, new MoveResult(mine, 10, 14, List.of(theirs), true, false));
        assertEquals(List.of("MOVE@0", "CAPTURE@500", "PIECE_HOME@850"), heard);
    }

    @Test
    void theDieHasSeveralRecordings() {
        assertEquals(4, Sound.DICE.getFiles().size());
        for (Sound sound : List.of(Sound.GAME_START, Sound.SIX, Sound.CAPTURE, Sound.PIECE_HOME, Sound.TURN)) {
            assertEquals(1, sound.getFiles().size(), sound.name());
        }
    }
}
