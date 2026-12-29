package Model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the file of wrong answers (bonus, FR-Q-10 proposed). */
class MistakeFileTest {

    @TempDir
    Path folder;

    private Path path;
    private MistakeFile file;

    @BeforeEach
    void createFile() {
        path = folder.resolve(MistakeFile.FILE_NAME);
        file = new MistakeFile(path);
    }

    private static Mistake mistake(String player, String question, int chosen) {
        return new Mistake(player, MistakeTest.question(question), chosen);
    }

    @Test
    void aMissingOrEmptyFileMeansNoMistakes() throws IOException {
        assertEquals(List.of(), file.read());
        assertFalse(Files.exists(path), "reading does not create the file");
        Files.writeString(path, "");
        assertEquals(List.of(), file.read());
    }

    @Test
    void whatIsSavedIsReadBack() throws IOException {
        Question hard = new Question("Is \"a, b\" one value?\nThink.", List.of("yes, it is", "no", "כן", "it \"may\" be"),
                0, QuestionLevel.HARD, "Quotes, and a second line:\nstill one value.");
        Mistake saved = new Mistake("Dana", hard, 3);

        file.add(saved);

        Mistake read = file.read().get(0);
        assertEquals(saved, read);
        assertEquals(hard.getExplanation(), read.question().getExplanation());
        assertEquals(List.of(MistakeFile.FILE_NAME), List.of(folder.toFile().list()), "no other file is left");
    }

    @Test
    void theNewestMistakeIsLastAndAQuestionIsKeptOnce() throws IOException {
        file.add(mistake("Dana", "Q1", 0));
        file.add(mistake("Dana", "Q2", 0));
        file.add(mistake("Omar", "Q1", 1));
        file.add(mistake("Dana", "Q1", 3));

        assertEquals(List.of(mistake("Dana", "Q2", 0), mistake("Omar", "Q1", 1), mistake("Dana", "Q1", 3)),
                file.read());
    }

    @Test
    void aFixedMistakeIsTakenOutOnlyForItsPlayer() throws IOException {
        file.add(mistake("Dana", "Q1", 0));
        file.add(mistake("Omar", "Q1", 0));

        file.remove(mistake("Dana", "Q1", 0));
        file.remove(mistake("Dana", "never asked", 0));

        assertEquals(List.of(mistake("Omar", "Q1", 0)), file.read());
    }

    @Test
    void aBadRowIsLeftOutAndTheOthersAreRead() throws IOException {
        file.add(mistake("Dana", "Q1", 0));
        String good = MistakeFile.format(mistake("Omar", "Q2", 1));
        Files.writeString(path, Files.readString(path)
                + "only,three,values\r\n"
                + good.replace(",C,B,", ",C,C,") + "\r\n"     // the right answer is not a mistake
                + good.replace(",C,B,", ",C,E,") + "\r\n"     // there is no option E
                + good.replace("medium", "strange") + "\r\n"
                + good + "\r\n");

        assertEquals(List.of(mistake("Dana", "Q1", 0), mistake("Omar", "Q2", 1)), file.read());
    }

    @Test
    void aFileSavedByExcelWithAByteOrderMarkIsRead() throws IOException {
        file.add(mistake("Dana", "Q1", 0));
        Files.writeString(path, "\uFEFF" + Files.readString(path));

        assertEquals(1, file.read().size());
    }

    @Test
    void aFileWithAnotherHeaderIsNeverChanged() throws IOException {
        Files.writeString(path, "my,own,notes\n1,2,3\n");

        assertThrows(IOException.class, () -> file.read());
        assertThrows(IOException.class, () -> file.add(mistake("Dana", "Q1", 0)));
        assertThrows(IOException.class, () -> file.remove(mistake("Dana", "Q1", 0)));
        assertEquals("my,own,notes\n1,2,3\n", Files.readString(path));
    }

    @Test
    void everyQuestionOfTheGameCanBeSavedAndRead() throws IOException {
        List<Question> questions;
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            questions = QuestionLoader.read(in);
        }
        for (Question question : questions) {
            int wrong = (question.getCorrectIndex() + 1) % Question.OPTION_COUNT;
            Mistake saved = new Mistake("Dana", question, wrong);
            assertEquals(saved, MistakeFile.parse(HistoryCsv.split(MistakeFile.format(saved), 1).get(0).values()));
        }
    }

    @Test
    void theFileIsNextToTheGameHistory() {
        assertEquals(GameHistory.defaultFile().getParent(), MistakeFile.defaultFile().getParent());
        assertTrue(MistakeFile.defaultFile().endsWith("question_mistakes.csv"));
        assertThrows(IllegalArgumentException.class, () -> new MistakeFile(null));
    }
}
