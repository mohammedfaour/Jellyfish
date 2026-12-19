package View;

import Model.ArrowSquare;
import Model.Board;
import Model.DoubleBlock;
import Model.Game;
import Model.HomeSquare;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionEffect;
import Model.QuestionLevel;
import Model.QuestionSquare;
import Model.Square;
import Model.StartSquare;
import Model.SurpriseSquare;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The explanation shown when the mouse rests on a board cell (FR-UI-10, proposed): what
 * the square is and what it does, and for each piece on it whose it is and whether it can
 * move now - and if not, why not (for example: it would pass the finish).
 * <p>
 * The text is worked out from the Model only, so it always matches the rules the game uses.
 * The class has no Swing parts, so it can be tested without a window.
 */
final class BoardHints {

    private final Game game;
    private final Board board;
    private final BoardLayout layout;
    /** Route and home-path squares by the grid cell they are drawn in. */
    private final Map<Point, Square> squares = new HashMap<>();

    BoardHints(Game game, BoardLayout layout) {
        this.game = game;
        this.board = game.getBoard();
        this.layout = layout;
        for (int i = 0; i < board.getRouteLength(); i++) {
            squares.put(layout.routeCell(i), board.getRouteSquare(i));
        }
        for (PlayerColor color : PlayerColor.values()) {
            for (HomeSquare home : board.getHomePath(color)) {
                squares.put(layout.homeCell(color, home.getIndex()), home);
            }
        }
    }

    /**
     * @param cell   the grid cell under the mouse
     * @param pieces the pieces drawn in that cell
     * @return the explanation as HTML, or null if the cell is outside the board
     */
    String describe(Point cell, List<Piece> pieces) {
        int size = layout.getGridSize();
        if (cell.x < 0 || cell.y < 0 || cell.x >= size || cell.y >= size) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        for (Piece piece : pieces) {
            lines.add(describe(piece));
        }
        Square square = squares.get(cell);
        if (square != null) {
            lines.add(describe(square));
            for (DoubleBlock block : game.getDoubleBlocks()) {
                if (block.square() == square) {
                    lines.add("<b>Double Block</b> of " + block.owner().getDisplayName()
                            + ": no other piece can land on or pass this square.");
                }
            }
        } else {
            PlayerColor castle = castleAt(cell);
            if (castle != null) {
                lines.add(describeCastle(castle));
            } else if (inCentre(cell)) {
                lines.add("<b>Finish</b>: a piece that reaches the end of its home path is done.");
            }
        }
        if (lines.isEmpty()) {
            return null;
        }
        return "<html><div style='width:260px'>" + String.join("<br>", lines) + "</div></html>";
    }

    /** @return whose piece it is and what it can do now */
    String describe(Piece piece) {
        String owner = "<b>" + escape(ownerName(piece.getColor())) + "'s " + piece.getColor().getDisplayName()
                + " piece</b>";
        if (piece.isFinished(board)) {
            return owner + " is home. It is done.";
        }
        boolean myTurnToMove = game.getPhase() == Game.Phase.WAITING_FOR_MOVE
                && game.getCurrentPlayer().getColor() == piece.getColor();
        if (myTurnToMove) {
            return owner + " " + whyOrHowItMoves(piece);
        }
        if (piece.isInCastle()) {
            return owner + " waits in its castle. A 6 brings it out.";
        }
        int left = board.getFinishProgress(piece.getColor()) - piece.getProgress();
        return owner + " is " + left + (left == 1 ? " step" : " steps") + " from the finish.";
    }

    /** For a piece of the player who must move now: can it move, and if not, why not. */
    private String whyOrHowItMoves(Piece piece) {
        boolean legal = game.getLegalMoves().contains(piece);
        if (piece.isInCastle()) {
            return legal ? "can come out of the castle now: click it."
                         : "needs a 6 to come out of the castle.";
        }
        int steps = game.stepsFor(piece);
        int left = board.getFinishProgress(piece.getColor()) - piece.getProgress();
        if (legal) {
            return "can move " + steps + (steps == 1 ? " step" : " steps") + " now: click it.";
        }
        if (steps > left) {
            return "cannot move " + steps + " steps: it would pass the finish. It needs exactly "
                    + left + " to get home.";
        }
        return "cannot move: a Double Block is in the way.";
    }

