package Model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * A CSV file next to the game that always starts with the same header, such as the
 * {@link MistakeFile} and the {@link PurchaseFile}.
 * <p>
 * Every change writes a new file beside the old one and then puts it in its place, so the
 * old file stays whole if the computer stops in the middle. A file with another header is
 * never changed.
 */
final class CsvTable {

    private final Path file;
    private final String header;

    /**
     * @param file   the CSV file; the first {@link #write} creates it
     * @param header its first row
     */
    CsvTable(Path file, String header) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        this.file = file;
        this.header = header;
    }

    /**
     * @return the values of every row after the header; a missing or empty file has none
     * @throws IOException if the file cannot be read or has another header
     */
    List<List<String>> read() throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        String text = Files.readString(file, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1); // Excel writes a byte order mark when it saves the file
        }
        if (text.isEmpty()) {
            return List.of();
        }
        List<HistoryCsv.Row> rows = HistoryCsv.split(text, 1);
        if (rows.isEmpty() || !HistoryCsv.join(rows.get(0).values()).equals(header)) {
            throw new IOException(file.getFileName() + " does not start with the expected header");
        }
        return rows.subList(1, rows.size()).stream().map(HistoryCsv.Row::values).toList();
    }

    /** Puts these rows (see {@link HistoryCsv#join}) in place of the old ones. */
    void write(List<String> rows) throws IOException {
        StringBuilder text = new StringBuilder(header).append(HistoryCsv.LINE_END);
        for (String row : rows) {
            text.append(row).append(HistoryCsv.LINE_END);
        }
        Path fresh = file.resolveSibling(file.getFileName() + ".new");
        Files.writeString(fresh, text, StandardCharsets.UTF_8);
        Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
