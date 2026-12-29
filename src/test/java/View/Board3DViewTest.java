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
    void whenTheCameraIsSetToStayStillItDoesNotTurn() throws Exception {
        start(3);
        SwingUtilities.invokeAndWait(() -> view.setCameraFollows(false));
        SwingUtilities.invokeAndWait(() -> game.roll());          // 3: Red cannot move, Yellow's turn
        runFor(2_000_000_000L, 4);
        assertEquals(0.0, view.cameraTheta(), 1e-9, "no turn to Yellow");
        assertTrue(Files.readString(folder.resolve("settings.properties")).contains("board3d.camera.follow=false"),
                "the choice is remembered");
        Board3DView again = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
        assertFalse(again.isCameraFollowing());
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

    @Test
    void theDiceStopInFrontOfThePlayerOnEveryScreenShape() throws Exception {
        start(6, 6, 6, 6, 6);
        for (int[] size : new int[][] {{800, 600}, {1280, 720}, {1000, 1000}, {1920, 800}, {700, 900}}) {
            SwingUtilities.invokeAndWait(() -> game.roll());
            double[] rest = view.dieRestingPlace();
            assertNotNull(rest);
            View.board3d.Camera3D cam = view.cameraForTest(size[0], size[1]);
            double[] p = new double[3];
            cam.project(rest[0], rest[1], rest[2], p);
            assertTrue(p[0] > 0 && p[0] < size[0] && p[1] > 0 && p[1] < size[1],
                    "the die is on a " + size[0] + "x" + size[1] + " screen at " + (int) p[0] + "," + (int) p[1]);
            if (game.getPhase() == Game.Phase.WAITING_FOR_MOVE) {
                SwingUtilities.invokeAndWait(() -> game.move(game.getLegalMoves().get(0)));
            }
        }
    }

    @Test
    void onAScaledScreenTheTableIsDrawnWithItsRealPixels() throws Exception {
        start();
        BufferedImage img = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> {
            java.awt.Graphics2D g = img.createGraphics();
            g.scale(1.5, 1.5);          // a screen set to 150%
            view.renderFrame(g, 800, 600, view.preparedForTest());
            g.dispose();
        });
        assertEquals(new java.awt.Dimension(1200, 900), view.backgroundSize(), "1.5 x 800 by 1.5 x 600");
    }

    @Test
    void theControlsRollAndOpenTheSettings() throws Exception {
        start(6);
        int[] rolls = {0};
        boolean[] flat = {false};
        view.hud.setSource(new Hud3D.Source() {
            @Override
            public String message() {
                return "<html>Roll the dice</html>";
            }

            @Override
            public String time() {
                return "00:10";
            }

            @Override
            public boolean canRoll() {
                return true;
            }

            @Override
            public boolean isComputer(Model.Player player) {
                return false;
            }

            @Override
            public void roll() {
                rolls[0]++;
            }

            @Override
            public void backToMenu() {
            }

            @Override
            public void flatBoard() {
                flat[0] = true;
            }
        });
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> view.paintHud(img.createGraphics(), 1280, 720));
        java.awt.Rectangle roll = view.hud.where("roll");
        assertNotNull(roll, "the Roll button is drawn");
        assertTrue(view.overlayClick((int) roll.getCenterX(), (int) roll.getCenterY()));
        assertEquals(1, rolls[0]);
        java.awt.Rectangle gear = view.hud.where("settings");
        view.overlayClick((int) gear.getCenterX(), (int) gear.getCenterY());
        SwingUtilities.invokeAndWait(() -> view.paintHud(img.createGraphics(), 1280, 720));
        java.awt.Rectangle toFlat = view.hud.where("flat");
        assertNotNull(toFlat, "the settings show 'View: flat board'");
        view.overlayClick((int) toFlat.getCenterX(), (int) toFlat.getCenterY());
        assertTrue(flat[0]);
        assertEquals("Roll the dice", Hud3D.plain("<html>Roll the dice</html>"));
    }

    @Test
    void theStatisticsCountTheQuestions() throws Exception {
        start();
        Piece piece = game.getPlayers().get(0).getPieces().get(0);
        Model.QuestionEffectResult right = new Model.QuestionEffectResult(piece, Model.QuestionLevel.EASY, true, 0, 1,
                List.of(), false, Model.QuestionEffectResult.Limit.NONE);
        Model.QuestionEffectResult wrong = new Model.QuestionEffectResult(piece, Model.QuestionLevel.HARD, false, 1, 0,
                List.of(), false, Model.QuestionEffectResult.Limit.NONE);
        view.questionEffectApplied(game, right);
        view.questionEffectApplied(game, wrong);
        int[] q = view.questionsOf(PlayerColor.RED);
        assertEquals(1, q[0], "right");
        assertEquals(2, q[1], "asked");
    }

    @Test
    void theFinishedPieceWearsTheThemesHat() {
        assertEquals(View.board3d.PieceScenes.TURBAN, Board3DView.hatFor("wood"));
        assertEquals(View.board3d.PieceScenes.KASA, Board3DView.hatFor("forest"));
        assertEquals(View.board3d.PieceScenes.SUN_HAT, Board3DView.hatFor("beach"));
    }

    /** Plays on (first legal move each time) until the test says stop. */
    private void playUntil(java.util.function.BooleanSupplier stop) {
        for (int step = 0; step < 100_000 && !stop.getAsBoolean() && !game.isOver(); step++) {
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            } else if (game.getPhase() == Game.Phase.WAITING_FOR_ANSWER) {
                game.answerQuestion(0);
            } else if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
                game.chooseSurpriseTarget(game.getSurpriseTargets().get(0));
            } else if (!game.getLegalMoves().isEmpty()) {
                game.move(game.getLegalMoves().get(0));
            } else {
                break;
            }
        }
    }

    /** Lets the animation run on for up to this many seconds, or until the test says stop. */
    private void runFor(double seconds, java.util.function.BooleanSupplier stop) throws Exception {
        long[] now = {testClock};
        for (double t = 0; t < seconds && !stop.getAsBoolean(); t += 0.05) {
            now[0] += 50_000_000L;
            SwingUtilities.invokeAndWait(() -> {
                view.setClock(now[0]);
                view.advance(now[0]);
            });
        }
        testClock = now[0];
    }

    private long testClock = 2_000_000_000L;

    /** A game of two or three players with a fair die, on the 3D table. */
    private void startFair(String... names) throws Exception {
        List<PlayerColor> colours = List.of(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW).subList(0, names.length);
        GameConfig cfg = new GameConfig(Difficulty.EASY, List.of(names), colours);
        game = new Game(cfg, new Model.RegularDie(new java.util.Random(7)), new java.util.Random(7));
        SwingUtilities.invokeAndWait(() -> {
            view = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
            view.setSize(800, 600);
            view.setClock(1_000_000_000L);
            view.showGame(game);
            game.addListener(view);
        });
        assertTrue(view.waitUntilReady(120_000));
    }

    @Test
    void aPlayerWhoBringsAllPiecesHomeIsCelebratedAndGetsAPlace() throws Exception {
        startFair("A", "B", "C");
        SwingUtilities.invokeAndWait(() -> playUntil(() -> !game.getRanking().getFinishOrder().isEmpty()));
        Model.Player first = game.getRanking().getFinishOrder().get(0);
        runFor(300, () -> view.celebrationForTest() != null);

        Celebration party = view.celebrationForTest();
        assertNotNull(party, "fireworks for the player who finished");
        assertFalse(party.isWin());
        assertEquals(first.getName(), party.name());
        assertEquals(1, party.place());
        BufferedImage[] img = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            img[0] = view.picture(800, 600);
            java.awt.Graphics2D g = img[0].createGraphics();
            view.paintCelebration(g, 800, 600);     // draws without an error
            g.dispose();
        });
        runFor(Celebration.PLAYER_SECONDS + 1, () -> false);
        assertEquals(null, view.celebrationForTest(), "it ends by itself");
    }

    @Test
    void theWinnerIsCelebratedBeforeTheResultsOpen() throws Exception {
        startFair("A", "B");
        SwingUtilities.invokeAndWait(() -> playUntil(() -> false));
        assertTrue(game.isOver());
        boolean[] opened = new boolean[1];
        SwingUtilities.invokeAndWait(() -> view.celebrateWin(() -> opened[0] = true));
        runFor(300, () -> view.celebrationForTest() != null);
        assertNotNull(view.celebrationForTest());
        assertTrue(view.celebrationForTest().isWin());
        assertEquals(game.getRanking().getFirstPlace().getName(), view.celebrationForTest().name());
        assertFalse(opened[0], "the results wait for the celebration");
        runFor(Celebration.WIN_SECONDS + 1, () -> opened[0]);
        assertTrue(opened[0], "then the results open");
    }

    @Test
    void onTheFlatBoardTheResultsOpenAtOnce() throws Exception {
        startFair("A", "B");
        SwingUtilities.invokeAndWait(() -> {
            view.setThreeD(false);
            playUntil(() -> false);
        });
        boolean[] opened = new boolean[1];
        SwingUtilities.invokeAndWait(() -> view.celebrateWin(() -> opened[0] = true));
        assertTrue(opened[0]);
    }
}
