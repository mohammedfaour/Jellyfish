package View;

import Model.Dice;
import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The 3D table (bonus): it is drawn, it turns to the player, pieces hop, the choice is kept. */
class Board3DViewTest {

    @TempDir
    Path folder;

    /** A die that rolls the numbers it is given. */
    static final class FixedDie implements Dice {
        final ArrayDeque<Integer> values = new ArrayDeque<>();
        int last;

        FixedDie(Integer... v) {
            values.addAll(List.of(v));
        }

        @Override
        public int roll() {
            last = values.isEmpty() ? 1 : values.poll();
            return last;
        }

        @Override
        public int getMinValue() {
            return 1;
        }

        @Override
        public int getMaxValue() {
            return 6;
        }

        @Override
        public int getLastValue() {
            return last;
        }

        @Override
        public String getName() {
            return "Regular";
        }
    }

    private Board3DView view;
    private Game game;

    private void start(Integer... rolls) throws Exception {
        GameConfig cfg = new GameConfig(Difficulty.EASY, List.of("A", "B"), List.of(PlayerColor.RED, PlayerColor.YELLOW));
        game = new Game(cfg, new FixedDie(rolls), new java.util.Random(1));
        SwingUtilities.invokeAndWait(() -> {
            view = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
            view.setSize(800, 600);
            view.setClock(1_000_000_000L);
            view.showGame(game);
            game.addListener(view);
        });
        assertTrue(view.waitUntilReady(120_000), "the table is ready");
    }

    private void runFor(long fromNanos, double seconds) throws Exception {
        for (long t = fromNanos; t <= fromNanos + (long) (seconds * 1e9); t += 16_000_000L) {
            long now = t;
            SwingUtilities.invokeAndWait(() -> {
                view.setClock(now);
                view.advance(now);
            });
        }
    }

    @Test
    void theTableIsDrawnWithTheBoardInTheMiddle() throws Exception {
        start();
        BufferedImage[] img = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> img[0] = view.picture(800, 600));
        int centre = img[0].getRGB(400, 300) & 0xffffff;
        int corner = img[0].getRGB(2, 2) & 0xffffff;
        int brightCentre = ((centre >> 16) & 255) + ((centre >> 8) & 255) + (centre & 255);
        int brightCorner = ((corner >> 16) & 255) + ((corner >> 8) & 255) + (corner & 255);
        assertTrue(brightCentre > 150, "the lit board is in the middle");
        assertTrue(brightCorner < brightCentre, "the room around is darker");
    }

    @Test
    void theCameraTurnsToTheNextPlayerAfterTheMove() throws Exception {
        start(6, 3, 2);
        assertEquals(0.0, view.cameraTheta(), 1e-9, "Red plays first: Red's side");
        SwingUtilities.invokeAndWait(() -> game.roll());          // 6: Red leaves the castle
        SwingUtilities.invokeAndWait(() -> game.move(game.getLegalMoves().get(0)));
        SwingUtilities.invokeAndWait(() -> game.roll());          // after a 6 Red rolls again: 3
        SwingUtilities.invokeAndWait(() -> game.move(game.getLegalMoves().get(0)));
        assertEquals(PlayerColor.YELLOW, game.getCurrentPlayer().getColor());
        runFor(2_000_000_000L, 6);
        assertEquals(180.0, view.cameraTheta(), 1e-6, "now the camera is on Yellow's side");
    }

    @Test
    void theCameraStaysWhenTheNextPlayerIsTheComputer() throws Exception {
        start(3);
        view.setFollowedPlayers(p -> p.getColor() == PlayerColor.RED);
        SwingUtilities.invokeAndWait(() -> game.roll());          // 3: Red cannot move, Yellow's turn
        runFor(2_000_000_000L, 4);
        assertEquals(0.0, view.cameraTheta(), 1e-9);
    }

    @Test
    void aPieceHopsToItsNewSquare() throws Exception {
        start(6);
        SwingUtilities.invokeAndWait(() -> game.roll());
        Piece piece = game.getLegalMoves().get(0);
        double[] before = view.shownPlaces().get(piece);
        SwingUtilities.invokeAndWait(() -> game.move(piece));
        runFor(2_000_000_000L, 0.25);
        double[] middle = view.shownPlaces().get(piece);
        assertTrue(middle[2] > 0, "it is in the air");
        runFor(2_300_000_000L, 2);
        Map<Piece, double[]> after = view.shownPlaces();
        assertTrue(Math.hypot(after.get(piece)[0] - before[0], after.get(piece)[1] - before[1]) > 0.1, "it moved");
        assertEquals(0.0, after.get(piece)[2], 1e-9, "it stands on the board again");
    }

    @Test
    void aHighlightedPieceCanBeClicked() throws Exception {
        start(6);
        SwingUtilities.invokeAndWait(() -> game.roll());
        SwingUtilities.invokeAndWait(() -> view.picture(800, 600));
        Piece piece = game.getLegalMoves().get(0);
        java.awt.Rectangle r = view.pieceBounds.get(piece);
        assertNotNull(r, "the piece was drawn");
        assertEquals(piece, view.highlightedPieceAt((int) r.getCenterX(), (int) r.getCenterY()));
    }

    @Test
    void theChoiceOfTheFlatBoardIsKept() throws Exception {
        start();
        assertTrue(view.isThreeD(), "3D is the first choice");
        view.setThreeD(false);
        assertTrue(Files.readString(folder.resolve("settings.properties")).contains(Board3DView.SETTING + "=false"));
        Board3DView again = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
        assertFalse(again.isThreeD());
    }
}
