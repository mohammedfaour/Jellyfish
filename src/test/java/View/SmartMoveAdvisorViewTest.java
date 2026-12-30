package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.MoveAdvice;
import Model.MoveAdvisor;
import Model.Piece;
import Model.PlayerColor;
import Model.RegularDie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Smart Move Advisor on the game screen (bonus, Exercise 7): the Hint button and the H key,
 * the blue ring on the recommended piece on the flat board and on the 3D table, the message
 * and the tooltip. The hint is asked for as the game controller does.
 */
class SmartMoveAdvisorViewTest {

    private static final int SIZE = 700;

    @TempDir
    Path folder;

    private final GameView view = new GameView();
    private final MoveAdvisor advisor = new MoveAdvisor();
    private Game game;
    private final String themeBefore = ThemeManager.get().current().id();

    @BeforeEach
    void startAGame() {
        game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.YELLOW)), new RegularDie(new Random(5)), new Random(5));
        view.addRollListener(e -> game.roll());
        view.setPieceClickListener(game::move);
        view.addHintListener(e -> advisor.advise(game).ifPresent(a -> view.showHint(a.piece(),
                MoveAdvisor.describe(game, a), MoveAdvisor.details(game, a))));
        view.watch(game);
        view.getBoardView().setThreeD(false);
        view.getBoardView().setSize(SIZE, SIZE);
    }

    @AfterEach
    void takeTheThemeBack() {
        ThemeManager.get().select(themeBefore);
    }

    /** Presses the button of the game screen with this text, as a click does. */
    private void press(String text) {
        java.util.ArrayDeque<java.awt.Component> todo = new java.util.ArrayDeque<>(List.of(view));
        while (!todo.isEmpty()) {
            java.awt.Component c = todo.pop();
            if (c instanceof javax.swing.JButton b && text.equals(b.getText())) {
                b.doClick(0);
                return;
            }
            if (c instanceof java.awt.Container k) {
                todo.addAll(List.of(k.getComponents()));
            }
        }
        throw new AssertionError("no button " + text);
    }

    private void rollUntilAPieceMayMove() {
        for (int i = 0; i < 200 && game.getPhase() == Game.Phase.WAITING_FOR_ROLL; i++) {
            Keyboard.type(view, KeyEvent.VK_SPACE);
        }
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase());
    }

    /** Draws the flat board with its marks, as the screen does. */
    private BufferedImage picture() {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        BoardView flat = view.getBoardView();
        java.awt.Graphics2D g = image.createGraphics();
        g.translate((SIZE - flat.cellSize() * flat.layout.getGridSize()) / 2,
                (SIZE - flat.cellSize() * flat.layout.getGridSize()) / 2);
        flat.paintBoard(g, flat.cellSize(), true);
        g.dispose();
        flat.paintAdvice(image.getGraphics());
        return image;
    }

    /** @return how many pixels in the area have the blue of the hint */
    private static int bluePixels(BufferedImage image, Rectangle area) {
        int count = 0;
        Rectangle r = area.intersection(new Rectangle(0, 0, image.getWidth(), image.getHeight()));
        for (int x = r.x; x < r.x + r.width; x++) {
            for (int y = r.y; y < r.y + r.height; y++) {
                int c = image.getRGB(x, y);
                int red = (c >> 16) & 255, green = (c >> 8) & 255, blue = c & 255;
                if (blue > 200 && red < 90 && green > 130 && green < 210) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    @DisplayName("HV-01 Hint is on only while a person must choose a piece")
    void hintIsOnOnlyWhileAPieceMustBeChosen() {
        assertFalse(view.isHintEnabled(), "before the roll");
        rollUntilAPieceMayMove();
        assertTrue(view.isHintEnabled(), "a piece must be chosen");
        game.move(game.getLegalMoves().get(0));
        assertEquals(game.getPhase() == Game.Phase.WAITING_FOR_MOVE, view.isHintEnabled(), "after the move");

        view.setComputerPlayers(player -> true);
        for (int i = 0; i < 200 && game.getPhase() != Game.Phase.WAITING_FOR_MOVE; i++) {
            game.roll();
        }
        assertFalse(view.isHintEnabled(), "no hints for the computer's turn");
    }

    @Test
    @DisplayName("HV-02 Hint marks the advisor's piece, explains it and lists the points in its tooltip")
    void hintMarksAndExplainsTheMove() {
        rollUntilAPieceMayMove();
        MoveAdvice expected = advisor.advise(game).orElseThrow();
        press("Hint");

        assertSame(expected.piece(), view.getBoardView().getAdvised());
        assertEquals(MoveAdvisor.describe(game, expected), view.getMessageText());
        assertTrue(view.getBoardView().areNumbersShown(), "the hint names the piece by its number");
        assertTrue(view.getHintToolTip().contains("Why this move"), view.getHintToolTip());
        assertTrue(view.getHintToolTip().contains("Total: " + expected.evaluation().total() + " points"),
                view.getHintToolTip());
    }

    @Test
    @DisplayName("HV-03 H asks for the hint too; it does nothing while Hint is off")
    void theKeyHAsksForTheHint() {
        Keyboard.type(view, KeyEvent.VK_H);
        assertNull(view.getBoardView().getAdvised(), "nothing to advise before the roll");
        rollUntilAPieceMayMove();
        Keyboard.type(view, KeyEvent.VK_H);
        assertSame(advisor.advise(game).orElseThrow().piece(), view.getBoardView().getAdvised());
    }

    @Test
    @DisplayName("HV-04 The hint never moves a piece, and the next move takes the mark away")
    void theHintNeverMovesAndGoesAwayWithTheMove() {
        rollUntilAPieceMayMove();
        Piece advised = advisor.advise(game).orElseThrow().piece();
        int before = advised.getProgress();
        press("Hint");
        assertEquals(before, advised.getProgress());
        assertEquals(Game.Phase.WAITING_FOR_MOVE, game.getPhase(), "still the player's choice");

        game.move(game.getLegalMoves().get(game.getLegalMoves().size() - 1));   // the player may choose another
        assertNull(view.getBoardView().getAdvised());
        assertFalse(view.getHintToolTip().contains("Why this move"), "the tooltip is the plain one again");
    }

    @Test
    @DisplayName("HV-05 On the flat board the recommended piece gets a blue ring, in every theme")
    void theFlatBoardDrawsTheRingInEveryTheme() {
        rollUntilAPieceMayMove();
        for (Theme theme : ThemeManager.get().themes()) {
            ThemeManager.get().select(theme.id());
            view.getBoardView().setAdvised(null);
            BufferedImage plain = picture();
            Piece advised = advisor.advise(game).orElseThrow().piece();
            view.getBoardView().setAdvised(advised);
            BufferedImage marked = picture();
            Rectangle around = view.getBoardView().pieceBounds.get(advised);
            assertNotNull(around, "the piece was drawn");
            around = new Rectangle(around.x - around.width / 2, around.y - around.height / 2,
                    around.width * 2, around.height * 2);
            assertTrue(bluePixels(marked, around) > bluePixels(plain, around) + 20,
                    theme.id() + ": the ring is drawn around the piece");
        }
    }

    @Test
    @DisplayName("HV-06 Only a piece that may move can be marked")
    void onlyAPieceThatMayMoveIsMarked() {
        rollUntilAPieceMayMove();
        Piece other = game.getPlayers().get(1).getPieces().get(0);
        view.getBoardView().setAdvised(other);
        assertNull(view.getBoardView().getAdvised());
    }

    @Test
    @DisplayName("HV-07 The longest hint fits the three lines of the message, even with 15-letter names")
    void theLongestHintFitsTheMessageLine() {
        String name = "Abcdefghijklmno";
        for (String hint : List.of(
                "Hint: move piece 4 - it captures " + name + "'s piece. " + name + " could reach it there.",
                "Hint: move piece 4 - it captures " + name + "'s piece and escapes " + name + ".",
                "Hint: move piece 4 - it comes out of the castle. Careful: " + name + " can capture piece 3.",
                "Hint: move piece 4 - it is the only piece that can move. Careful: pieces 1, 2 and 3 are in danger.")) {
            float height = heightOnTheMessageLine(hint);
            float threeLines = heightOnTheMessageLine("One<br>two<br>three");
            assertTrue(height <= threeLines, "more than three lines (" + height + " px, three lines are "
                    + threeLines + " px): " + hint);
        }
    }

    /** @return the height the text takes in the message line: its font, 274 pixels wide */
    private static float heightOnTheMessageLine(String text) {
        JLabel label = new ThemedLabel(" ", ThemedLabel.Role.BODY, 14, true, javax.swing.SwingConstants.LEFT);
        javax.swing.text.View html = BasicHTML.createHTMLView(label, "<html>" + text + "</html>");
        html.setSize(274, 0);
        return html.getPreferredSpan(javax.swing.text.View.Y_AXIS);
    }

    @Test
    @DisplayName("HV-08 On the 3D table the recommended piece gets the blue ring too")
    void theTableDrawsTheRing() throws Exception {
        Board3DView[] table = new Board3DView[1];
        SwingUtilities.invokeAndWait(() -> {
            table[0] = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
            table[0].setSize(800, 600);
            table[0].setClock(1_000_000_000L);
            table[0].showGame(game);
            game.addListener(table[0]);
        });
        assertTrue(table[0].waitUntilReady(120_000), "the table is ready");
        SwingUtilities.invokeAndWait(this::rollUntilAPieceMayMove);
        Piece advised = advisor.advise(game).orElseThrow().piece();
        BufferedImage[] plain = new BufferedImage[1];
        BufferedImage[] marked = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> plain[0] = table[0].picture(800, 600));
        SwingUtilities.invokeAndWait(() -> {
            table[0].setAdvised(advised);
            marked[0] = table[0].picture(800, 600);
        });
        Rectangle drawn = table[0].pieceBounds.get(advised);
        assertNotNull(drawn, "the piece was drawn");
        Rectangle around = new Rectangle(drawn.x - drawn.width, drawn.y, drawn.width * 3, drawn.height * 2);
        assertTrue(bluePixels(marked[0], around) > bluePixels(plain[0], around) + 20, "a blue ring at the piece's foot");
    }
}
