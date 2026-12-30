package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.PlayerColor;
import Model.RegularDie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game screen is played with the keyboard, next to the mouse (bonus, FR-UI-13 proposed). */
class PlayingWithKeysTest {

    private static final int SIZE = 700;

    private final GameView view = new GameView();
    private Game game;

    @BeforeEach
    void startAGame() {
        game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.YELLOW)), new RegularDie(new Random(5)), new Random(5));
        view.addRollListener(e -> game.roll());
        view.setPieceClickListener(game::move);
        view.watch(game);
        view.getBoardView().setSize(SIZE, SIZE);
    }

    private static int keyOf(Piece piece) {
        return KeyEvent.VK_1 + piece.getNumber();
    }

    private void rollUntilAPieceMayMove() {
        for (int i = 0; i < 200 && game.getPhase() == Game.Phase.WAITING_FOR_ROLL; i++) {
            Keyboard.type(view, KeyEvent.VK_SPACE);
        }
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
    }

    /** Draws the board like the flat view does, so the pieces have their places. */
    private int[] picture() {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        BoardView flat = view.getBoardView();
        java.awt.Graphics2D g = image.createGraphics();
        g.translate((SIZE - flat.cellSize() * flat.layout.getGridSize()) / 2,
                (SIZE - flat.cellSize() * flat.layout.getGridSize()) / 2);
        flat.paintBoard(g, flat.cellSize(), true);
        g.dispose();
        flat.paintNumbers(image.getGraphics());
        return image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    @Test
    void aGameIsRolledAndMovedWithTheKeysOnly() {
        int moves = 0;
        for (int i = 0; i < 400 && moves < 25 && !game.isOver(); i++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                Keyboard.type(view, KeyEvent.VK_SPACE);
            } else {
                Piece piece = game.getLegalMoves().get(0);
                int before = piece.getProgress();
                Keyboard.type(view, keyOf(piece));
                assertNotEquals(before, piece.getProgress(), "the piece with this number moved");
                moves++;
            }
        }
        assertEquals(25, moves);
    }

    @Test
    void theNumberOfAPieceThatMayNotMoveDoesNothing() {
        rollUntilAPieceMayMove();
        // bring one piece out, then roll until only that piece may move
        Keyboard.type(view, keyOf(game.getLegalMoves().get(0)));
        for (int i = 0; i < 400; i++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                Keyboard.type(view, KeyEvent.VK_SPACE);
            } else if (game.getLegalMoves().size() < 4) {
                break;
            } else {
                Keyboard.type(view, keyOf(game.getLegalMoves().get(0)));
            }
        }
        List<Piece> legal = game.getLegalMoves();
        assertTrue(!legal.isEmpty() && legal.size() < 4, legal.toString());

        for (Piece piece : game.getCurrentPlayer().getPieces()) {
            if (!legal.contains(piece)) {
                int before = piece.getProgress();
                Keyboard.type(view, keyOf(piece));
                assertEquals(before, piece.getProgress());
                assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
            }
        }
    }

    @Test
    void theKeysOfTheOtherStepDoNothing() {
        Keyboard.type(view, KeyEvent.VK_1);
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase(), "no piece moves before the roll");

        rollUntilAPieceMayMove();
        Keyboard.type(view, KeyEvent.VK_SPACE);
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase(), "no second roll before the move");
    }

    @Test
    void theKeysDoNotPlayForTheComputer() {
        view.setComputerPlayers(player -> true);
        view.watch(game);
        Keyboard.type(view, KeyEvent.VK_SPACE);
        assertEquals(Game.Phase.WAITING_FOR_ROLL, game.getPhase());

        while (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.roll();
        }
        Keyboard.type(view, keyOf(game.getLegalMoves().get(0)));
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
        assertFalse(view.getBoardView().areNumbersShown());
    }

    /** "If I play with the mouse, the board looks the same": the numbers are only for the keys. */
    @Test
    void theNumbersAreShownOnlyToAPlayerWhoUsesTheKeys() {
        while (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.roll();                        // the mouse
        }
        assertFalse(view.getBoardView().areNumbersShown());
        int[] withoutNumbers = picture();

        Keyboard.type(view, KeyEvent.VK_SPACE); // too early to roll, but now the keys are used
        assertTrue(view.getBoardView().areNumbersShown());
        int[] withNumbers = picture();
        assertFalse(java.util.Arrays.equals(withoutNumbers, withNumbers));
        for (Piece piece : game.getLegalMoves()) {
            Rectangle badge = KeyBadge.onCorner(view.getBoardView().pieceBounds.get(piece)).getBounds();
            int middle = badge.y + badge.height / 2;
            int changed = 0;
            for (int x = badge.x; x < badge.x + badge.width; x++) {
                changed += withNumbers[middle * SIZE + x] != withoutNumbers[middle * SIZE + x] ? 1 : 0;
            }
            assertTrue(changed > 8, "piece " + (piece.getNumber() + 1) + " has its number: " + changed);
        }

        // a click on a piece: back to the mouse
        Rectangle place = view.getBoardView().pieceBounds.get(game.getLegalMoves().get(0));
        BoardView board = view.getBoardView();
        for (var listener : board.getMouseListeners()) {
            listener.mouseClicked(new MouseEvent(board, MouseEvent.MOUSE_CLICKED, 0, 0,
                    (int) place.getCenterX(), (int) place.getCenterY(), 1, false));
        }
        while (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.roll();
        }
        assertFalse(board.areNumbersShown());
    }

    @Test
    void withTheMouseTheBoardLooksTheSameAsWithoutTheNumbers() {
        while (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
            game.roll();
        }
        int[] before = picture();
        view.getBoardView().setNumbersShown(true);
        view.getBoardView().setNumbersShown(false);
        assertArrayEquals(before, picture());
    }

    /** Or Space would press the button that was clicked last, for example Back to Menu. */
    @Test
    void theMouseGivesTheKeyboardToNoButtonOfTheGameScreen() {
        List<JButton> buttons = new ArrayList<>();
        collect(view.getSidePanel(), buttons);
        assertEquals(6, buttons.size(), "Roll Dice, Hint, Music, Sounds, View, Back to Menu");
        for (JButton button : buttons) {
            assertFalse(button.isRequestFocusEnabled(), button.getText());
            assertTrue(button.isFocusable(), button.getText() + " is still reached with Tab");
        }
    }

    private static void collect(Container container, List<JButton> found) {
        for (Component child : container.getComponents()) {
            if (child instanceof JButton button && !button.getText().isEmpty()) {
                found.add(button);
            } else if (child instanceof Container inside) {
                collect(inside, found);
            }
        }
    }
}
