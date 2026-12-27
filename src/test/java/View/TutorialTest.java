package View;

import Controller.TutorialController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** "How to play" (bonus): the pictures, the buttons, and that it opens by itself only once. */
class TutorialTest {

    @TempDir
    Path folder;

    @Test
    void everyPictureOfTheTutorialIsInTheGame() {
        for (TutorialView.Slide slide : TutorialView.SLIDES) {
            assertTrue(ThemeImages.get("tutorial/" + slide.image()).isPresent(), slide.image() + " is missing");
            assertFalse(slide.text().isBlank(), slide.title() + " has no explanation");
        }
    }

    @Test
    void nextAndBackMoveBetweenThePicturesAndStopAtTheEnds() {
        TutorialView view = new TutorialView();
        assertEquals(0, view.getSlideIndex());
        assertFalse(view.isBackEnabled(), "no Back on the first picture");

        view.pressNext();
        assertEquals(1, view.getSlideIndex());
        assertTrue(view.isBackEnabled());

        view.showSlide(99);
        assertTrue(view.isLastSlide());
        assertEquals("Let's play!", view.getNextText());
        view.showSlide(-5);
        assertEquals(0, view.getSlideIndex());
        assertEquals("Next", view.getNextText());
    }

    @Test
    void theTutorialOpensByItselfOnlyUntilItIsSkipped() {
        TutorialProgress progress = new TutorialProgress(folder.resolve("settings.properties"));
        TutorialView view = new TutorialView();
        TutorialController controller = new TutorialController(view, progress);
        int[] closed = {0};
        assertTrue(controller.shouldShowAtStart(), "a new copy of the game shows the tutorial");

        controller.open(() -> closed[0]++);
        view.pressSkip();

        assertEquals(1, closed[0], "Skip goes on to the menu");
        assertFalse(controller.shouldShowAtStart(), "the next start opens the menu");
        assertTrue(new TutorialProgress(folder.resolve("settings.properties")).isSeen(), "it is saved");
    }

    @Test
    void letsPlayOnTheLastPictureClosesTheTutorialButNextBeforeItDoesNot() {
        TutorialProgress progress = new TutorialProgress(folder.resolve("settings.properties"));
        TutorialView view = new TutorialView();
        TutorialController controller = new TutorialController(view, progress);
        int[] closed = {0};
        controller.open(() -> closed[0]++);

        for (int i = 0; i < TutorialView.SLIDES.size() - 1; i++) {
            view.pressNext();
        }
        assertEquals(0, closed[0], "reaching the last picture does not close it");
        assertTrue(view.isLastSlide());

        view.pressNext(); // "Let's play!"
        assertEquals(1, closed[0]);
        assertTrue(progress.isSeen());

        controller.open(() -> closed[0]++);
        assertEquals(0, view.getSlideIndex(), "How to Play from the menu starts at the first picture");
    }

    @Test
    void aDamagedSettingsFileShowsTheTutorialAgainAndKeepsOtherSettings() throws Exception {
        Path file = folder.resolve("settings.properties");
        java.nio.file.Files.writeString(file, "theme=forest\ntutorialSeen=\\u12");
        assertFalse(new TutorialProgress(file).isSeen());

        java.nio.file.Files.writeString(file, "theme=forest\n");
        new TutorialProgress(file).markSeen();
        assertTrue(java.nio.file.Files.readString(file).contains("theme=forest"), "the theme is kept");
    }
}
