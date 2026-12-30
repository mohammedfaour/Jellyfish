package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The words of the Time Travel screen for each step (bonus, FR-TT-02 proposed). */
class StepNarratorTest {

    private final StepNarrator narrator = new StepNarrator();

    private Game game(int... rolls) {
        GameConfig config = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE));
        Game game = new Game(config, new ScriptedDie(rolls), new Random(1));
        game.addListener(narrator);
        return game;
    }

    @Test
    void aRollThatLetsPiecesMoveSaysHowMany() {
        Game game = game(6);
        narrator.begin(game);
        game.roll();
        assertEquals("Dana rolled 6: 4 pieces can move", narrator.text(game.getCurrentPlayer()));
        assertEquals(Timeline.Moment.NONE, narrator.moment());
    }

    @Test
    void aRollWithoutAMoveSaysSo() {
        Game game = game(3);
        narrator.begin(game);
        game.roll();
        assertEquals("Dana rolled 3: no piece can move", narrator.text(game.getPlayers().get(0)));
    }

    @Test
    void aPieceLeavingTheCastleAndMovingAreTold() {
        Game game = game(6, 4);
        game.roll();
        narrator.begin(game);
        game.move(game.getLegalMoves().get(0));
        assertEquals("Dana brought piece 1 out of the castle", narrator.text(game.getPlayers().get(0)));
        game.roll();
        narrator.begin(game);
        game.move(game.getLegalMoves().get(0));
        assertEquals("Dana moved piece 1 forward 4 squares", narrator.text(game.getPlayers().get(0)));
    }

    @Test
    void aStepWithNothingHeardStillSaysWhoPlayed() {
        Game game = game(6);
        narrator.begin(game);
        assertEquals("Dana played.", narrator.text(game.getPlayers().get(0)));
    }
}
