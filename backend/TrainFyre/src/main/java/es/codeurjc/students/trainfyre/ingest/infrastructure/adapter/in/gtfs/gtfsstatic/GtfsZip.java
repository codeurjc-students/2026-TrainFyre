package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Reads one file of the zip of a GTFS feed, without keeping the others in memory. */
final class GtfsZip {

    @FunctionalInterface
    interface FileReader {

        void read(CsvTable file) throws IOException;
    }

    private GtfsZip() {
    }

    /** Gives the file to the reader; returns whether the zip has it. */
    static boolean read(byte[] zip, String fileName, FileReader reader) throws IOException {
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
}
