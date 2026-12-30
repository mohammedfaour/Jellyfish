package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.Piece;
import Model.PieceCharacter;
import Model.PlayerColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the 3D table shows the characters of the players (bonus, FR-T-03 proposed). */
class Board3DCharactersTest {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    @TempDir
    Path folder;

    private Board3DView view;
    private Game game;

    private void setTheTable(Map<PlayerColor, PieceCharacter> characters) throws Exception {
        GameConfig cfg = new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE));
        game = new Game(cfg, new Model.RegularDie(new Random(7)), new Random(7));
        SwingUtilities.invokeAndWait(() -> {
            view = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
            view.setSize(WIDTH, HEIGHT);
            view.setClock(1_000_000_000L);
            view.setCharacters(characters);
            view.showGame(game);
            game.addListener(view);
        });
        assertTrue(view.waitUntilReady(120_000));
    }

    private BufferedImage draw() throws Exception {
        BufferedImage[] image = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> image[0] = view.picture(WIDTH, HEIGHT));
        return image[0];
    }

    /** Draws a frame once the pieces' pictures, which are made in the background, are there. */
    private BufferedImage drawReady() throws Exception {
        for (int tries = 0; tries < 600; tries++) {
            draw();
            boolean[] ready = new boolean[1];
            SwingUtilities.invokeAndWait(() -> ready[0] = view.piecesReady());
            if (ready[0]) {
                return draw();
            }
            Thread.sleep(50);
        }
        throw new AssertionError("the pieces' pictures are not drawn after 30 seconds");
    }

    private int differencesAround(Piece piece, BufferedImage a, BufferedImage b) {
        double[] place = view.shownPlaces().get(piece);
        double[] body = new double[3];
        view.cameraForTest(WIDTH, HEIGHT).project(place[0], place[1], 0.08, body);
        return differences(a, b, (int) body[0] - 10, (int) body[1] - 15, 20, 30);
    }

    private static int differences(BufferedImage a, BufferedImage b) {
        return differences(a, b, 0, 0, WIDTH, HEIGHT);
    }

    private static int differences(BufferedImage a, BufferedImage b, int left, int top, int width, int height) {
        int count = 0;
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    count++;
                }
            }
        }
        return count;
    }

    private void characters(Map<PlayerColor, PieceCharacter> characters) throws Exception {
        SwingUtilities.invokeAndWait(() -> view.setCharacters(characters));
    }

    @Test
    void onlyThePiecesOfThatColourChange() throws Exception {
        setTheTable(Map.of());
        BufferedImage pawns = drawReady();

        characters(Map.of(PlayerColor.RED, PieceCharacter.CAT, PlayerColor.BLUE, PieceCharacter.PAWN));
        BufferedImage cats = drawReady();

        for (Piece piece : view.shownPlaces().keySet()) {
            int changed = differencesAround(piece, pawns, cats);
            if (piece.getColor() == PlayerColor.RED) {
                assertTrue(changed > 100, "a cat instead of a pawn: " + changed);
            } else {
                assertEquals(0, changed, "Blue still has pawns");
            }
        }

        characters(Map.of());
        assertEquals(0, differences(pawns, drawReady()), "the next game can have pawns again");
    }

    /** Two players with robots, one robot at home and the animation over. */
    private Piece robotAtHome() throws Exception {
        setTheTable(Map.of(PlayerColor.RED, PieceCharacter.ROBOT, PlayerColor.BLUE, PieceCharacter.ROBOT));
        SwingUtilities.invokeAndWait(() -> {
            view.setThreeD(false);
            playUntilSomebodyIsHome();
            view.setThreeD(true);
        });
        for (long now = 1_000_000_000L; now < 6_000_000_000L; now += 50_000_000L) {
            long clock = now;
            SwingUtilities.invokeAndWait(() -> {
                view.setClock(clock);
                view.advance(clock);
            });
        }
        return game.getPlayers().stream().flatMap(p -> p.getPieces().stream())
                .filter(p -> !p.isInCastle()
                        && p.getProgress() == game.getBoard().getFinishProgress(p.getColor())).findFirst().orElseThrow();
    }

    @Test
    void aCharacterThatIsHomeKeepsItsHeadAndGetsAStar() throws Exception {
        Piece home = robotAtHome();
        BufferedImage frame = drawReady();

        assertTrue(goldOver(frame, home).count() > 15, "a gold star on the robot: " + goldOver(frame, home));
        Piece away = game.getPlayers().stream().flatMap(p -> p.getPieces().stream())
                .filter(Piece::isInCastle).findFirst().orElseThrow();
        assertEquals(0, goldOver(frame, away).count(), "no star on a robot in its castle");
    }

    /** Just after the window grows, the body and the star can come from pictures of two sizes. */
    @Test
    void theStarStaysOnTheHeadWhileSharperPicturesAreMade() throws Exception {
        Piece home = robotAtHome();
        drawReady();
        BufferedImage[] big = new BufferedImage[2];

        SwingUtilities.invokeAndWait(() -> big[0] = view.picture(2 * WIDTH, 2 * HEIGHT));
        double first = goldOver(big[0], home).height();
        for (int tries = 0; tries < 600 && !view.piecesReady(); tries++) {
            Thread.sleep(50);
        }
        SwingUtilities.invokeAndWait(() -> big[1] = view.picture(2 * WIDTH, 2 * HEIGHT));

        assertEquals(goldOver(big[1], home).height(), first, 2, "the star's place in the first and in a later frame");
    }

    /** How many gold pixels there are, and how high up they are in the picture (their middle). */
    private record Gold(int count, double height) {
    }

    /** Looks for gold where the head of this piece is and just above it. */
    private Gold goldOver(BufferedImage frame, Piece piece) {
        int reach = 9 * frame.getWidth() / WIDTH;
        double[] place = view.shownPlaces().get(piece);
        double[] top = new double[3];
        view.cameraForTest(frame.getWidth(), frame.getHeight()).project(place[0], place[1], 0.22, top);
        int count = 0;
        double sum = 0;
        for (int y = (int) top[1] - reach; y <= top[1] + 2 * reach; y++) {
            for (int x = (int) top[0] - reach; x <= top[0] + reach; x++) {
                Color pixel = new Color(frame.getRGB(x, y));
                float[] hsb = Color.RGBtoHSB(pixel.getRed(), pixel.getGreen(), pixel.getBlue(), null);
                if (hsb[0] > 0.08 && hsb[0] < 0.16 && hsb[1] > 0.6 && hsb[2] > 0.6) {
                    count++;
                    sum += y;
                }
            }
        }
        return new Gold(count, sum / count);
    }

    private void playUntilSomebodyIsHome() {
        for (int step = 0; step < 100_000 && !game.isOver(); step++) {
            if (game.getPlayers().stream().anyMatch(p -> p.getFinishedPieceCount(game.getBoard()) > 0)) {
                return;
            }
            if (game.getPhase() == Game.Phase.WAITING_FOR_ROLL) {
                game.roll();
            } else if (game.getPhase() == Game.Phase.WAITING_FOR_ANSWER) {
                game.answerQuestion(0);
            } else if (game.getPhase() == Game.Phase.WAITING_FOR_SURPRISE_TARGET) {
                game.chooseSurpriseTarget(game.getSurpriseTargets().get(0));
            } else {
                game.move(game.getLegalMoves().get(0));
            }
        }
    }
}
