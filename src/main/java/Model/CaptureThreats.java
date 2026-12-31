package Model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;

/**
 * Which opponent piece could <i>really</i> capture a piece with its next roll (bonus,
 * Exercise 7: the danger warnings of the Smart Move Advisor, fixed after the review of
 * PR #51). A threat exists only if one possible roll of the level's dice lets an opponent's
 * piece make a legal move that ends on the piece's square and captures it there.
 * <p>
 * The game's own rules decide this, they are not repeated here: {@link MoveService} decides
 * where a piece goes with a roll (exact finish, castle exit on a 6, Double Blocks that may
 * not be landed on or passed, the stop before a block, the Arrow square that turns a piece
 * off the ring, the multiplier of the level) and {@link CaptureRules} decides whether that
 * move captures (a lone piece on an unprotected square).
 * <p>
 * It works on a private copy of the players and pieces, never on the game: it does not move
 * a live piece, roll a die, use the game's random numbers, tell a listener or change the
 * turn. {@link #afterMove} first plays the recommended move on the copy, so a Double Block it
 * breaks and an opponent piece it captures are taken into account.
 */
final class CaptureThreats {

    /**
     * Every value the level's dice can show (Easy 1-6; Medium 1-6 with Boost 1-3; Hard 1-6
     * with UltraBoost 1-6), worked out once from the level's factory.
     */
    private static final Map<Difficulty, List<DiceRoll>> ROLLS = new EnumMap<>(Difficulty.class);

    static {
        for (Difficulty level : Difficulty.values()) {
            // A fresh Random only builds the dice; nothing is rolled.
            DiceSet dice = DiceFactory.forDifficulty(level).createDice(new Random(0));
            List<DiceRoll> rolls = new ArrayList<>();
            Dice step = dice.getStepDie();
            for (int regular = step.getMinValue(); regular <= step.getMaxValue(); regular++) {
                if (dice.getMultiplierDie().isEmpty()) {
                    rolls.add(DiceRoll.regularOnly(regular));
                    continue;
                }
                Dice multiplier = dice.getMultiplierDie().get();
                for (int n = multiplier.getMinValue(); n <= multiplier.getMaxValue(); n++) {
                    rolls.add(new DiceRoll(regular, n));
                }
            }
            ROLLS.put(level, List.copyOf(rolls));
        }
    }

    private final Board board;
    private final List<Player> copies = new ArrayList<>();
    private final Map<Piece, Piece> copyOf = new IdentityHashMap<>();
    private final Map<Piece, Piece> liveOf = new IdentityHashMap<>();
    private final MoveService rules;

    private CaptureThreats(Game game, MovementStrategy strategy) {
        board = game.getBoard();
        for (Player player : game.getPlayers()) {
            Player copy = new Player(player.getName(), player.getColor());
            for (Piece piece : player.getPieces()) {
                Piece twin = copy.getPieces().get(piece.getNumber());
                if (!piece.isInCastle()) {
                    twin.moveTo(piece.getProgress());
                }
                copyOf.put(piece, twin);
                liveOf.put(twin, piece);
            }
            copies.add(copy);
        }
        rules = new MoveService(board, copies, strategy);
    }

    /**
     * @param game the game
     * @return the threats where the pieces stand now
     */
    static CaptureThreats now(Game game) {
        return new CaptureThreats(game, levelMovement(game));
    }

    /**
     * The threats after the current player has moved this piece with the last roll.
     *
     * @param game  a game that waits for the current player to move
     * @param piece one of the game's legal moves
     * @return the threats in the position after that move (and its capture, if any)
     * @throws IllegalArgumentException if the piece may not move
     */
    static CaptureThreats afterMove(Game game, Piece piece) {
        if (!game.getLegalMoves().contains(piece)) {
            throw new IllegalArgumentException(piece + " cannot move now");
        }
        // The move itself uses the strategy of this roll (the special roll of Surprise event 6
        // moves with the multiplier on any level); the opponents' next rolls use the level's.
        CaptureThreats threats = new CaptureThreats(game, game.getMovementStrategy());
        threats.rules.apply(threats.copyOf.get(piece), game.getLastDiceRoll());
        threats.rules.setMovementStrategy(levelMovement(game));
        return threats;
    }

    /**
     * @param piece a piece of the game (not of the copy)
     * @return the first opponent piece, in player and piece order, that can capture it with
     *         one roll, or empty; a piece in its castle, captured on the copy, or finished is
     *         never in danger
     */
    Optional<Piece> threatTo(Piece piece) {
        Piece target = copyOf.get(piece);
        if (target == null) {
            throw new IllegalArgumentException(piece + " is not in this game");
        }
        if (target.isInCastle() || target.isFinished(board)) {
            return Optional.empty();
        }
        Square square = target.getSquare(board);
        for (Player player : copies) {
            if (player.getColor() == target.getColor()) {
                continue;
            }
            for (Piece attacker : player.getPieces()) {
                if (canCapture(attacker, target, square)) {
                    return Optional.of(liveOf.get(attacker));
                }
            }
        }
        return Optional.empty();
    }

    /** @return true if one roll moves the attacker onto the square and the move captures the target */
    private boolean canCapture(Piece attacker, Piece target, Square square) {
        for (DiceRoll roll : ROLLS.get(board.getDifficulty())) {
            OptionalInt to = rules.targetProgress(attacker, roll);
            if (to.isEmpty() || board.getSquareAtProgress(attacker.getColor(), to.getAsInt()) != square) {
                continue;
            }
            int from = attacker.getProgress();
            attacker.moveTo(to.getAsInt());        // only the copy: to ask the capture rules
            boolean captures = rules.getCaptureRules().capturablePieces(attacker).contains(target);
            if (from == Piece.IN_CASTLE) {
                attacker.returnToCastle();
            } else {
                attacker.moveTo(from);
            }
            if (captures) {
                return true;
            }
        }
        return false;
    }

    /** @return how the game's dice move a piece (not a special roll's strategy) */
    private static MovementStrategy levelMovement(Game game) {
        return MovementStrategy.forDice(game.getDice());
    }
}
