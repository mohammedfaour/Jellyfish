package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The choices made on the setup screen: difficulty, and a name and colour for each
 * player (SRS FR-G-01..03), and whether a person or the computer plays for each player
 * (bonus). A {@code GameConfig} is always valid; {@link Game} is
 * created from it.
 * <p>
 * The rules are in {@link #validate}, which the setup screen can call to show a message
 * before a game is started. Names are trimmed before they are checked and stored.
 */
public final class GameConfig {

    /** Fewest players in a game. */
    public static final int MIN_PLAYERS = 2;
    /** Most players in a game (one per colour). */
    public static final int MAX_PLAYERS = 4;
    /** Maximum length of a player name. */
    public static final int MAX_NAME_LENGTH = 15;

    private final Difficulty difficulty;
    private final List<String> playerNames;
    private final List<PlayerColor> playerColors;
    private final List<PlayerType> playerTypes;

    /**
     * @param difficulty   the chosen difficulty
     * @param playerNames  one name per player, in turn order
     * @param playerColors one colour per player, in the same order as the names
     * @throws IllegalArgumentException with the message from {@link #validate} if the
     *                                  input breaks a setup rule
     */
    public GameConfig(Difficulty difficulty, List<String> playerNames,
                      List<PlayerColor> playerColors) {
        this(difficulty, playerNames, playerColors, null);
    }

    /**
     * A setup in which some players may be played by the computer (bonus).
     *
     * @param playerTypes who plays for each player, in the same order as the names; null
     *                    means that every player is a person
     * @throws IllegalArgumentException if the input breaks a setup rule, or the list of
     *                                  types does not have one type per player
     */
    public GameConfig(Difficulty difficulty, List<String> playerNames,
                      List<PlayerColor> playerColors, List<PlayerType> playerTypes) {
        String error = validate(difficulty, playerNames, playerColors);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        List<PlayerType> types = new ArrayList<>();
        if (playerTypes == null) {
            for (int i = 0; i < playerNames.size(); i++) {
                types.add(PlayerType.HUMAN);
            }
        } else {
            if (playerTypes.size() != playerNames.size()) {
                throw new IllegalArgumentException("Each player needs one player type.");
            }
            for (PlayerType type : playerTypes) {
                if (type == null) {
                    throw new IllegalArgumentException("Each player needs one player type.");
                }
                types.add(type);
            }
        }
        this.difficulty = difficulty;
        this.playerNames = Collections.unmodifiableList(trimAll(playerNames));
        this.playerColors = Collections.unmodifiableList(new ArrayList<>(playerColors));
        this.playerTypes = Collections.unmodifiableList(types);
    }

    /**
     * Checks the setup input.
     *
     * @return a message to show to the players, or {@code null} when the input is valid
     */
    public static String validate(Difficulty difficulty, List<String> playerNames,
                                  List<PlayerColor> playerColors) {
        if (difficulty == null) {
            return "Please choose a difficulty.";
        }
        if (playerNames == null || playerColors == null
                || playerNames.size() != playerColors.size()) {
            return "Each player needs a name and a colour.";
        }
        if (playerNames.size() < MIN_PLAYERS || playerNames.size() > MAX_PLAYERS) {
            return "A game needs " + MIN_PLAYERS + " to " + MAX_PLAYERS + " players.";
        }
        Set<String> usedNames = new HashSet<>();
        for (int i = 0; i < playerNames.size(); i++) {
            String name = playerNames.get(i) == null ? "" : playerNames.get(i).trim();
            if (name.isEmpty()) {
                return "Player " + (i + 1) + ": please enter a name.";
            }
            if (name.length() > MAX_NAME_LENGTH) {
                return "Player " + (i + 1) + ": the name can have at most "
                        + MAX_NAME_LENGTH + " characters.";
            }
            if (!usedNames.add(name.toLowerCase(Locale.ROOT))) {
                return "Each player needs a different name (\"" + name + "\" is used twice).";
            }
        }
        // A loop, not contains(null): List.of(...) throws NullPointerException on contains(null).
        for (PlayerColor color : playerColors) {
            if (color == null) {
                return "Each player needs a name and a colour.";
            }
        }
        if (new HashSet<>(playerColors).size() < playerColors.size()) {
            return "Each player needs a different colour.";
        }
        return null;
    }

    /** @return the chosen difficulty */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** @return the number of players */
    public int getPlayerCount() {
        return playerNames.size();
    }

    /** @return the players' names (trimmed), in turn order (read-only) */
    public List<String> getPlayerNames() {
        return playerNames;
    }

    /** @return the players' colours, in turn order (read-only) */
    public List<PlayerColor> getPlayerColors() {
        return playerColors;
    }

    /** @return who plays for each player, in turn order (read-only) */
    public List<PlayerType> getPlayerTypes() {
        return playerTypes;
    }

    /**
     * @param color the colour of a player in this game
     * @return who plays for that player
     * @throws IllegalArgumentException if no player has this colour
     */
    public PlayerType getPlayerType(PlayerColor color) {
        int index = playerColors.indexOf(color);
        if (index < 0) {
            throw new IllegalArgumentException("no player has the colour " + color);
        }
        return playerTypes.get(index);
    }

    private static List<String> trimAll(List<String> names) {
        List<String> trimmed = new ArrayList<>();
        for (String name : names) {
            trimmed.add(name.trim());
        }
        return trimmed;
    }
}
