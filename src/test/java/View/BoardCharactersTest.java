package View;

import Model.Difficulty;
import Model.Game;
import Model.GameConfig;
import Model.PieceCharacter;
import Model.PlayerColor;
import Model.PlayerType;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that the board shows the characters of the players (bonus, FR-T-03 proposed). */
class BoardCharactersTest {

    private static final int SIZE = 600;

    private final BoardView board = new BoardView();

    private BufferedImage draw() {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        board.paint(g);
        g.dispose();
        return image;
    }

    /** @return how many pixels differ on the left (Green, Red) and on the right (Yellow, Blue) */
    private static int[] differences(BufferedImage a, BufferedImage b) {
        int[] counts = new int[2];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    counts[x < SIZE / 2 ? 0 : 1]++;
                }
            }
        }
        return counts;
    }

    @Test
    void onlyThePiecesOfThatColourChangeUntilTheNextGame() {
        board.setSize(SIZE, SIZE);
        board.showGame(new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(PlayerColor.RED, PlayerColor.BLUE), List.of(PlayerType.HUMAN, PlayerType.HUMAN))));
        BufferedImage pawns = draw();

        board.setCharacters(Map.of(PlayerColor.RED, PieceCharacter.CAT, PlayerColor.BLUE, PieceCharacter.PAWN));

        int[] changed = differences(pawns, draw());
        assertTrue(changed[0] > 500, "four cats instead of four pawns: " + changed[0]);
        assertEquals(0, changed[1], "Blue still has pawns");

        board.setCharacters(Map.of());
        assertEquals(0, differences(pawns, draw())[0]);
    }
}
