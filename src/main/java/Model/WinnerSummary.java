package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Everything the winner screen shows about a finished game (FR-UI-05): the winner, the place
 * of every player with a medal and the pieces they brought home, the difficulty, how long the
 * game took and the number the game was saved under in the Game History (FR-H-02).
 * <p>
 * The places come from the game's {@link Ranking}: finishers in the order they finished
 * (FR-M-12) and the one player who did not finish last (FR-M-13). The screen only shows these
 * values; the rules for medals and for writing the game time are here, so they can be tested
 * without a window.
 * <p>
 * After a What-if game from the Time Travel screen (bonus, FR-TT-03 proposed) the summary
 * also compares the result with the real game ({@link #getWhatIfText()}).
 */
public final class WinnerSummary {

    /** The medal next to a place on the winner screen. */
    public enum Medal {
        GOLD, SILVER, BRONZE, NONE
    }

    /**
     * One line of the winner screen.
     *
     * @param rank       1 = winner
     * @param name       the player's name
     * @param color      the player's colour
     * @param piecesHome how many of the player's 4 pieces reached the finish
     * @param medal      the medal shown next to the place
     */
    public record Place(int rank, String name, PlayerColor color, int piecesHome, Medal medal) {

        public Place {
            if (rank < 1) {
                throw new IllegalArgumentException("rank must be 1 or more: " + rank);
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("name must not be empty");
            }
            if (color == null || medal == null) {
                throw new IllegalArgumentException("color and medal must not be null");
            }
            if (piecesHome < 0 || piecesHome > Player.PIECES_PER_PLAYER) {
                throw new IllegalArgumentException("pieces home must be 0-4: " + piecesHome);
            }
        }
    }

    private final List<Place> places;
    private final Difficulty difficulty;
    private final int seconds;
    private final OptionalInt savedGameId;
    /** Where the game came from if it was a What-if game; null for a real game. */
    private final RecordedGame.WhatIf whatIf;

    /**
     * @param places      one place per player, first place first, ranks 1, 2, 3...
     * @param difficulty  the difficulty that was played
     * @param seconds     how long the game took, 0 or more
     * @param savedGameId the Game History number, or empty if the game could not be saved
     */
    public WinnerSummary(List<Place> places, Difficulty difficulty, int seconds,
                         OptionalInt savedGameId) {
        this(places, difficulty, seconds, savedGameId, null);
    }

    /**
     * @param whatIf where the game came from if it was a What-if game (it is never saved),
     *               or {@code null} for a real game
     * @see #WinnerSummary(List, Difficulty, int, OptionalInt)
     */
    public WinnerSummary(List<Place> places, Difficulty difficulty, int seconds,
                         OptionalInt savedGameId, RecordedGame.WhatIf whatIf) {
        if (places == null || places.size() < GameConfig.MIN_PLAYERS) {
            throw new IllegalArgumentException("a finished game has at least 2 places");
        }
        for (int i = 0; i < places.size(); i++) {
            if (places.get(i).rank() != i + 1) {
                throw new IllegalArgumentException("places must be in rank order 1, 2, 3...");
            }
        }
        if (difficulty == null) {
            throw new IllegalArgumentException("difficulty must not be null");
        }
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be 0 or more: " + seconds);
        }
        if (savedGameId == null || (savedGameId.isPresent() && savedGameId.getAsInt() < 1)) {
            throw new IllegalArgumentException("a saved game id must be positive (FR-H-02)");
        }
        this.places = List.copyOf(places);
        this.difficulty = difficulty;
        this.seconds = seconds;
        if (whatIf != null && savedGameId.isPresent()) {
            throw new IllegalArgumentException("a What-if game is never saved");
        }
        this.savedGameId = savedGameId;
        this.whatIf = whatIf;
    }

    /**
     * Builds the summary of a game that is over.
     *
     * @param game        a finished game
     * @param seconds     how long the game took
     * @param savedGameId the number the game was saved under, or empty if saving failed
     * @throws IllegalStateException if the game is not over yet
     */
    public static WinnerSummary of(Game game, int seconds, OptionalInt savedGameId) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        if (!game.isOver()) {
            throw new IllegalStateException("the winner screen needs a game that is over");
        }
        List<Standing> standings = game.getRanking().getStandings();
        List<Place> places = new ArrayList<>();
        for (Standing standing : standings) {
            Player player = standing.player();
            places.add(new Place(standing.rank(), player.getName(), player.getColor(),
                    player.getFinishedPieceCount(game.getBoard()),
                    medalFor(standing.rank(), standings.size())));
        }
        RecordedGame.WhatIf origin = game instanceof RecordedGame recorded
                ? recorded.getWhatIf().orElse(null) : null;
        return new WinnerSummary(places, game.getConfig().getDifficulty(), seconds,
                origin == null ? savedGameId : OptionalInt.empty(), origin);
    }

    /**
     * Gold, silver and bronze for the first three places. The last place gets no medal: that
     * player is the only one who did not bring all pieces home (FR-M-13).
     *
     * @param rank    the place, 1 to {@code players}
     * @param players how many players took part (2-4)
     */
    public static Medal medalFor(int rank, int players) {
        if (rank < 1 || rank > players) {
            throw new IllegalArgumentException("rank " + rank + " is not a place among "
                    + players + " players");
        }
        if (rank == players) {
            return Medal.NONE;
        }
        if (rank == 1) {
            return Medal.GOLD;
        }
        return rank == 2 ? Medal.SILVER : Medal.BRONZE;
    }

    /**
     * Writes a game time as mm:ss, or h:mm:ss from one hour on.
     *
     * @param seconds 0 or more
     */
    public static String formatDuration(int seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be 0 or more: " + seconds);
        }
        int hours = seconds / 3600;
        int minutes = seconds % 3600 / 60;
        int rest = seconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, rest);
        }
        return String.format("%02d:%02d", minutes, rest);
    }

    /** @return the first place */
    public Place getWinner() {
        return places.get(0);
    }

    /** @return for example "Dana wins!" */
    public String getHeadline() {
        return getWinner().name() + " wins!";
    }

    /** @return every place, first place first (read-only) */
    public List<Place> getPlaces() {
        return places;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** @return for example "Medium" */
    public String getDifficultyText() {
        String name = difficulty.name();
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    public int getSeconds() {
        return seconds;
    }

    /** @return the game time as mm:ss or h:mm:ss */
    public String getDurationText() {
        return formatDuration(seconds);
    }

    /** @return the Game History number, or empty if the game could not be saved */
    public OptionalInt getSavedGameId() {
        return savedGameId;
    }

    /**
     * @return "Saved to Game History (game #7)", the What-if text for a What-if game, or an
     *         empty text if the game was not saved
     */
    public String getSavedText() {
        if (whatIf != null) {
            return getWhatIfText();
        }
        return savedGameId.isPresent()
                ? "Saved to Game History (game #" + savedGameId.getAsInt() + ")"
                : "";
    }

    /** @return where the game came from if it was a What-if game; empty for a real game */
    public Optional<RecordedGame.WhatIf> getWhatIf() {
        return Optional.ofNullable(whatIf);
    }

    /**
     * @return for a What-if game, how its result compares with the real game, for example
     *         "What-if game, not saved: in the real game Omar won - this time Dana wins!";
     *         an empty text for a real game
     */
    public String getWhatIfText() {
        if (whatIf == null) {
            return "";
        }
        String start = "What-if game, not saved: ";
        Place winner = getWinner();
        // a What-if game has the same players as the real game: the colour names the player
        if (winner.color() == whatIf.realWinnerColor()) {
            return start + winner.name() + " won the real game too.";
        }
        return start + "in the real game " + whatIf.realWinnerName() + " won - this time "
                + winner.name() + " wins!";
    }
}
