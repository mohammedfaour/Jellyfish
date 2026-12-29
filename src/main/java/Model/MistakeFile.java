package Model;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The questions that players answered wrong and did not fix yet (bonus, FR-Q-10 proposed),
 * kept in a CSV file next to the game, like the {@link GameHistory}. A question is in the
 * file once for each player, however often it was answered wrong.
 */
public final class MistakeFile {

    /** Name of the file. */
    public static final String FILE_NAME = "question_mistakes.csv";

    static final String HEADER = "player,level,question,option_a,option_b,option_c,option_d,"
            + "correct,chosen,explanation";
    private static final int COLUMNS = 10;
    private static final int FIRST_OPTION = 3;

    private final CsvTable table;

    /** @param file the CSV file; the first mistake creates it */
    public MistakeFile(Path file) {
        table = new CsvTable(file, HEADER);
    }

    /** @return the file of the running game, in the folder of the game history */
    public static Path defaultFile() {
        return GameHistory.defaultFile().resolveSibling(FILE_NAME);
    }

    /**
     * @return the mistakes, the oldest first; rows that cannot be read are left out, and a
     *         missing file means no mistakes
     * @throws IOException if the file cannot be read or has another header
     */
    public List<Mistake> read() throws IOException {
        List<Mistake> mistakes = new ArrayList<>();
        for (List<String> row : table.read()) {
            try {
                mistakes.add(parse(row));
            } catch (IllegalArgumentException e) {
                // a row changed by hand: the other mistakes can still be reviewed
            }
        }
        return mistakes;
    }

    /** Adds a mistake as the newest one, in place of an older one with the same question. */
    public void add(Mistake mistake) throws IOException {
        List<Mistake> mistakes = read();
        mistakes.removeIf(mistake::isSameQuestion);
        mistakes.add(mistake);
        write(mistakes);
    }

    /** Takes a mistake out, because the player fixed it. */
    public void remove(Mistake mistake) throws IOException {
        List<Mistake> mistakes = read();
        if (mistakes.removeIf(mistake::isSameQuestion)) {
            write(mistakes);
        }
    }

    private void write(List<Mistake> mistakes) throws IOException {
        table.write(mistakes.stream().map(MistakeFile::format).toList());
    }

    static String format(Mistake mistake) {
        Question question = mistake.question();
        List<String> values = new ArrayList<>();
        values.add(mistake.playerName());
        values.add(question.getLevel().name().toLowerCase(Locale.ROOT));
        values.add(question.getText());
        values.addAll(question.getOptions());
        values.add(letter(question.getCorrectIndex()));
        values.add(letter(mistake.chosenIndex()));
        values.add(question.getExplanation());
        return HistoryCsv.join(values);
    }

    /** @throws IllegalArgumentException if the values are not a mistake */
    static Mistake parse(List<String> values) {
        if (values.size() != COLUMNS) {
            throw new IllegalArgumentException("has " + values.size() + " values instead of " + COLUMNS);
        }
        int next = FIRST_OPTION + Question.OPTION_COUNT;
        Question question = new Question(values.get(2), values.subList(FIRST_OPTION, next),
                index(values.get(next)), QuestionLevel.valueOf(values.get(1).toUpperCase(Locale.ROOT)),
                values.get(next + 2));
        return new Mistake(values.get(0), question, index(values.get(next + 1)));
    }

    /** @return A for 0, B for 1, C for 2, D for 3 */
    public static String letter(int index) {
        return String.valueOf((char) ('A' + index));
    }

    /** @return 0 for A ... 3 for D; -1 for any other text, which is never a valid option */
    private static int index(String letter) {
        return letter.length() == 1 ? "ABCD".indexOf(letter) : -1;
    }
}
