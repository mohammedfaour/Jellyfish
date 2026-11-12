package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The order in which players finish a game (SRS FR-M-11..13, user story US-5).
 * <ul>
 *   <li>A player finishes when all four pieces are on the finish square (FR-M-11) and
 *       takes the next free place: the first to finish is 1st, the next 2nd, and so on
 *       (FR-M-12).</li>
 *   <li>When only one player has not finished, the game is over and that player takes the
 *       last place (FR-M-13), so the ranking always lists every player.</li>
 * </ul>
 * {@link Game} records the places; the results screen and the game history read them
 * through {@link #getStandings()}.
 */
public class Ranking {

    private final List<Player> players;
    private final List<Player> finishOrder = new ArrayList<>();

    /** @param players all players in the game, 2 or more */
    Ranking(List<Player> players) {
        if (players == null || players.size() < 2) {
            throw new IllegalArgumentException("a ranking needs 2 or more players");
        }
        this.players = List.copyOf(players);
    }

    /**
     * Gives the player the next place.
     *
     * @param player a player of this game who has no place yet
     * @return the place given, 1 for the first player to finish
     * @throws IllegalArgumentException if the player is not in this game
     * @throws IllegalStateException    if the player already has a place
     */
    int recordFinish(Player player) {
        if (player == null || !players.contains(player)) {
            throw new IllegalArgumentException(player + " is not in this game");
        }
        if (finishOrder.contains(player)) {
            throw new IllegalStateException(player + " already has place " + getRank(player));
        }
        finishOrder.add(player);
        return finishOrder.size();
    }

    /**
     * @param player a player of this game
     * @return the player's place (1 = first), or 0 if the player has no place yet
     */
    public int getRank(Player player) {
        return finishOrder.indexOf(player) + 1;
    }

    /** @return true once the player has a place */
    public boolean isRanked(Player player) {
        return finishOrder.contains(player);
    }

    /** @return the players with a place, first place first (read-only) */
    public List<Player> getFinishOrder() {
        return Collections.unmodifiableList(finishOrder);
    }

    /** @return the players still playing, in turn order */
    public List<Player> getPlayersStillPlaying() {
        List<Player> result = new ArrayList<>();
        for (Player player : players) {
            if (!isRanked(player)) {
                result.add(player);
            }
        }
        return result;
    }

    /** @return true once every player has a place, i.e. the game is over */
    public boolean isComplete() {
        return finishOrder.size() == players.size();
    }

    /** @return the player in first place, or {@code null} until a player has finished */
    public Player getFirstPlace() {
        return finishOrder.isEmpty() ? null : finishOrder.get(0);
    }

    /** @return one line per ranked player, first place first (read-only) */
    public List<Standing> getStandings() {
        List<Standing> result = new ArrayList<>();
        for (int i = 0; i < finishOrder.size(); i++) {
            result.add(new Standing(i + 1, finishOrder.get(i)));
        }
        return Collections.unmodifiableList(result);
    }
}
