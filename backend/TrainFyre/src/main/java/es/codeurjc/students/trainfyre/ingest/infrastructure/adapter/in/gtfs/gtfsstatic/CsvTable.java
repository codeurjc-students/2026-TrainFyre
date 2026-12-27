package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * A CSV file of a GTFS feed, read one row at a time because it may have millions. The values are read by the name of their
 * column, whatever their order, without the spaces around them.
 */
final class CsvTable {

    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final CsvRecords records;
    private final List<String> header;
    private List<String> row = List.of();

    CsvTable(InputStream file) throws IOException {
        this.records = new CsvRecords(new InputStreamReader(file, StandardCharsets.UTF_8));
        this.header = records.next();
        if (header.isEmpty()) return;

        header.set(0, header.getFirst().replace(BYTE_ORDER_MARK, ""));
        header.replaceAll(String::strip);
    }

    /**
     * @throws IOException if the file, whose name is only used in the message, does not have the column
     */
    void requireColumn(String column, String fileName) throws IOException {
        if (!header.contains(column)) throw new IOException(fileName + " has no " + column + " column");
    }

    /** Moves to the next row; returns whether there is one. */
    boolean next() throws IOException {
        row = records.next();
        return !row.isEmpty();
    }

    /** The value of the current row, or {@code null} if it is empty or the file does not have the column. */
    String value(String column) {
        int index = header.indexOf(column);
        if (index < 0 || index >= row.size()) return null;

        String value = row.get(index).strip();
        return value.isEmpty() ? null : value;
    }
}
