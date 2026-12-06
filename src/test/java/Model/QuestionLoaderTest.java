package Model;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link QuestionLoader} (SRS FR-Q-01, FR-Q-02): reading questions from the
 * team's Excel file. Small test files are built in memory.
 */
class QuestionLoaderTest {

    private static final String[] HEADER = {"ID", "Question", "Answer 1", "Answer 2", "Answer 3",
            "Answer 4", "Correct answer (1-4)", "Level", "Topic"};

    // ---------------------------------------------------------------- the real file

    @Test
    void theQuestionsFileInsideTheGameLoads() {
        QuestionBank bank = QuestionLoader.loadDefault(new Random(1));

        assertTrue(bank.size() >= QuestionLevel.values().length);
        for (QuestionLevel level : QuestionLevel.values()) {
            assertFalse(bank.getQuestions(level).isEmpty(), "no " + level + " questions");
        }
    }

    @Test
    void theQuestionsFileHasAtLeastTenQuestionsOfEveryLevel() {
        QuestionBank bank = QuestionLoader.loadDefault(new Random(1));

        assertTrue(bank.meetsMinimum(), "FR-Q-01");
        assertTrue(bank.size() >= QuestionBank.MIN_TOTAL, "FR-Q-01");
    }

    @Test
    void theQuestionsFileIsReadRowByRow() throws IOException {
        List<Question> questions;
        try (InputStream in = QuestionLoader.class.getResourceAsStream(QuestionLoader.RESOURCE)) {
            assertNotNull(in, "the questions file is packed with the game");
            questions = QuestionLoader.read(in);
        }
        Question first = questions.get(0);

        assertEquals("In Scrum, who prioritizes the items in the Product Backlog?", first.getText());
        assertEquals("The Product Owner", first.getCorrectAnswer());
        assertEquals(QuestionLevel.EASY, first.getLevel());
    }

    // ---------------------------------------------------------------- reading rows

    @Test
    void aRowBecomesAQuestionWithTheCorrectAnswerCountedFromOne() throws IOException {
        List<Question> questions = read(HEADER,
                row("Q-1", "What is 2+2?", "3", "4", "5", "6", "2", "easy", "Math"));

        Question q = questions.get(0);
        assertEquals("What is 2+2?", q.getText());
        assertEquals(List.of("3", "4", "5", "6"), q.getOptions());
        assertEquals(1, q.getCorrectIndex());
        assertEquals("4", q.getCorrectAnswer());
        assertEquals(QuestionLevel.EASY, q.getLevel());
    }

    @Test
    void theLevelIgnoresCaseAndTheCorrectAnswerMayBeADecimalNumber() throws IOException {
        List<Question> questions = read(HEADER,
                row("", "A?", "a", "b", "c", "d", "4.0", "MEDIUM", ""),
                row("", "B?", "a", "b", "c", "d", "1", " Hard ", ""));

        assertEquals(QuestionLevel.MEDIUM, questions.get(0).getLevel());
        assertEquals(3, questions.get(0).getCorrectIndex());
        assertEquals(QuestionLevel.HARD, questions.get(1).getLevel());
    }

    @Test
    void columnsAreFoundByTheirHeaderInAnyOrder() throws IOException {
        String[] header = {"Level", "Correct answer", "Answer 4", "Answer 3", "Answer 2", "Answer 1", "question"};
        List<Question> questions = read(header, row("hard", "1", "d", "c", "b", "a", "Which?"));

        Question q = questions.get(0);
        assertEquals("Which?", q.getText());
        assertEquals(List.of("a", "b", "c", "d"), q.getOptions());
        assertEquals("a", q.getCorrectAnswer());
        assertEquals(QuestionLevel.HARD, q.getLevel());
    }

    @Test
    void emptyRowsAreSkipped() throws IOException {
        List<Question> questions = read(HEADER,
                row("", "A?", "a", "b", "c", "d", "1", "easy", ""),
                row("", "", "", "", "", "", "", "", ""),
                row("", "B?", "a", "b", "c", "d", "2", "easy", ""));

        assertEquals(2, questions.size());
        assertEquals("B?", questions.get(1).getText());
    }

    @Test
    void aFileWithOnlyTheHeaderHasNoQuestions() throws IOException {
        assertTrue(read(HEADER).isEmpty());
    }

    // ---------------------------------------------------------------- bad files

    @Test
    void aWrongLevelIsRejectedNamingTheRow() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> read(HEADER,
                row("", "A?", "a", "b", "c", "d", "1", "easy", ""),
                row("", "B?", "a", "b", "c", "d", "1", "expert", "")));

        assertTrue(e.getMessage().contains("row 3"), e.getMessage());
        assertTrue(e.getMessage().contains("expert"), e.getMessage());
    }

    @Test
    void aCorrectAnswerOutside1To4IsRejected() {
        for (String bad : new String[]{"0", "5", "2.5", "two", ""}) {
            assertThrows(IllegalArgumentException.class,
                    () -> read(HEADER, row("", "A?", "a", "b", "c", "d", bad, "easy", "")), bad);
        }
    }

    @Test
    void aRowThatBreaksTheQuestionRulesIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> read(HEADER,
                row("", "A?", "same", "Same", "c", "d", "1", "easy", "")), "options must differ");
        assertThrows(IllegalArgumentException.class, () -> read(HEADER,
                row("", "A?", "a", "b", "c", "", "1", "easy", "")), "four options are needed");
    }

    @Test
    void aMissingColumnIsRejected() {
        String[] noLevel = {"Question", "Answer 1", "Answer 2", "Answer 3", "Answer 4", "Correct answer (1-4)"};

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> read(noLevel, row("A?", "a", "b", "c", "d", "1")));
        assertTrue(e.getMessage().contains("level"), e.getMessage());
    }

    @Test
    void aFileThatIsNotAnExcelFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> QuestionLoader.read(
                new ByteArrayInputStream("not excel".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void cellReferencesAreTurnedIntoColumnNumbers() {
        assertEquals(0, QuestionLoader.columnIndex("A1"));
        assertEquals(7, QuestionLoader.columnIndex("H12"));
        assertEquals(25, QuestionLoader.columnIndex("Z3"));
        assertEquals(26, QuestionLoader.columnIndex("AA3"));
    }

    // ---------------------------------------------------------------- building test files

    private static String[] row(String... cells) {
        return cells;
    }

    /** Builds a one-sheet .xlsx file in memory (text cells written inline) and reads it. */
    private static List<Question> read(String[] header, String[]... rows) throws IOException {
        StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        appendRow(sheet, 1, header);
        for (int i = 0; i < rows.length; i++) {
            appendRow(sheet, i + 2, rows[i]);
        }
        sheet.append("</sheetData></worksheet>");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            put(zip, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\""
                    + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                    + "<sheets><sheet name=\"Questions\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            put(zip, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                    + "</Relationships>");
            put(zip, "xl/worksheets/sheet1.xml", sheet.toString());
        }
        return QuestionLoader.read(new ByteArrayInputStream(bytes.toByteArray()));
    }

    private static void appendRow(StringBuilder sheet, int number, String[] cells) {
        sheet.append("<row r=\"").append(number).append("\">");
        for (int c = 0; c < cells.length; c++) {
            String ref = (char) ('A' + c) + String.valueOf(number);
            sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>")
                    .append(cells[c]).append("</t></is></c>");
        }
        sheet.append("</row>");
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
