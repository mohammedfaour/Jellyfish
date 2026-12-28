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

    @Test
    void picturesAreSharpEnoughAndShrinkToTheExactSize() {
        for (TutorialView.Slide slide : TutorialView.SLIDES) {
            java.awt.image.BufferedImage image = ThemeImages.get("tutorial/" + slide.image()).orElseThrow();
            assertTrue(image.getWidth() >= 600 && image.getHeight() >= 600 || image.getWidth() >= 1200,
                    slide.image() + " is too small to stay sharp: " + image.getWidth() + "x" + image.getHeight());
        }
        java.awt.image.BufferedImage big = new java.awt.image.BufferedImage(1171, 800,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.image.BufferedImage small = SharpPicture.shrink(big, 586, 400);
        assertEquals(586, small.getWidth());
        assertEquals(400, small.getHeight());
    }

    @Test
    void inASmallWindowThePictureGetsSmallerButIsStillShown() {
        TutorialView view = new TutorialView();
        for (int[] size : new int[][] {{1200, 820}, {1000, 620}, {660, 420}}) {
            view.setSize(size[0], size[1]);
            view.doLayout();
            layoutAll(view);
            java.awt.Rectangle area = view.getPictureBounds();
            assertTrue(view.getPicture() != null, "the picture is loaded");
            assertTrue(area.width >= 150 && area.height >= 80,
                    "picture area at " + size[0] + "x" + size[1] + " is " + area.width + "x" + area.height);
            assertTrue(area.y + area.height <= size[1], "the picture stays inside the window");
        }
    }

    private static void layoutAll(java.awt.Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof java.awt.Container inner) {
                layoutAll(inner);
            }
        }
    }
}
