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

    @Test
    void theStoppedDieHasTheColourOfItsDesign() throws Exception {
        SwingUtilities.invokeAndWait(() -> game.roll());
        double[] rest = view.dieRestingPlace();
        double[] top = new double[3];
        for (DiceDesign design : DiceDesign.values()) {
            chosen = design;            // also a design chosen while the die lies there
            BufferedImage picture = at(4);
            // the middle of a 6 has no pip
            view.cameraForTest(WIDTH, HEIGHT).project(rest[0], rest[1], rest[2] + PieceScenes.DIE_HALF, top);
            Color seen = new Color(picture.getRGB((int) top[0], (int) top[1]));

            int limit = design == DiceDesign.MARBLE ? 100 : 30;     // a vein may run through the middle
            assertTrue(difference(seen, design.look().rolling()) <= limit, design + " is " + seen);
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
