package Model;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reads the game's questions from the team's Excel file {@code questions_Jellyfish.xlsx}
 * (SRS FR-Q-01, FR-Q-02), so questions are added by editing the file, not the code.
 * <p>
 * The file is read with the standard Java library only (an {@code .xlsx} file is a ZIP of XML
 * files), so the game needs no extra library. The first sheet must have a header row with the
 * columns {@code Question}, {@code Answer 1} to {@code Answer 4}, {@code Correct answer (1-4)}
 * and {@code Level} ({@code easy}, {@code medium} or {@code hard}). A column whose header starts
 * with {@code Explanation} is read too, but it is optional. Other columns (ID, Topic, Source) are
 * ignored, and the columns may be in any order. Empty rows are skipped.
 */
public final class QuestionLoader {

    /** Where the questions file is inside the JAR. */
    public static final String RESOURCE = "/questions/questions_Jellyfish.xlsx";

    static final String QUESTION_COLUMN = "question";
    static final String ANSWER_COLUMN = "answer ";
    static final String CORRECT_COLUMN = "correct answer";
    static final String LEVEL_COLUMN = "level";
    static final String EXPLANATION_COLUMN = "explanation";

    private static final String MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

    private QuestionLoader() {
    }

    /**
     * Loads the questions file that is packed inside the game.
     *
     * @param random random source for choosing questions (see {@link QuestionBank})
     * @return the question bank of the game
     * @throws IllegalStateException if the file is missing or one of its rows is not a valid question
     */
    public static QuestionBank loadDefault(Random random) {
        try (InputStream in = QuestionLoader.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("questions file not found: " + RESOURCE);
            }
            return new QuestionBank(read(in), random);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the questions file", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("bad questions file: " + e.getMessage(), e);
        }
    }

    /**
     * Reads all questions of an {@code .xlsx} file.
     *
     * @param xlsx the file's bytes
     * @return the questions, in the order of the rows
     * @throws IOException              if the stream cannot be read
     * @throws IllegalArgumentException if the file is not a questions sheet, or a row is not a
     *                                  valid question; the message names the row
     */
    public static List<Question> read(InputStream xlsx) throws IOException {
        if (xlsx == null) {
            throw new IllegalArgumentException("xlsx must not be null");
        }
        Map<String, byte[]> parts = unzip(xlsx);
        List<String> shared = sharedStrings(parts);
        Map<Integer, Map<Integer, String>> rows = sheetRows(parts, firstSheetPath(parts), shared);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("the questions sheet is empty");
        }

        List<Map.Entry<Integer, Map<Integer, String>>> all = new ArrayList<>(rows.entrySet());
        Map<String, Integer> columns = columns(all.get(0).getValue());
        List<Question> questions = new ArrayList<>();
        for (Map.Entry<Integer, Map<Integer, String>> row : all.subList(1, all.size())) {
            Map<Integer, String> cells = row.getValue();
            if (cells.values().stream().allMatch(String::isBlank)) {
                continue;
            }
            try {
                questions.add(toQuestion(cells, columns));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("row " + row.getKey() + ": " + e.getMessage(), e);
            }
        }
        return questions;
    }

    // ---------------------------------------------------------------- rows to questions

    /** Finds the needed columns by their header text, ignoring case and extra words. */
    private static Map<String, Integer> columns(Map<Integer, String> header) {
        Map<String, Integer> columns = new HashMap<>();
        for (Map.Entry<Integer, String> cell : header.entrySet()) {
            String name = cell.getValue().trim().toLowerCase(Locale.ROOT);
            for (int i = 1; i <= Question.OPTION_COUNT; i++) {
                if (name.equals(ANSWER_COLUMN + i)) {
                    columns.put(ANSWER_COLUMN + i, cell.getKey());
                }
            }
            if (name.equals(QUESTION_COLUMN)) {
                columns.put(QUESTION_COLUMN, cell.getKey());
            } else if (name.startsWith(CORRECT_COLUMN)) {
                columns.put(CORRECT_COLUMN, cell.getKey());
            } else if (name.equals(LEVEL_COLUMN)) {
                columns.put(LEVEL_COLUMN, cell.getKey());
            } else if (name.startsWith(EXPLANATION_COLUMN)) {
                columns.put(EXPLANATION_COLUMN, cell.getKey()); // optional
            }
        }
        List<String> needed = new ArrayList<>(List.of(QUESTION_COLUMN, CORRECT_COLUMN, LEVEL_COLUMN));
        for (int i = 1; i <= Question.OPTION_COUNT; i++) {
            needed.add(ANSWER_COLUMN + i);
        }
        for (String column : needed) {
            if (!columns.containsKey(column)) {
                throw new IllegalArgumentException("the header row has no \"" + column.trim() + "\" column");
            }
        }
        return columns;
    }

    private static Question toQuestion(Map<Integer, String> cells, Map<String, Integer> columns) {
        String text = cells.getOrDefault(columns.get(QUESTION_COLUMN), "");
        List<String> options = new ArrayList<>();
        for (int i = 1; i <= Question.OPTION_COUNT; i++) {
            options.add(cells.getOrDefault(columns.get(ANSWER_COLUMN + i), ""));
        }
        int correct = correctAnswer(cells.getOrDefault(columns.get(CORRECT_COLUMN), ""));
        QuestionLevel level = level(cells.getOrDefault(columns.get(LEVEL_COLUMN), ""));
        Integer explanationColumn = columns.get(EXPLANATION_COLUMN);
        String explanation = explanationColumn == null ? "" : cells.getOrDefault(explanationColumn, "");
        return new Question(text, options, correct - 1, level, explanation);
    }

    /** @return the correct answer as 1-4; Excel stores whole numbers as e.g. "2" or "2.0" */
    private static int correctAnswer(String value) {
        try {
            double number = Double.parseDouble(value.trim());
            if (number == Math.rint(number) && number >= 1 && number <= Question.OPTION_COUNT) {
                return (int) number;
            }
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw new IllegalArgumentException("the correct answer must be 1 to "
                + Question.OPTION_COUNT + ", not \"" + value + "\"");
    }

    private static QuestionLevel level(String value) {
        for (QuestionLevel level : QuestionLevel.values()) {
            if (level.name().equalsIgnoreCase(value.trim())) {
                return level;
            }
        }
        throw new IllegalArgumentException("the level must be easy, medium or hard, not \"" + value + "\"");
    }

    // ---------------------------------------------------------------- reading the .xlsx file

    private static Map<String, byte[]> unzip(InputStream in) throws IOException {
        Map<String, byte[]> parts = new HashMap<>();
        ZipInputStream zip = new ZipInputStream(in);
        for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
            if (!entry.isDirectory()) {
                parts.put(entry.getName(), zip.readAllBytes());
            }
        }
        if (!parts.containsKey("xl/workbook.xml")) {
            throw new IllegalArgumentException("not an .xlsx file");
        }
        return parts;
    }

    /** @return the texts that cells of type "s" point to */
    private static List<String> sharedStrings(Map<String, byte[]> parts) {
        List<String> shared = new ArrayList<>();
        byte[] xml = parts.get("xl/sharedStrings.xml");
        if (xml != null) {
            for (Element si : children(parse(xml).getDocumentElement(), "si")) {
                shared.add(text(si));
            }
        }
        return shared;
    }

    /** @return the path of the first sheet, e.g. "xl/worksheets/sheet1.xml" */
    private static String firstSheetPath(Map<String, byte[]> parts) {
        Element sheets = children(parse(parts.get("xl/workbook.xml")).getDocumentElement(), "sheets").get(0);
        String relId = children(sheets, "sheet").get(0).getAttributeNS(REL_NS, "id");
        byte[] rels = parts.get("xl/_rels/workbook.xml.rels");
        if (rels != null) {
            NodeList list = parse(rels).getDocumentElement().getChildNodes();
            for (int i = 0; i < list.getLength(); i++) {
                if (list.item(i) instanceof Element rel && rel.getAttribute("Id").equals(relId)) {
                    String target = rel.getAttribute("Target");
                    return target.startsWith("/") ? target.substring(1) : "xl/" + target;
                }
            }
        }
        return "xl/worksheets/sheet1.xml";
    }

    /** @return row number (1-based) to (column number (0-based) to cell text), in row order */
    private static Map<Integer, Map<Integer, String>> sheetRows(Map<String, byte[]> parts, String path,
                                                                List<String> shared) {
        byte[] xml = parts.get(path);
        if (xml == null) {
            throw new IllegalArgumentException("the workbook has no sheet " + path);
        }
        Map<Integer, Map<Integer, String>> rows = new TreeMap<>();
        NodeList rowNodes = parse(xml).getElementsByTagNameNS(MAIN_NS, "row");
        for (int r = 0; r < rowNodes.getLength(); r++) {
            Element row = (Element) rowNodes.item(r);
            Map<Integer, String> cells = new HashMap<>();
            int nextColumn = 0;
            for (Element cell : children(row, "c")) {
                String ref = cell.getAttribute("r");
                int column = ref.isEmpty() ? nextColumn : columnIndex(ref);
                cells.put(column, cellText(cell, shared));
                nextColumn = column + 1;
            }
            rows.put(Integer.parseInt(row.getAttribute("r")), cells);
        }
        return rows;
    }

    private static String cellText(Element cell, List<String> shared) {
        String type = cell.getAttribute("t");
        if (type.equals("inlineStr")) {
            List<Element> is = children(cell, "is");
            return is.isEmpty() ? "" : text(is.get(0));
        }
        List<Element> v = children(cell, "v");
        String value = v.isEmpty() ? "" : v.get(0).getTextContent();
        if (type.equals("s") && !value.isEmpty()) {
            return shared.get(Integer.parseInt(value.trim()));
        }
        return value;
    }

    /** @return the column number of a cell reference: "A7" is 0, "B7" is 1, "AA7" is 26 */
    static int columnIndex(String ref) {
        int n = 0;
        for (char ch : ref.toCharArray()) {
            if (ch < 'A' || ch > 'Z') {
                break;
            }
            n = n * 26 + (ch - 'A' + 1);
        }
        return n - 1;
    }

    /** @return the text of all {@code <t>} elements inside, skipping phonetic hints ({@code <rPh>}) */
    private static String text(Element element) {
        StringBuilder text = new StringBuilder();
        NodeList list = element.getChildNodes();
        for (int i = 0; i < list.getLength(); i++) {
            if (list.item(i) instanceof Element child) {
                if (child.getLocalName().equals("t")) {
                    text.append(child.getTextContent());
                } else if (!child.getLocalName().equals("rPh")) {
                    text.append(text(child));
                }
            }
        }
        return text.toString();
    }

    private static List<Element> children(Element parent, String localName) {
        List<Element> found = new ArrayList<>();
        NodeList list = parent.getChildNodes();
        for (int i = 0; i < list.getLength(); i++) {
            Node node = list.item(i);
            if (node instanceof Element child && localName.equals(child.getLocalName())) {
                found.add(child);
            }
        }
        return found;
    }

    private static Document parse(byte[] xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new ByteArrayInputStream(xml));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("the .xlsx file is damaged: " + e.getMessage(), e);
        }
    }
}
