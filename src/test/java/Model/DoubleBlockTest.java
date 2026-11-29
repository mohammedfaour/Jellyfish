package Model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Unit tests for the Double Block rules (SRS FR-M-06..08) in {@link DoubleBlockRules} and
 * their use in {@link MoveService}, including the Ludo Project V2 rule that a blocked piece
 * stops before the block when it is the player's only possible move.
 */
class DoubleBlockTest {

    private final Board board = BoardFactory.createEasy(new Random(2026));
    private final Player red = new Player("Dana", PlayerColor.RED);
    private final Player green = new Player("Omar", PlayerColor.GREEN);
    private final MoveService moves = new MoveService(board, List.of(red, green));
    private final DoubleBlockRules blocks = moves.getDoubleBlockRules();

    private final Piece red0 = red.getPieces().get(0);
    private final Piece red1 = red.getPieces().get(1);
    private final Piece red2 = red.getPieces().get(2);
    private final Piece green0 = green.getPieces().get(0);
    private final Piece green1 = green.getPieces().get(1);

    /** @return progress at which a piece of this colour stands on a route square, or -1 */
    private int progressAt(PlayerColor color, int routeIndex) {
        int progress = Math.floorMod(routeIndex - board.getStartIndex(color), board.getRouteLength());
        return progress <= board.getStepsToArrow(color) ? progress : -1;
    }

    /** @return a route square of the type that Green reaches with progress 10-40 and Red with 5 or more */
    private int squareOfType(SquareType type) {
        for (int index : board.getRouteIndexesOfType(type)) {
            int greenProgress = progressAt(PlayerColor.GREEN, index);
            if (greenProgress >= 10 && greenProgress <= 40 && progressAt(PlayerColor.RED, index) >= 5) {
                return index;
            }
        }
        return fail("no suitable " + type + " square");
    }

    /** Puts two red pieces on a route square: a Red Double Block. */
    private Square redBlockOn(int routeIndex) {
        red0.moveTo(progressAt(PlayerColor.RED, routeIndex));
        red1.moveTo(progressAt(PlayerColor.RED, routeIndex));
        return board.getRouteSquare(routeIndex);
    }

    /** Puts a green piece some steps before a route square. */
    private Piece greenBefore(int routeIndex, int steps) {
        green0.moveTo(progressAt(PlayerColor.GREEN, routeIndex) - steps);
        return green0;
    }

    /** Gives Green a second piece that can always make a full short move (no partial moves). */
    private void greenHasAnotherFullMove() {
        green1.moveTo(1);
    }

    // ---- FR-M-06: formation ----

    @Test
    void twoPiecesOfOnePlayerOnASquareFormADoubleBlock() {
        Square square = redBlockOn(squareOfType(SquareType.REGULAR));

        assertTrue(blocks.isDoubleBlock(square));
        List<DoubleBlock> found = blocks.getBlocks();
        assertEquals(1, found.size());
        assertEquals(PlayerColor.RED, found.get(0).owner());
        assertSame(square, found.get(0).square());
        assertEquals(List.of(red0, red1), found.get(0).pieces());
    }

    @Test
    void onePieceOrPiecesOfTwoColoursAreNoBlock() {
        int star = squareOfType(SquareType.PROTECTION);
        red0.moveTo(progressAt(PlayerColor.RED, star));
        assertFalse(blocks.isDoubleBlock(board.getRouteSquare(star)), "one piece");

        green0.moveTo(progressAt(PlayerColor.GREEN, star));
        assertFalse(blocks.isDoubleBlock(board.getRouteSquare(star)), "two colours share a star");
        assertTrue(blocks.getBlocks().isEmpty());
    }

    @Test
    void threePiecesOfOnePlayerAlsoBlock() {
        int index = squareOfType(SquareType.REGULAR);
        Square square = redBlockOn(index);
        red2.moveTo(progressAt(PlayerColor.RED, index));

        assertTrue(blocks.isDoubleBlock(square));
        assertEquals(3, blocks.getBlocks().get(0).pieces().size());
    }

    @Test
    void aBlockCanBeFormedOnAnyTypeOfSquare() {
        Square star = redBlockOn(squareOfType(SquareType.PROTECTION));
        assertTrue(blocks.isDoubleBlock(star), "Protection square");

        red0.moveTo(0);
        red1.moveTo(0);
        assertTrue(blocks.isDoubleBlock(board.getSquareAtProgress(PlayerColor.RED, 0)), "Start square");
    }

    @Test
    void finishedPiecesFormNoBlock() {
        int finish = board.getFinishProgress(PlayerColor.RED);
        red0.moveTo(finish);
        red1.moveTo(finish);

        assertFalse(blocks.isDoubleBlock(red0.getSquare(board)));
        assertTrue(blocks.getBlocks().isEmpty());
    }

    // ---- FR-M-07: opponents may neither land on nor pass a block ----

    @Test
    void opponentCannotLandOnABlock() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        Piece mover = greenBefore(index, 3);
        greenHasAnotherFullMove();

