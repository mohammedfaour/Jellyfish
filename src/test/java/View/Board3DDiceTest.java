package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.PlayerColor;
import View.board3d.DieLook;
import View.board3d.PieceScenes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the die on the 3D table has the chosen design (bonus, FR-UI-12 proposed). */
class Board3DDiceTest {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final long START = 1_000_000_000L;

    @TempDir
    Path folder;

    private Board3DView view;
    private Game game;
    private DiceDesign chosen = DiceDesign.CLASSIC;

    /** Red rolls a 6: it is still Red's turn, so the camera does not move. */
    @BeforeEach
    void setTheTable() throws Exception {
        game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE)), new Board3DViewTest.FixedDie(6), new Random(7));
        SwingUtilities.invokeAndWait(() -> {
            view = new Board3DView(ThemeManager.get(), folder.resolve("settings.properties"));
            view.setDice(() -> chosen);
            view.setSize(WIDTH, HEIGHT);
            view.setClock(START);
            view.showGame(game);
            game.addListener(view);
        });
        assertTrue(view.waitUntilReady(120_000));
    }

    private BufferedImage at(double seconds) throws Exception {
        BufferedImage[] image = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            view.setClock(START + (long) (seconds * 1e9));
            image[0] = view.picture(WIDTH, HEIGHT);
        });
        return image[0];
    }

    /** The biggest difference between two colours in red, green or blue. */
    private static int difference(Color a, Color b) {
        return Math.max(Math.abs(a.getRed() - b.getRed()),
                Math.max(Math.abs(a.getGreen() - b.getGreen()), Math.abs(a.getBlue() - b.getBlue())));
    }

    /**
     * The colour of the top of the die that stopped here. A throw can turn the die any way, so one
     * place may be a pip or its edge; the middle value of the whole top is always the body.
     */
    private Color topOfTheDie(BufferedImage picture, double[] rest) {
        List<List<Integer>> seen = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        double radius = PieceScenes.DIE_HALF * 0.8;
        double[] place = new double[3];
        for (double x = -radius; x <= radius; x += radius / 12) {
            for (double y = -radius; y <= radius; y += radius / 12) {
                if (x * x + y * y > radius * radius) {
                    continue;
                }
                view.cameraForTest(WIDTH, HEIGHT).project(rest[0] + x, rest[1] + y,
                        rest[2] + PieceScenes.DIE_HALF, place);
                int rgb = picture.getRGB((int) Math.round(place[0]), (int) Math.round(place[1]));
                for (int i = 0; i < 3; i++) {
                    seen.get(i).add(rgb >> (16 - 8 * i) & 255);
                }
            }
        }
        seen.forEach(values -> values.sort(null));
        int middle = seen.get(0).size() / 2;
        return new Color(seen.get(0).get(middle), seen.get(1).get(middle), seen.get(2).get(middle));
    }

    @Test
    void theStoppedDieHasTheColourOfItsDesign() throws Exception {
        SwingUtilities.invokeAndWait(() -> game.roll());
        double[] rest = view.dieRestingPlace();
        for (DiceDesign design : DiceDesign.values()) {
            chosen = design;            // also a design chosen while the die lies there
            Color seen = topOfTheDie(at(4), rest);

            assertTrue(difference(seen, design.look().rolling()) <= 45, design + " is " + seen);
        }
    }

    /** The pixels that the die changed and that have its colour, in light or in shadow. */
    private static int coloured(BufferedImage before, BufferedImage after, DieLook look) {
        int found = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                Color was = new Color(before.getRGB(x, y)), is = new Color(after.getRGB(x, y));
                double light = is.getRed() / (double) look.rolling().getRed();
                if (difference(was, is) > 30 && light > 0.4 && light <= 1.02
                        && Math.abs(is.getGreen() - light * look.rolling().getGreen()) < 5
                        && Math.abs(is.getBlue() - light * look.rolling().getBlue()) < 5) {
                    found++;
                }
            }
        }
        return found;
    }

    @Test
    void theDieHasItsColourWhileItRolls() throws Exception {
        BufferedImage before = at(0);
        SwingUtilities.invokeAndWait(() -> game.roll());
        double now = 1.1;               // the die is over the tray but still turns
        chosen = DiceDesign.CLASSIC;
        int withClassic = coloured(before, at(now), DieLook.RUBY);
        chosen = DiceDesign.RUBY;
        int withRuby = coloured(before, at(now), DieLook.RUBY);

        assertEquals(0, withClassic / 20, "hardly any red without a red die: " + withClassic);
        assertTrue(withRuby > 200, "a red die rolls: " + withRuby + " pixels");
    }
}
