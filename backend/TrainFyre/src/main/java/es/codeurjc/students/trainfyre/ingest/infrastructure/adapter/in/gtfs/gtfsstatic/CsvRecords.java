package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the records of a CSV file one at a time. A quoted value may hold commas, line breaks and doubled quotes
 * ({@code ""} is one quote). Blank lines are records with one empty value.
 */
final class CsvRecords {

    private static final char QUOTE = '"';
    private static final char SEPARATOR = ',';

    private final BufferedReader reader;

    CsvRecords(Reader reader) {
        this.reader = new BufferedReader(reader);
    }

    /** The next record, or an empty list at the end of the file (a blank line is a record with one empty value). */
    List<String> next() throws IOException {
        String line = reader.readLine();
        if (line == null) return new ArrayList<>();
        if (line.indexOf(QUOTE) < 0) return split(line);

        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = parse(line, values, value, false);
        while (quoted && (line = reader.readLine()) != null) {
            value.append('\n');
            quoted = parse(line, values, value, true);
        }
        values.add(value.toString());
        return values;
    }

    /** The values of a line without quotes, which is much faster to read, and the files of hours have millions of them. */
    private static List<String> split(String line) {
        List<String> values = new ArrayList<>();
        int start = 0;
        for (int end = line.indexOf(SEPARATOR); end >= 0; end = line.indexOf(SEPARATOR, start)) {
            values.add(line.substring(start, end));
            start = end + 1;
        }
        values.add(line.substring(start));
        return values;
    }

    /** Adds the values that end in the line to {@code values}; returns whether a quoted value stays open. */
    private static boolean parse(String line, List<String> values, StringBuilder value, boolean quoted) {
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (quoted && c == QUOTE && i + 1 < line.length() && line.charAt(i + 1) == QUOTE) {
                value.append(QUOTE);
                i++;
            } else if (c == QUOTE) {
                quoted = !quoted;
            } else if (c == SEPARATOR && !quoted) {
                values.add(value.toString());
                value.setLength(0);
            } else {
                value.append(c);
            }
            i++;
        }
        return quoted;
    }
}
