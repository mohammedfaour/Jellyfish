package Model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for saving the wrong answers of a game (bonus, FR-Q-10 proposed). */
class MistakeRecorderTest {

    private static final Question QUESTION = MistakeTest.question("Q1");

    @TempDir
    Path folder;

    private MistakeFile file;
    private final List<Exception> failures = new ArrayList<>();
    private MistakeRecorder recorder;

    /** Dana is a person, Computer 2 is played by the computer. */
    private final Game game = new Game(new GameConfig(Difficulty.EASY, List.of("Dana", "Computer 2"),
            List.of(PlayerColor.RED, PlayerColor.GREEN), List.of(PlayerType.HUMAN, PlayerType.COMPUTER_EASY)),
            new ScriptedDie(1), new Random(1));

    @BeforeEach
    void createRecorder() {
        file = new MistakeFile(folder.resolve(MistakeFile.FILE_NAME));
        recorder = new MistakeRecorder(file, failures::add);
    }

    private void answer(int player, int option) {
        Player asked = game.getPlayers().get(player);
        recorder.questionAnswered(game, new AskedQuestion(asked, asked.getPieces().get(0), QUESTION), option);
    }

    @Test
    void aWrongAnswerIsSavedAtOnce() throws IOException {
        answer(0, 1);
        assertEquals(List.of(new Mistake("Dana", QUESTION, 1)), file.read());
    }

    @Test
    void aRightAnswerIsNotSaved() throws IOException {
        answer(0, 2);
        assertEquals(List.of(), file.read());
    }

    @Test
    void aWrongAnswerOfTheComputerIsNotSaved() throws IOException {
        answer(1, 1);
        assertEquals(List.of(), file.read());
    }

    @Test
    void aFailureIsToldOnceAndNeverStopsTheGame() throws IOException {
        Files.writeString(folder.resolve(MistakeFile.FILE_NAME), "another,file\n");

        answer(0, 0);
        answer(0, 1);

        assertEquals(1, failures.size());
    }

    @Test
    void aFileAndAHandlerAreNeeded() {
        assertThrows(IllegalArgumentException.class, () -> new MistakeRecorder(null, failures::add));
        assertThrows(IllegalArgumentException.class, () -> new MistakeRecorder(file, null));
    }
}
