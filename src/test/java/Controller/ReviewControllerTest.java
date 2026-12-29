package Controller;

import Model.Mistake;
import Model.MistakeFile;
import Model.Question;
import Model.QuestionLevel;
import View.ReviewView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for "Review Your Mistakes" with a real file (bonus, FR-Q-10 proposed). C is always right. */
class ReviewControllerTest {

    @TempDir
    Path folder;

    private final ReviewView view = new ReviewView();
    private final List<Boolean> sounds = new ArrayList<>();
    private MistakeFile file;
    private ReviewController controller;

    @BeforeEach
    void createController() {
        file = new MistakeFile(folder.resolve(MistakeFile.FILE_NAME));
        controller = new ReviewController(view, file, sounds::add);
    }

    private void save(String player, String question) throws IOException {
        file.add(new Mistake(player, new Question(question, List.of("one", "two", "three", "four"), 2,
                QuestionLevel.EASY, "Because."), 0));
    }

    private void open() {
        controller.open(() -> { });
    }

    @Test
    void theNewestMistakeAndItsPlayerComeFirst() throws IOException {
        save("Dana", "Q1");
        save("Omar", "Q2");
        save("dana", "Q3");

        open();

        assertEquals(List.of("dana", "Omar"), view.getPlayers());
        assertEquals("Q3", view.getQuestionText());
        assertEquals("0 of 2 fixed", view.getProgress());
    }

    @Test
    void aFixedMistakeLeavesTheFile() throws IOException {
        save("Dana", "Q1");
        open();

        view.pressAnswer(2);

        assertEquals("Right! You fixed this mistake.", view.getResultText());
        assertEquals(List.of(true), sounds);
        assertEquals(List.of(), file.read());
        assertFalse(controller.hasMistakes());
        view.pressNext();
        assertTrue(view.getMessage().contains("All fixed!"));
    }

    @Test
    void aWrongTryAndALookAtTheAnswerKeepTheMistake() throws IOException {
        save("Dana", "Q1");
        open();

        view.pressAnswer(3);
        assertEquals(List.of(false), sounds);
        view.pressNext();
        view.pressShow();

        assertTrue(view.getResultText().startsWith("The right answer is C."));
        assertEquals(1, file.read().size());
        assertTrue(controller.hasMistakes());
    }

    @Test
    void theOldWrongAnswerDoesNothing() throws IOException {
        save("Dana", "Q1");
        open();

        view.pressAnswer(0);

        assertEquals(List.of(), sounds);
        assertEquals("Try again: which answer is right?", view.getResultText());
    }

    @Test
    void anotherPlayerCanBeChosen() throws IOException {
        save("Omar", "Q1");
        save("Dana", "Q2");
        open();

        view.choosePlayer("Omar");
        assertEquals("Q1", view.getQuestionText());
        view.pressAnswer(2);

        assertEquals("Q2", file.read().get(0).question().getText());
        view.choosePlayer("Dana");
        view.choosePlayer("Omar");
        assertTrue(view.getMessage().contains("All fixed!"), "a fixed mistake does not come back");
    }

    @Test
    void withoutMistakesTheScreenExplainsWhereTheyComeFrom() {
        open();

        assertTrue(view.getMessage().contains("No mistakes to review"));
        assertEquals(List.of(), view.getPlayers());
        assertFalse(controller.hasMistakes());
    }

    @Test
    void aFileThatCannotBeReadIsExplained() throws IOException {
        Files.writeString(folder.resolve(MistakeFile.FILE_NAME), "another,file\n");

        open();

        assertTrue(view.getMessage().contains("could not be read"));
        assertFalse(controller.hasMistakes());
    }

    @Test
    void backReturnsToTheScreenThatOpenedTheReview() {
        List<String> screens = new ArrayList<>();
        controller.open(() -> screens.add("statistics"));
        controller.open(() -> screens.add("results"));

        view.pressBack();

        assertEquals(List.of("results"), screens);
    }
}
