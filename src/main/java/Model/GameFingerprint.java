package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A short text that describes the whole visible state of a game: where every piece is,
 * whose turn it is, what the game waits for, the last roll, the places, the question asked
 * and the Double Blocks (bonus, Time Travel, FR-TT-04 proposed).
 * <p>
 * The recorded game writes one fingerprint after every action. When the game is played
 * again from its seed, the fingerprints must be equal at every step; if one is not, the
 * replay is not trusted and Time Travel is not offered ({@link GameTape#verify()}).
 */
public final class GameFingerprint {

    private static final Comparator<Piece> PIECE_ORDER =
            Comparator.comparing(Piece::getColor).thenComparingInt(Piece::getNumber);

    private GameFingerprint() {
    }

    /**
     * @param game any game
     * @return its fingerprint; equal games give equal texts
     */
    public static String of(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        StringBuilder text = new StringBuilder();
        text.append(game.getPhase()).append(" turn=").append(game.getCurrentPlayer().getColor());
        DiceRoll roll = game.getLastDiceRoll();
        text.append(" roll=").append(roll == null ? "-" : roll.regular() + "x" + roll.multiplier());
        text.append(game.isSpecialRollPending() ? " specialRoll" : "")
                .append(game.isSpecialMovePending() ? " specialMove" : "");
        for (Player player : game.getPlayers()) {
            text.append(' ').append(player.getColor()).append('[');
            for (Piece piece : player.getPieces()) {
                text.append(piece.getNumber() == 0 ? "" : ",").append(piece.getProgress());
            }
            text.append(']');
        }
        text.append(" places=");
        for (Player player : game.getRanking().getFinishOrder()) {
            text.append(player.getColor()).append(';');
        }
        text.append(" legal=").append(names(game.getLegalMoves()));
        text.append(" targets=").append(names(game.getSurpriseTargets()));
        AskedQuestion asked = game.getAskedQuestion();
        text.append(" asked=").append(asked == null ? "-"
                : name(asked.piece()) + ":" + asked.question().getText());
        text.append(" blocks=");
        List<String> blocks = new ArrayList<>();
        for (DoubleBlock block : game.getDoubleBlocks()) {
            blocks.add(block.owner() + names(block.pieces()));
        }
        blocks.sort(null);
        text.append(blocks);
        return text.toString();
    }

    private static String names(List<Piece> pieces) {
        List<Piece> sorted = new ArrayList<>(pieces);
        sorted.sort(PIECE_ORDER);
        StringBuilder text = new StringBuilder("(");
        for (Piece piece : sorted) {
            text.append(name(piece)).append(' ');
        }
        return text.append(')').toString();
    }

    private static String name(Piece piece) {
        return piece.getColor().name().charAt(0) + String.valueOf(piece.getNumber());
    }
}
