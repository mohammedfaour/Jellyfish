package Model;

import java.util.List;
import java.util.Optional;

/**
 * Observer of a replayed game that says in words what one action did, for the Time Travel
 * screen (bonus, FR-TT-02 proposed): "Dana rolled 6 and brought piece 2 out of the castle",
 * "Omar answered a Hard question wrong (B): piece 1 goes back 3 squares", ...
 * <p>
 * Call {@link #begin(Game)} before an action and {@link #text(Player)} and {@link #moment()}
 * after it. The narrator only listens; it never changes the game.
 */
final class StepNarrator implements GameListener {

    private final StringBuilder text = new StringBuilder();
    private Timeline.Moment moment = Timeline.Moment.NONE;
    private int rankedBefore;
    /** The first capture of the step, or null. */
    private Capture capture;

    /** Starts a new step. */
    void begin(Game game) {
        text.setLength(0);
        moment = Timeline.Moment.NONE;
        capture = null;
        rankedBefore = game.getRanking().getFinishOrder().size();
    }

    /**
     * @param actor who gave the input, used if nothing was heard (should not happen)
     * @return what the step did
     */
    String text(Player actor) {
        return text.length() == 0 ? actor.getName() + " played." : text.toString();
    }

    /** @return the most important thing that happened in the step */
    Timeline.Moment moment() {
        return moment;
    }

    /** @return the first capture of the step, or empty if nothing was captured */
    Optional<Capture> capture() {
        return Optional.ofNullable(capture);
    }

    @Override
    public void diceRolled(Game game, RollResult roll) {
        sentence(roll.player().getName() + " rolled " + roll.value()
                + (roll.hasMultiplier() ? " and " + roll.multiplierValue() : ""));
        switch (roll.outcome()) {
            case ROLL_AGAIN -> text.append(": no piece can move, so ").append(roll.player().getName())
                    .append(" rolls again");
            case TURN_PASSED -> text.append(": no piece can move");
            case TURN_FORFEITED -> text.append(": three 6s in a row, so the turn is lost");
            default -> text.append(game.getLegalMoves().size() == 1 ? ": one piece can move"
                    : ": " + game.getLegalMoves().size() + " pieces can move");
        }
    }

    @Override
    public void pieceMoved(Game game, Player mover, MoveResult result) {
        String piece = "piece " + (result.piece().getNumber() + 1);
        if (result.leftCastle()) {
            sentence(mover.getName() + " brought " + piece + " out of the castle");
        } else {
            sentence(mover.getName() + " moved " + piece + " forward "
                    + squares(result.toProgress() - result.fromProgress()));
        }
        if (result.stoppedByBlock()) {
            text.append(" (stopped before a Double Block)");
        }
        captured(game, result.piece(), result.toProgress(), result.captured());
        if (result.finished()) {
            text.append(", and it reached home");
        }
        finishCheck(game);
    }

    @Override
    public void questionAnswered(Game game, AskedQuestion asked, int chosenIndex) {
        boolean right = asked.question().isCorrect(chosenIndex);
        String level = asked.level().getDisplayName();
        sentence(asked.player().getName() + " answered " + (level.startsWith("E") ? "an " : "a ") + level
                + " question " + (right ? "right" : "wrong") + " (" + (char) ('A' + chosenIndex) + ")");
        raise(right ? Timeline.Moment.RIGHT_ANSWER : Timeline.Moment.WRONG_ANSWER);
    }

    @Override
    public void questionEffectApplied(Game game, QuestionEffectResult result) {
        String piece = "piece " + (result.piece().getNumber() + 1);
        if (result.moved()) {
            int steps = result.stepsMoved();
            text.append(": ").append(piece).append(steps > 0 ? " goes forward " : " goes back ")
                    .append(squares(Math.abs(steps)));
        } else {
            text.append(": ").append(piece).append(" cannot move");
        }
        captured(game, result.piece(), result.toProgress(), result.captured());
        if (result.finished()) {
            text.append(", and it reached home");
        }
        finishCheck(game);
    }

    @Override
    public void surpriseEventApplied(Game game, SurpriseResult result) {
        sentence("Surprise for " + result.player().getName() + ": " + result.event().getTitle());
        if (result.moved()) {
            Piece moved = result.movedPiece();
            text.append(" - ").append(ownerName(game, moved.getColor())).append("'s piece ")
                    .append(moved.getNumber() + 1).append(result.toProgress() > result.fromProgress()
                            ? " goes forward" : " goes back");
        }
        raise(Timeline.Moment.SURPRISE);
        captured(game, result.movedPiece(), result.toProgress(), result.captured());
        if (result.finished()) {
            text.append(", and it reached home");
        }
        finishCheck(game);
    }

    @Override
    public void gameOver(Game game) {
        sentence("The game is over: " + game.getWinner().getName() + " won");
    }

    private void captured(Game game, Piece attacker, int progress, List<Piece> captured) {
        for (Piece piece : captured) {
            if (capture == null) {
                capture = Capture.of(game, attacker, progress, piece);
            }
            text.append(", and sent ").append(ownerName(game, piece.getColor())).append("'s piece ")
                    .append(piece.getNumber() + 1).append(" back to the castle");
            raise(Timeline.Moment.CAPTURE);
        }
    }

    /** A player was ranked during this step: all four pieces are home. */
    private void finishCheck(Game game) {
        List<Player> order = game.getRanking().getFinishOrder();
        if (order.size() > rankedBefore) {
            raise(Timeline.Moment.FINISH);
        }
    }

    private void sentence(String words) {
        if (text.length() > 0) {
            text.append(". ");
        }
        text.append(words);
    }

    private void raise(Timeline.Moment next) {
        if (priority(next) > priority(moment)) {
            moment = next;
        }
    }

    /** FINISH matters most, then a capture, a Surprise event, an answer. */
    private static int priority(Timeline.Moment moment) {
        return switch (moment) {
            case FINISH -> 4;
            case CAPTURE -> 3;
            case SURPRISE -> 2;
            case RIGHT_ANSWER, WRONG_ANSWER -> 1;
            default -> 0;
        };
    }

    private static String squares(int count) {
        return count == 1 ? "1 square" : count + " squares";
    }

    private static String ownerName(Game game, PlayerColor color) {
        for (Player player : game.getPlayers()) {
            if (player.getColor() == color) {
                return player.getName();
            }
        }
        return color.getDisplayName();
    }
}