    /** @return what the square is and what it does */
    static String describe(Square square) {
        if (square instanceof StartSquare start) {
            return "<b>Start</b> of " + start.getColor().getDisplayName()
                    + ": pieces come out of the castle here. Safe - no capture here.";
        }
        if (square instanceof ArrowSquare arrow) {
            return "<b>Arrow</b> of " + arrow.getColor().getDisplayName() + ": "
                    + arrow.getColor().getDisplayName() + " pieces turn here into their home path."
                    + " A lone piece here can be captured.";
        }
        if (square instanceof HomeSquare home) {
            return home.isFinish()
                    ? "<b>Finish</b> of " + home.getColor().getDisplayName() + ": the piece is done."
                    : "<b>Home path</b> of " + home.getColor().getDisplayName()
                      + ": only " + home.getColor().getDisplayName() + " pieces come here. Safe.";
        }
        if (square instanceof QuestionSquare question) {
            QuestionLevel level = question.getLevel();
            int steps = QuestionEffect.stepsFor(level);
            String n = steps + (steps == 1 ? " step" : " steps");
            return "<b>" + level.getDisplayName() + " question</b>: land here to answer a question."
                    + " Right answer: " + n + " forward. Wrong answer: " + n + " back.";
        }
        if (square instanceof SurpriseSquare) {
            return "<b>Surprise</b>: land here for a random event - straight home, push an opponent"
                    + " back, back to the castle, 3 steps back, lose a turn, or a special roll. Safe.";
        }
        if (square.isProtected()) {
            return "<b>Protection</b>: a piece here cannot be captured.";
        }
        return "<b>Regular square</b>: a lone piece here is captured when an opponent lands on it.";
    }

    /**
     * @param square a kind of square as the legend shows it, or null for the Double Block
     * @return what that kind of square does, in general (used by the legend)
     */
    static String describeKind(SquareInfo square) {
        if (square == null) {
            return "<b>Double Block</b>: two pieces of one colour on one square."
                    + " No other piece can land on or pass it.";
        }
        switch (square.kind()) {
            case START:
                return "<b>Start</b>: a piece that leaves the castle with a 6 comes here. Safe.";
            case PROTECTION:
                return "<b>Protection</b>: a piece here cannot be captured.";
            case ARROW:
                return "<b>Arrow</b>: pieces of this colour turn here into their home path.";
            case HOME:
                return "\u2302".equals(square.symbol())
                        ? "<b>Finish</b>: the end of the home path. A piece that gets here is done."
                        : "<b>Home path</b>: only pieces of this colour come here. Safe.";
            case QUESTION:
                int steps = QuestionEffect.stepsFor(square.level());
                String n = steps + (steps == 1 ? " step" : " steps");
                return "<b>" + square.level().getDisplayName() + " question</b>: answer a question."
                        + " Right: " + n + " forward. Wrong: " + n + " back.";
            case SURPRISE:
                return "<b>Surprise</b>: a random event happens. Safe.";
            case REGULAR:
            default:
                return "<b>Regular square</b>: a lone piece here can be captured.";
        }
    }

    private String describeCastle(PlayerColor color) {
        long waiting = game.getPlayers().stream()
                .filter(p -> p.getColor() == color)
                .flatMap(p -> p.getPieces().stream())
                .filter(Piece::isInCastle)
                .count();
        boolean played = game.getPlayers().stream().anyMatch(p -> p.getColor() == color);
        if (!played) {
            return "<b>" + color.getDisplayName() + " castle</b>: nobody plays " + color.getDisplayName()
                    + " in this game.";
        }
        return "<b>" + escape(ownerName(color)) + "'s castle</b>: " + waiting
                + (waiting == 1 ? " piece waits" : " pieces wait") + " here. A 6 brings one out.";
    }

    private PlayerColor castleAt(Point cell) {
        for (PlayerColor color : PlayerColor.values()) {
            Point corner = layout.castleCorner(color);
            if (cell.x >= corner.x && cell.x < corner.x + BoardLayout.CASTLE_SIZE
                    && cell.y >= corner.y && cell.y < corner.y + BoardLayout.CASTLE_SIZE) {
                return color;
            }
        }
        return null;
    }

    private boolean inCentre(Point cell) {
        Point corner = layout.centreCorner();
        return cell.x >= corner.x && cell.x < corner.x + 3 && cell.y >= corner.y && cell.y < corner.y + 3;
    }

    private String ownerName(PlayerColor color) {
        for (Player player : game.getPlayers()) {
            if (player.getColor() == color) {
                return player.getName();
            }
        }
        return color.getDisplayName();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
