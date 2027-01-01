package View;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The film of a capture, with a clock of the test (bonus, FR-TT-04 proposed). */
class CaptureCinemaTest {

    private long now = 5_000_000_000L;
    private final CaptureCinema cinema = new CaptureCinema(() -> now);
    private final List<String> events = new ArrayList<>();
    private final CaptureClip clip = CaptureClip.of(CaptureClipTest.join(
            CaptureClipTest.jpeg(Color.RED), CaptureClipTest.jpeg(Color.GREEN))).orElseThrow();

    @BeforeEach
    void size() {
        cinema.setSize(200, 160);
    }

    private void play(CaptureClip what) {
        GlassFlight flight = new GlassFlight(new Point2D.Double(20, 20), new Rectangle(120, 100, 20, 20),
                Color.BLUE, new Random(1), (g, place) -> { });
        cinema.play(what, flight, () -> events.add("clip"), skipped -> events.add(skipped ? "skipped" : "end"));
    }

    private void at(double seconds) {
        now = 5_000_000_000L + Math.round(seconds * 1e9);
        cinema.tick();
    }

    private Color middle() {
        BufferedImage image = new BufferedImage(200, 160, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        cinema.paintComponent(g);
        g.dispose();
        return new Color(image.getRGB(100, 80));
    }

    @Test
    void theFilmGoesDarkShowsTheClipAndEndsByItself() {
        play(clip);
        assertTrue(cinema.isPlaying());
        assertTrue(cinema.isVisible());
        at(0.1);
        assertEquals(List.of(), events);
        at(CaptureCinema.DARKEN + 0.01);
        at(CaptureCinema.DARKEN + 0.02);
        assertEquals(List.of("clip"), events, "the clip begins once");
        assertTrue(middle().getRed() > 240);
        at(CaptureCinema.DARKEN + 0.05);
        assertTrue(middle().getGreen() > 240);
        at(cinema.length() - 0.01);
        assertTrue(cinema.isPlaying());
        at(cinema.length() + 0.01);
        assertFalse(cinema.isPlaying());
        assertFalse(cinema.isVisible());
        assertEquals(List.of("clip", "end"), events);
    }

    @Test
    void withoutAClipOnlyTheGlassFlies() {
        play(null);
        assertEquals(GlassFlight.SECONDS, cinema.length(), 0.0001);
        at(0.5);
        middle();
        at(GlassFlight.SECONDS);
        assertEquals(List.of("end"), events);
    }

    @Test
    void aClickSkipsTheFilmOnce() {
        play(clip);
        at(0.35);
        for (MouseListener listener : cinema.getMouseListeners()) {
            listener.mousePressed(new MouseEvent(cinema, MouseEvent.MOUSE_PRESSED, 0, 0, 5, 5, 1, false));
        }
        assertFalse(cinema.isPlaying());
        cinema.stop();
        at(9);
        assertEquals(List.of("clip", "skipped"), events);
    }

    @Test
    void aKeySkipsTheFilmButNotTheKeyThatStartedItAndIsStillDown() {
        play(clip);
        at(0.1);
        press();
        assertTrue(cinema.isPlaying());
        at(0.5);
        press();
        assertFalse(cinema.isPlaying());
    }

    private void press() {
        KeyEvent key = new KeyEvent(cinema, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_W, 'w');
        for (KeyListener listener : cinema.getKeyListeners()) {
            listener.keyPressed(key);
        }
        assertTrue(key.isConsumed());
    }

    @Test
    void aNewFilmEndsTheOneBefore() {
        play(clip);
        play(clip);
        assertEquals(List.of("skipped"), events);
        assertTrue(cinema.isPlaying());
        cinema.removeNotify();
        assertFalse(cinema.isPlaying(), "the film ends when its screen is closed");
    }

    @Test
    void aSlowComputerSkipsPicturesButNotTheEnd() {
        play(clip);
        at(60);
        assertEquals(List.of("end"), events);
    }
}
