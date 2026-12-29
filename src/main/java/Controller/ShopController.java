package Controller;

import Model.Game;
import Model.GameConfig;
import Model.PieceCharacter;
import Model.PlayerColor;
import Model.TokenRules;
import Model.TokenShop;
import View.ResultsView;
import View.ShopView;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Controller of the token shop (bonus, FR-T-01 to FR-T-03 proposed). It also tells the
 * results screen how many tokens every player got, and the game which characters the
 * players use.
 */
public class ShopController {

    static final String NOBODY = "Nobody has tokens yet.<br><br>Finish a game to get 10 tokens, and 20 more for every "
            + "player behind you.<br>The Medium board counts double and the Hard board three times.";
    static final String UNREADABLE = "The saved games or the bought characters could not be read, "
            + "so the shop is closed.<br>The files were not changed.";

    private final ShopView view;
    private final TokenShop shop;
    private final Predicate<String> confirm;
    private final Runnable boughtSound;

    private String player;
    private Runnable goBack = () -> { };

    /**
     * @param view        the shop screen
     * @param shop        the tokens and the characters of the players
     * @param confirm     asks the player a yes-or-no question before tokens are spent
     * @param boughtSound called after a character was bought
     */
    public ShopController(ShopView view, TokenShop shop, Predicate<String> confirm, Runnable boughtSound) {
        this.view = view;
        this.shop = shop;
        this.confirm = confirm;
        this.boughtSound = boughtSound;
        view.addPlayerListener(this::showPlayer);
        view.setCharacterListener(this::choose);
        view.addBackListener(e -> goBack.run());
    }

    /**
     * Counts the tokens again and shows the shop, first for the best player of the last game.
     *
     * @param back what to do when "Back" is pressed: the shop is opened from two places
     */
    public void open(Runnable back) {
        goBack = back;
        List<String> players;
        try {
            shop.open();
            players = shop.getPlayers();
        } catch (IOException e) {
            view.setPlayers(List.of(), null);
            view.showMessage(UNREADABLE);
            return;
        }
        if (players.isEmpty()) {
            view.setPlayers(players, null);
            view.showMessage(NOBODY);
            return;
        }
        view.setPlayers(players, players.get(0));
        showPlayer(players.get(0));
    }

    private void showPlayer(String name) {
        player = name;
        view.showShop(shop, name);
        view.showHint();
    }

    /** The button of a character was pressed: buy it, or use it if the player has it. */
    private void choose(PieceCharacter character) {
        String name = character.getDisplayName();
        try {
            switch (shop.offer(player, character)) {
                case CAN_BUY -> {
                    if (!confirm.test("Buy the " + name + " for " + character.getPrice() + " tokens?\n"
                            + player + " has " + shop.balance(player) + " tokens.")) {
                        return;
                    }
                    shop.buy(player, character);
                    view.showNote(player + " bought the " + name + ". It is on the board in " + player
                            + "'s next game.");
                    boughtSound.run();
                }
                case OWNED -> {
                    shop.use(player, character);
                    view.showNote(player + " plays the next game with the " + name + ".");
                }
                default -> {
                    return;
                }
            }
        } catch (IOException e) {
            view.showNote("This could not be saved, so nothing was changed.");
        }
        view.showShop(shop, player);
    }

    /**
     * @param config a game that is about to start
     * @return the character of each colour; empty (plain pawns) if the files cannot be read
     */
    public Map<PlayerColor, PieceCharacter> charactersFor(GameConfig config) {
        try {
            shop.open();
            return shop.charactersFor(config);
        } catch (IOException e) {
            return Map.of(); // the game is still played; the shop screen says what is wrong
        }
    }

    /**
     * Shows on the results screen how many tokens every player got and has now.
     *
     * @param results the results screen, which shows this game already
     * @param game    a game that is over
     * @param saved   false if the game could not be saved: then it gives no tokens
     */
    public void showEarned(ResultsView results, Game game, boolean saved) {
        if (!saved) {
            return;
        }
        List<String> names = game.getRanking().getStandings().stream()
                .map(standing -> standing.player().getName()).toList();
        try {
            shop.open();
        } catch (IOException e) {
            return;
        }
        List<Integer> earned = TokenRules.forGame(game.getConfig().getDifficulty(), names);
        results.showTokens(earned, names.stream().map(shop::balance).toList());
    }
}
