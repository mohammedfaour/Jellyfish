package Model;

/**
 * One line of the final ranking shown on the results screen (SRS FR-M-12, FR-UI-05).
 *
 * @param rank   place of the player, 1 for the first player to finish
 * @param player the player
 */
public record Standing(int rank, Player player) {

    public Standing {
        if (rank < 1) {
            throw new IllegalArgumentException("rank must be 1 or more: " + rank);
        }
        if (player == null) {
            throw new IllegalArgumentException("player must not be null");
        }
    }
}
