package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * The Smart Move Advisor (bonus, Exercise 7): a hint for a person who must choose which piece
 * to move. It recommends the move the {@link SmartComputer} would play, says why, and warns
 * about the player's other pieces that are in danger.
 * <p>
 * Its dangers are real ones ({@link CaptureThreats}): an opponent piece can capture the
 * piece with one possible roll of the level's dice, by the game's movement and capture rules.
 * The smart computer's DANGER and ESCAPE points are only an estimate by distance; where no
 * real threat stands behind them the details call them an estimate, and the message line
 * does not mention them. The points themselves are never changed.
 * <p>
 * It only reads the game: it never moves a piece and never changes the game. A hint exists
 * only while the current player must choose a piece ({@link Game.Phase#WAITING_FOR_MOVE});
 * the rules of the game, the dice and the level are the same as for the move itself.
 */
public final class MoveAdvisor {

    /** The smart computer's rules decide the hint; its random answers are never used here. */
    private final SmartComputer rules = new SmartComputer(new Random(0));

    /**
     * @param game the game
     * @return the hint for the current player, or empty if no piece must be chosen now (the
     *         dice were not rolled yet, a question is open, the game is over) or none may move
     */
    public Optional<MoveAdvice> advise(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("game must not be null");
        }
        List<Piece> legal = game.getLegalMoves();
        if (game.getPhase() != Game.Phase.WAITING_FOR_MOVE || legal.isEmpty()) {
            return Optional.empty();
        }
        Piece best = rules.choosePiece(game);
        MoveEvaluation evaluation = rules.evaluate(game, best).orElseThrow();
        // Real threats, on a copy of the position after the recommended move (a block it
        // breaks, a piece it captures), not the smart computer's estimate by distance.
        CaptureThreats after = CaptureThreats.afterMove(game, best);
        Player player = game.getCurrentPlayer();
        List<MoveAdvice.Warning> warnings = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            if (piece != best) {   // the recommended piece's danger is the landing threat
                after.threatTo(piece).ifPresent(threat -> warnings.add(new MoveAdvice.Warning(piece, threat)));
            }
        }
        Optional<Piece> escaped = evaluation.has(MoveEvaluation.Kind.ESCAPE)
                ? CaptureThreats.now(game).threatTo(best) : Optional.empty();
        return Optional.of(new MoveAdvice(player, evaluation, warnings, legal.size(),
                after.threatTo(best), escaped));
    }

    /**
     * Writes the hint in a few words, for the message line, e.g. "Hint: move piece 2 - it
     * captures Omar's piece. Careful: Lior can capture piece 1." Pieces are numbered 1 to 4, as on the keys.
     *
     * @param game   the game the hint is for
     * @param advice the hint
     * @return the text
     */
    public static String describe(Game game, MoveAdvice advice) {
        MoveEvaluation move = advice.evaluation();
        List<String> why = new ArrayList<>();          // the strongest reason first
        if (move.has(MoveEvaluation.Kind.FINISH)) {
            why.add("reaches home");
        }
        move.reason(MoveEvaluation.Kind.CAPTURE).ifPresent(r -> why.add("captures " + owner(game, r.other()) + "'s piece"));
        if (move.has(MoveEvaluation.Kind.LEAVE_CASTLE)) {
            why.add("comes out of the castle");
        }
        advice.currentThreat().ifPresent(threat -> why.add("escapes " + owner(game, threat)));
        if (move.has(MoveEvaluation.Kind.SAFE)) {
            why.add("lands on a safe square");
        }
        if (why.isEmpty()) {
            why.add(advice.choices() == 1 ? "is the only piece that can move"
                    : move.reason(MoveEvaluation.Kind.ESCAPE)   // an estimate only: no danger is claimed
                            .map(r -> "moves away from " + owner(game, r.other()) + "'s piece")
                            .orElse("gets furthest ahead"));
        }
        // The message line has room for three lines: one more sentence at most, the danger of
        // this move or else a warning about another piece. Everything is in details().
        String more = advice.landingThreat()
                .map(threat -> owner(game, threat) + " could reach it there.").orElse(warning(game, advice.warnings()));
        int reasons = more.isEmpty() ? 2 : 1;
        StringBuilder text = new StringBuilder("Hint: move piece ").append(number(advice.piece()))
                .append(" - it ").append(join(why.subList(0, Math.min(reasons, why.size())))).append('.');
        if (!more.isEmpty()) {
            text.append(' ').append(more);
        }
        return text.toString();
    }

    /** @return e.g. "Careful: Omar can capture piece 2.", or "" without warnings */
    private static String warning(Game game, List<MoveAdvice.Warning> warnings) {
        if (warnings.isEmpty()) {
            return "";
        }
        if (warnings.size() == 1) {
            return "Careful: " + owner(game, warnings.get(0).threat()) + " can capture piece "
                    + number(warnings.get(0).piece()) + ".";
        }
        List<String> numbers = new ArrayList<>();
        for (MoveAdvice.Warning warning : warnings) {
            numbers.add(String.valueOf(number(warning.piece())));
        }
        return "Careful: pieces " + join(numbers) + " are in danger.";
    }

    /**
     * Every part of the points of the recommended move, and every warning, one per line, e.g.
     * "Captures Omar's piece: +500". The smart computer compares the totals of all the moves.
     *
     * @param game   the game the hint is for
     * @param advice the hint
     * @return the lines
     */
    public static List<String> details(Game game, MoveAdvice advice) {
        List<String> lines = new ArrayList<>();
        MoveEvaluation move = advice.evaluation();
        for (MoveEvaluation.Reason reason : move.reasons()) {
            if (reason.kind() == MoveEvaluation.Kind.PROGRESS && reason.points() == 0) {
                continue;   // a piece that comes out of its castle stands on its Start square: no steps yet
            }
            String what = switch (reason.kind()) {
                case PROGRESS -> "Progress: " + move.target() + " steps from Start";
                case FINISH -> "Reaches home";
                case CAPTURE -> "Captures " + owner(game, reason.other()) + "'s piece";
                case LEAVE_CASTLE -> "Comes out of the castle";
                case SAFE -> "Ends on a safe square";
                // The points of ESCAPE and DANGER are an estimate by distance: say so unless a
                // real capture stands behind them.
                case ESCAPE -> advice.currentThreat()
                        .map(threat -> "Gets away from " + owner(game, threat) + "'s piece")
                        .orElse("Estimate: moves away from " + owner(game, reason.other())
                                + "'s piece, which could not capture it");
                case DANGER -> advice.landingThreat()
                        .map(threat -> owner(game, threat) + "'s piece could capture it there")
                        .orElse("Estimate: ends near " + owner(game, reason.other())
                                + "'s piece, which cannot capture it there");
            };
            lines.add(what + ": " + (reason.points() >= 0 ? "+" : "") + reason.points());
        }
        lines.add("Total: " + move.total() + " points, the best of " + advice.choices()
                + (advice.choices() == 1 ? " move" : " moves"));
        if (!move.has(MoveEvaluation.Kind.DANGER)) {   // a real threat the estimate did not see
            advice.landingThreat().ifPresent(threat -> lines.add("Careful: piece " + number(advice.piece())
                    + " can be captured there by " + owner(game, threat) + "'s piece"));
        }
        for (MoveAdvice.Warning warning : advice.warnings()) {
            lines.add("Careful: piece " + number(warning.piece()) + " can be captured by "
                    + owner(game, warning.threat()) + "'s piece");
        }
        return lines;
    }

    private static int number(Piece piece) {
        return piece.getNumber() + 1;
    }

    /** @return the name of the player who owns the piece */
    private static String owner(Game game, Piece piece) {
        for (Player player : game.getPlayers()) {
            if (player.getColor() == piece.getColor()) {
                return player.getName();
            }
        }
        return piece.getColor().getDisplayName();
    }

    /** @return "a", "a and b", or "a, b and c" */
    private static String join(List<String> parts) {
        if (parts.size() == 1) {
            return parts.get(0);
        }
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.get(parts.size() - 1);
    }
}
