package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.PlayerColor;
import Model.PlayerType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The screens for computer players (bonus): the setup row and the game screen. */
class ComputerPlayerViewTest {

    @Test
    void choosingTheComputerForAPlayerWithoutANameGivesItAName() {
        PlayerRow row = new PlayerRow(3, PlayerColor.YELLOW);

        row.setPlayerType(PlayerType.COMPUTER_SMART);

        assertEquals("Computer 3", row.getPlayerName());
        assertEquals(PlayerType.COMPUTER_SMART, row.getPlayerType());
    }

    @Test
    void aNameThatWasTypedIsKeptWhenTheComputerIsChosen() {
        PlayerRow row = new PlayerRow(2, PlayerColor.GREEN);
        row.setPlayerName("Robo");

        row.setPlayerType(PlayerType.COMPUTER_EASY);

        assertEquals("Robo", row.getPlayerName());
    }

    @Test
    void theSetupScreenGivesTheTypeOfEveryActivePlayerAndResetMakesThemPeople() {
        SetupView view = new SetupView();
        view.setPlayerCount(3);
        view.getRow(1).setPlayerType(PlayerType.COMPUTER_EASY);

        assertEquals(List.of(PlayerType.HUMAN, PlayerType.COMPUTER_EASY, PlayerType.HUMAN),
                view.getPlayerTypes());

        view.reset();
        assertEquals(List.of(PlayerType.HUMAN, PlayerType.HUMAN), view.getPlayerTypes());
    }

    @Test
    void rollDiceIsOffWhileTheComputerPlaysAndOnForAPerson() {
        Game game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Robo"),
                List.of(PlayerColor.RED, PlayerColor.GREEN)));

        GameView computerFirst = new GameView();
        computerFirst.setComputerPlayers(player -> player.getColor() == PlayerColor.RED);
        computerFirst.watch(game);
        assertFalse(computerFirst.isRollEnabled(), "the computer rolls by itself");

        GameView personFirst = new GameView();
        personFirst.setComputerPlayers(player -> player.getColor() == PlayerColor.GREEN);
        personFirst.watch(game);
        assertTrue(personFirst.isRollEnabled(), "a person rolls with the button");
    }
}
