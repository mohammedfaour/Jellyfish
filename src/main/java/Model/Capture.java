package Model;

import java.util.Optional;

/**
 * A capture that really happened in a step of a finished game (bonus, FR-TT-04 proposed):
 * who captured whom, and on which square. The Time Travel screen shows it as a short film.
 * <p>
 * The pieces are named by colour and number, not by the Java object, because every replay of
 * a game has its own pieces.
 *
 * @param by           the colour of the piece that captured
 * @param of           the colour of the captured piece
 * @param victimNumber the number of the captured piece, 0 to 3
 * @param square       the route index of the square where it happened
 */
public record Capture(PlayerColor by, PlayerColor of, int victimNumber, int square) {

    public Capture {
        if (by == null || of == null) {
            throw new IllegalArgumentException("colours must not be null");
        }
        if (by == of) {
            throw new IllegalArgumentException("a player never captures an own piece: " + by);
        }
        if (victimNumber < 0 || square < 0) {
            throw new IllegalArgumentException("number and square must not be negative: "
                    + victimNumber + ", " + square);
        }
    }

    /**
     * @param game     the game it happened in
     * @param attacker the piece that captured
     * @param progress where the attacker landed, as its progress
     * @param victim   the captured piece
     * @return the capture
     */
    static Capture of(Game game, Piece attacker, int progress, Piece victim) {
        Square square = game.getBoard().getSquareAtProgress(attacker.getColor(), progress);
        return new Capture(attacker.getColor(), victim.getColor(), victim.getNumber(), square.getIndex());
    }

    /**
     * @param game any replay of the same game
     * @return the captured piece in that game, or empty if its colour does not play there
     */
    public Optional<Piece> victimIn(Game game) {
        return game.getPlayers().stream().filter(player -> player.getColor() == of)
                .flatMap(player -> player.getPieces().stream())
                .filter(piece -> piece.getNumber() == victimNumber).findFirst();
    }
}
