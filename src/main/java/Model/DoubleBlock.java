package Model;

import java.util.List;

/**
 * A Double Block on the board: two (or more) pieces of one player on the same square
 * (SRS FR-M-06). Used by the board view to mark blocks (FR-UI-07).
 *
 * @param owner  colour of the player whose pieces form the block
 * @param square the blocked square
 * @param pieces the owner's pieces on that square (read-only, 2 or more)
 */
public record DoubleBlock(PlayerColor owner, Square square, List<Piece> pieces) {

    public DoubleBlock {
        if (owner == null || square == null || pieces == null) {
            throw new IllegalArgumentException("owner, square and pieces must not be null");
        }
        pieces = List.copyOf(pieces);
        if (pieces.size() < DoubleBlockRules.BLOCK_SIZE) {
            throw new IllegalArgumentException("a Double Block needs "
                    + DoubleBlockRules.BLOCK_SIZE + " pieces: " + pieces);
        }
    }
}
