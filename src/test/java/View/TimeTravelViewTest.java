package View;

import Model.Timeline;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Time Travel screen and its bar (bonus, FR-TT-02 proposed). */
class TimeTravelViewTest {

    private static List<Timeline.Moment> moments(int count) {
        List<Timeline.Moment> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(i % 10 == 0 ? Timeline.Moment.CAPTURE : Timeline.Moment.NONE);
        }
        return list;
    }

    @Test
    void theBarGoesFromTheFirstStepOnTheLeftToTheLastOnTheRight() {
        TimelineBar bar = new TimelineBar();
        bar.setSize(228, 46);              // 200 pixels between the two ends
        bar.show(moments(100), Set.of());
        assertEquals(0, bar.stepAt(0));
        assertEquals(0, bar.stepAt(TimelineBar.SIDE));
        assertEquals(50, bar.stepAt(TimelineBar.SIDE + 100));
        assertEquals(100, bar.stepAt(TimelineBar.SIDE + 200));
        assertEquals(100, bar.stepAt(500));
        assertEquals(TimelineBar.SIDE + 100, bar.xOf(50), 0.001);
    }

    @Test
    void theBarNeverShowsAStepOutsideTheGame() {
        TimelineBar bar = new TimelineBar();
        bar.show(moments(30), Set.of(3));
        bar.setPosition(99);
        assertEquals(30, bar.getPosition());
        bar.setPosition(-3);
        assertEquals(0, bar.getPosition());
        assertEquals(30, bar.stepCount());
    }

    @Test
    void clickingTheBarAsksForThatStep() {
        TimelineBar bar = new TimelineBar();
        bar.setSize(228, 46);
        bar.show(moments(100), Set.of());
        List<Integer> asked = new ArrayList<>();
        bar.setStepListener(asked::add);
        java.awt.event.MouseEvent press = new java.awt.event.MouseEvent(bar, java.awt.event.MouseEvent.MOUSE_PRESSED,
                0, 0, TimelineBar.SIDE + 150, 20, 1, false, java.awt.event.MouseEvent.BUTTON1);
        for (java.awt.event.MouseListener listener : bar.getMouseListeners()) {
            listener.mousePressed(press);
        }
        assertEquals(List.of(75), asked);
    }

    @Test
    void everyKeyMomentHasItsOwnColour() {
        Set<java.awt.Color> colours = new java.util.HashSet<>();
        for (Timeline.Moment moment : Timeline.Moment.values()) {
            if (moment.isKey()) {
                colours.add(TimelineBar.colorOf(moment));
            }
        }
        assertEquals(5, colours.size());
        assertNotEquals(TimelineBar.colorOf(Timeline.Moment.NONE), TimelineBar.colorOf(Timeline.Moment.CAPTURE));
    }

    @Test
    void theArrowKeysAndSpaceUseTheButtonsOfTheScreen() {
        TimeTravelView view = new TimeTravelView();
        List<String> pressed = new ArrayList<>();
        view.addNextListener(e -> pressed.add("next"));
        view.addPreviousListener(e -> pressed.add("previous"));
        view.addPlayListener(e -> pressed.add("play"));
        view.addNextMomentListener(e -> pressed.add("moment"));
        view.addBackListener(e -> pressed.add("back"));
        javax.swing.JFrame frame = null;
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            frame = new javax.swing.JFrame();
            frame.add(view);
            frame.pack();
            frame.setVisible(true);
        }
        try {
            for (int key : new int[] {KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_SPACE,
                    KeyEvent.VK_PAGE_DOWN, KeyEvent.VK_ESCAPE}) {
                javax.swing.Action action = view.getActionMap().get(view.getInputMap(
                        javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).get(javax.swing.KeyStroke.getKeyStroke(key, 0)));
                action.actionPerformed(new java.awt.event.ActionEvent(view, 0, "key"));
            }
        } finally {
            if (frame != null) {
                frame.dispose();
            }
        }
        if (frame != null) {
            assertEquals(List.of("next", "previous", "play", "moment", "back"), pressed);
        } else {
            assertTrue(pressed.isEmpty(), "keys only work while the screen is shown");
        }
    }

    @Test
    void theStoryIsShownAsPlainTextEvenWithSpecialCharacters() {
        TimeTravelView view = new TimeTravelView();
        view.showTimeline("Dana won", moments(5), Set.of(), java.util.Map.of());
        Model.GameConfig config = new Model.GameConfig(Model.Difficulty.EASY, List.of("<Dana>", "Omar"),
                List.of(Model.PlayerColor.RED, Model.PlayerColor.BLUE));
        Model.Game game = new Model.Game(config, Model.DiceFactory.forDifficulty(Model.Difficulty.EASY)
                .createDice(new java.util.Random(1)), new java.util.Random(1));
        view.showStep(game, 2, 5, "<Dana>", Model.PlayerColor.RED, "<Dana> rolled 6 & smiled.",
                Timeline.Moment.NONE);
        assertEquals("<Dana> rolled 6 & smiled.", view.getStoryText());
        assertEquals(2, view.getShownStep());
        assertEquals("Dana won", view.getSubtitle());
        assertEquals(null, view.getWhatIfButtonText());
    }

    /** A screen that shows a game where Blue's piece 1 was just captured on square 7. */
    private static Model.Game showCapture(TimeTravelView view) {
        Model.GameConfig config = new Model.GameConfig(Model.Difficulty.EASY, List.of("Dana", "Omar"),
                List.of(Model.PlayerColor.RED, Model.PlayerColor.BLUE));
        Model.Game game = new Model.Game(config, Model.DiceFactory.forDifficulty(Model.Difficulty.EASY)
                .createDice(new java.util.Random(1)), new java.util.Random(1));
        view.showTimeline("Dana won", moments(5), Set.of(), java.util.Map.of());
        view.showStep(game, 1, 5, "Dana", Model.PlayerColor.RED, "A capture.", Timeline.Moment.CAPTURE);
        view.setSize(1000, 700);
        view.doLayout();
        return game;
    }

    private static final Model.Capture CAPTURE =
            new Model.Capture(Model.PlayerColor.RED, Model.PlayerColor.BLUE, 0, 7);

    @Test
    void theFilmCoversTheWholeScreenAndTakesNoRoom() {
        CaptureCinema cinema = new CaptureCinema(() -> 0);
        TimeTravelView view = new TimeTravelView(cinema);
        Model.Game game = showCapture(view);
        java.awt.Rectangle before = view.boardView().getBounds();
        view.playCapture(CAPTURE, CAPTURE.victimIn(game).orElseThrow());
        view.doLayout();
        assertTrue(view.isCapturePlaying());
        assertEquals(new java.awt.Rectangle(0, 0, 1000, 700), cinema.getBounds());
        assertEquals(before, view.boardView().getBounds());
        assertEquals(0, view.getComponentZOrder(cinema));
    }

    @Test
    void theCapturedPieceIsGlassDuringTheFilmAndComesBackAfterIt() {
        long[] now = {0};
        CaptureCinema cinema = new CaptureCinema(() -> now[0]);
        TimeTravelView view = new TimeTravelView(cinema);
        Model.Game game = showCapture(view);
        Model.Piece victim = CAPTURE.victimIn(game).orElseThrow();
        view.playCapture(CAPTURE, victim);
        assertTrue(view.boardView().pieces.contains(victim), "still there while the screen goes dark");
        now[0] = 400_000_000L;
        cinema.tick();
        assertEquals(7, view.boardView().pieces.size());
        assertTrue(!view.boardView().pieces.contains(victim));
        now[0] = 60_000_000_000L;
        cinema.tick();
        assertEquals(8, view.boardView().pieces.size());
        assertTrue(!view.isCapturePlaying());
    }

    @Test
    void anotherStepOrAnotherWindowSizeEndsTheFilm() {
        TimeTravelView view = new TimeTravelView(new CaptureCinema(() -> 0));
        Model.Game game = showCapture(view);
        Model.Piece victim = CAPTURE.victimIn(game).orElseThrow();
        view.playCapture(CAPTURE, victim);
        view.setSize(900, 650);
        view.doLayout();
        assertTrue(!view.isCapturePlaying());
        view.playCapture(CAPTURE, victim);
        showCapture(view);
        assertTrue(!view.isCapturePlaying());
        assertEquals(8, view.boardView().pieces.size());
    }
}