        assertFalse(moves.canMove(mover, 3));
        assertEquals(List.of(green1), moves.legalMoves(green, 3));
        assertThrows(IllegalArgumentException.class, () -> moves.apply(mover, 3));
    }

    @Test
    void opponentCannotPassThroughABlock() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        Piece mover = greenBefore(index, 2);
        greenHasAnotherFullMove();

        assertFalse(moves.canMove(mover, 5), "the block is on the third square of the path");
        assertEquals(OptionalInt.of(progressAt(PlayerColor.GREEN, index)),
                blocks.firstBlockOnPath(PlayerColor.GREEN, mover.getProgress(), mover.getProgress() + 5));
    }

    @Test
    void aBlockOnAProtectedSquareStillBlocks() {
        int star = squareOfType(SquareType.PROTECTION);
        redBlockOn(star);
        Piece mover = greenBefore(star, 2);
        greenHasAnotherFullMove();

        assertFalse(moves.canMove(mover, 2));
        assertFalse(moves.canMove(mover, 4));
    }

    @Test
    void ownPiecesMayLandOnAndPassTheirOwnBlock() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        int redProgress = progressAt(PlayerColor.RED, index);
        red2.moveTo(redProgress - 2);

        assertTrue(moves.canMove(red2, 2), "joins the block");
        assertTrue(moves.canMove(red2, 5), "passes the block");
    }

    @Test
    void aBlockOnTheStartSquareKeepsOpponentsInTheCastle() {
        int greenStart = board.getStartIndex(PlayerColor.GREEN);
        redBlockOn(greenStart);

        assertFalse(moves.canMove(green0, 6), "entering would land on the block");
        assertTrue(moves.legalMoves(green, 6).isEmpty());
    }

    @Test
    void firstBlockOnPathAlsoWorksBackward() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        int blocked = progressAt(PlayerColor.GREEN, index);

        assertEquals(OptionalInt.of(blocked),
                blocks.firstBlockOnPath(PlayerColor.GREEN, blocked + 3, blocked - 2));
        assertEquals(OptionalInt.empty(),
                blocks.firstBlockOnPath(PlayerColor.RED, progressAt(PlayerColor.RED, index) + 3, 0),
                "the owner is never blocked by its own block");
        assertEquals(OptionalInt.empty(), blocks.firstBlockOnPath(PlayerColor.GREEN, 5, 5));
    }

    // ---- Ludo Project V2: stop before the block when it is the only possible move ----

    @Test
    void blockedPieceStopsBeforeTheBlockWhenItIsThePlayersOnlyMove() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        Piece mover = greenBefore(index, 2);
        int blocked = progressAt(PlayerColor.GREEN, index);

        assertEquals(List.of(mover), moves.legalMoves(green, 5));
        MoveResult result = moves.apply(mover, 5);

        assertEquals(blocked - 1, result.toProgress(), "one square before the block");
        assertTrue(result.stoppedByBlock());
        assertFalse(result.capturedAny());
    }

    @Test
    void noPartialMoveWhenAnotherPieceCanMakeAFullMove() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        Piece mover = greenBefore(index, 2);
        greenHasAnotherFullMove();

        assertEquals(List.of(green1), moves.legalMoves(green, 5));
        assertFalse(moves.canMove(mover, 5));
    }

    @Test
    void twoBlockedPiecesAreBothOfferedTheStopBeforeMove() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        int blocked = progressAt(PlayerColor.GREEN, index);
        green0.moveTo(blocked - 2);
        green1.moveTo(blocked - 3);

        assertEquals(List.of(green0, green1), moves.legalMoves(green, 5));
        assertEquals(OptionalInt.of(blocked - 1), moves.targetProgress(green0, DiceRoll.regularOnly(5)));
        assertEquals(OptionalInt.of(blocked - 1), moves.targetProgress(green1, DiceRoll.regularOnly(5)));
    }

    @Test
    void pieceRightInFrontOfABlockCannotMoveAtAll() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        greenBefore(index, 1);

        assertTrue(moves.legalMoves(green, 4).isEmpty(), "it would not move a single square");
    }

    @Test
    void fullMoveIsNotMarkedAsStoppedByABlock() {
        red0.moveTo(5);

        assertFalse(moves.apply(red0, 3).stoppedByBlock());
    }

    // ---- FR-M-08: dissolution, and interaction with captures ----

    @Test
    void movingOnePieceAwayDissolvesTheBlock() {
        int index = squareOfType(SquareType.REGULAR);
        Square square = redBlockOn(index);

        moves.apply(red0, 1);

        assertFalse(blocks.isDoubleBlock(square));
        assertTrue(blocks.getBlocks().isEmpty());
    }

    @Test
    void afterTheBlockDissolvesTheRemainingLonePieceCanBeCaptured() {
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        Piece mover = greenBefore(index, 3);
        greenHasAnotherFullMove();
        assertFalse(moves.canMove(mover, 3), "blocked while the block stands");

        moves.apply(red0, 1);                                    // the block dissolves
        MoveResult capture = moves.apply(mover, 3);

        assertEquals(List.of(red1), capture.captured());
        assertTrue(red1.isInCastle());
        assertFalse(red0.isInCastle());
    }

    @Test
    void blockMembersAreNeverCaptured() {
        // Landing is forbidden, and the capture rule needs exactly one opponent piece.
        int index = squareOfType(SquareType.REGULAR);
        redBlockOn(index);
        green0.moveTo(progressAt(PlayerColor.GREEN, index));     // placed there directly

        assertTrue(moves.getCaptureRules().capturablePieces(green0).isEmpty());
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> blocks.isDoubleBlock(null));
        assertThrows(IllegalArgumentException.class, () -> blocks.blocks(board.getRouteSquare(1), null));
        assertThrows(IllegalArgumentException.class, () -> blocks.firstBlockOnPath(null, 1, 3));
        assertThrows(IllegalArgumentException.class, () -> blocks.firstBlockOnPath(PlayerColor.RED, -1, 3));
        assertThrows(IllegalArgumentException.class, () -> new DoubleBlockRules(null, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new DoubleBlock(PlayerColor.RED, board.getRouteSquare(1), List.of(red0)));
    }
}
