package View;

import Model.Game;
import Model.Piece;
import Model.Player;
import Model.SurpriseEvent;
import Model.SurpriseResult;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * The windows of a Surprise square (FR-S-04, FR-S-09, FR-UI-04, QUAL-07): the choice of an
 * opponent piece for event 2, and the report of every event and its outcome.
 * <p>
 * The text is built by {@link #describe}, which needs no screen, so it can be tested.
 * The rules themselves are in the Model ({@link Game}, {@code SurpriseEffect}).
 */
public final class SurpriseDialog {

    private SurpriseDialog() {
    }

    /**
     * Asks the current player to choose the opponent piece that event 2 pushes back
     * (FR-S-04). Only the pieces the Model allows are offered; the window opens again until
     * one is chosen, because the event must be resolved before the game goes on.
     *
     * @param parent the game screen
     * @param game   the game waiting for the choice
     * @return the chosen piece, one of {@link Game#getSurpriseTargets()}
     */
    public static Piece chooseTarget(Component parent, Game game) {
        List<Piece> targets = game.getSurpriseTargets();
        String[] labels = new String[targets.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = targetLabel(game, targets.get(i));
        }
        String message = "<html>Surprise! " + SurpriseEvent.MOVE_OPPONENT_BACK.getTitle() + "<br>"
                + escape(game.getCurrentPlayer().getName())
                + ", choose an opponent's piece. A regular die is rolled and the piece<br>"
                + "moves back half the roll, rounded up.</html>";
        while (true) {
            Object choice = JOptionPane.showInputDialog(parent, message, "Surprise square",
                    JOptionPane.QUESTION_MESSAGE, null, labels, labels[0]);
            for (int i = 0; i < labels.length; i++) {
                if (labels[i].equals(choice)) {
                    return targets.get(i);
                }
            }
        }
    }

    /**
     * Shows which event happened and what it did (FR-S-09).
     *
     * @param parent the game screen
     * @param game   the game
     * @param result the event and its outcome
     */
    public static void showEvent(Component parent, Game game, SurpriseResult result) {
        JOptionPane.showMessageDialog(parent, describe(game, result),
                "Surprise! " + result.event().getTitle(), JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * @param game   the game
     * @param result the event and its outcome
     * @return one or two sentences for the players, e.g.
     *         "Surprise! Three steps back: Dana's piece moves back 3 steps."
     */
    public static String describe(Game game, SurpriseResult result) {
        String player = result.player().getName();
        StringBuilder text = new StringBuilder("Surprise! " + result.event().getTitle() + ": ");
        switch (result.event()) {
            case GO_TO_FINISH:
                text.append(player).append("'s piece goes straight to its finish square.");
                break;
            case MOVE_OPPONENT_BACK:
                if (result.movedPiece() == null) {
                    text.append("no opponent piece is on the board, so nothing happens.");
                } else {
                    text.append(player).append(" rolled ").append(result.dieRoll()).append(": ")
                        .append(ownerName(game, result.movedPiece())).append("'s piece ")
                        .append(movedText(result));
                }
                break;
            case BACK_TO_CASTLE:
                text.append(player).append("'s piece goes back to its castle.");
                break;
            case BACK_THREE:
                text.append(player).append("'s piece ").append(movedText(result));
                break;
            case LOSE_NEXT_TURN:
                text.append(player).append(" loses the next turn.");
                break;
            case SPECIAL_ROLL:
            default:
                text.append(player).append(" gets a special roll of the regular die and the ")
                    .append("UltraBoost die - click Roll Dice.");
                break;
        }
        if (result.capturedAny()) {
            text.append(" Captured ").append(result.captured().size()).append(" piece(s)!");
        }
        if (game.getRanking().isRanked(result.player()) && !game.isOver()) {
            text.append(" ").append(player).append(" finished in place ")
                .append(game.getRanking().getRank(result.player())).append("!");
        }
        return text.toString();
    }

    /** @return e.g. "moves back 3 steps." or "stops at its Start square." */
    private static String movedText(SurpriseResult result) {
        int steps = Math.abs(result.toProgress() - result.fromProgress());
        String stepText = steps + (steps == 1 ? " step" : " steps");
        switch (result.limit()) {
            case STOPPED_AT_START:
                return "moves back " + stepText + " and stops at its Start square.";
            case STOPPED_BEFORE_BLOCK:
                return steps == 0 ? "cannot move: a Double Block is right behind it."
                        : "moves back " + stepText + " and stops before a Double Block.";
            case NONE:
            default:
                return steps == 0 ? "stays where it is." : "moves back " + stepText + ".";
        }
    }

    /** @return e.g. "Omar (Green) - piece 2, 14 steps from its Start" */
    static String targetLabel(Game game, Piece piece) {
        String where = piece.getProgress() > game.getBoard().getStepsToArrow(piece.getColor())
                ? "on its home path"
                : piece.getProgress() + " steps from its Start";
        return ownerName(game, piece) + " (" + piece.getColor().getDisplayName() + ") - piece "
                + (piece.getNumber() + 1) + ", " + where;
    }

    private static String ownerName(Game game, Piece piece) {
        List<String> names = new ArrayList<>();
        for (Player owner : game.getPlayers()) {
            if (owner.getPieces().contains(piece)) {
                names.add(owner.getName());
            }
        }
        return names.isEmpty() ? piece.getColor().getDisplayName() : names.get(0);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
