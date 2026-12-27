package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Reads one file of the zip of a GTFS feed, without keeping the others in memory. */
final class GtfsZip {

    @FunctionalInterface
    interface TableReader {

        void read(CsvTable table) throws IOException;
    }

    private GtfsZip() {
    }

    /** Gives the file to the reader; returns whether the zip has it. */
    static boolean readFile(byte[] zip, String fileName, TableReader reader) throws IOException {
        try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                if (entry.getName().equals(fileName)) {
                    reader.read(new CsvTable(entries));
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Gives each row of the file to the reader; returns whether the zip has the file.
     *
     * @throws IOException also if the file does not have one of the columns
     */
    static boolean readRows(byte[] zip, String fileName, List<String> columns, TableReader rowReader) throws IOException {
        return readFile(zip, fileName, table -> {
            for (String column : columns) table.requireColumn(column, fileName);
            while (table.next()) rowReader.read(table);
        });
    }
}
