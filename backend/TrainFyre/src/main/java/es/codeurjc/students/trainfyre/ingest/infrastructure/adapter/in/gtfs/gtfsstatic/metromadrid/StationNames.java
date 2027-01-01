package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

/**
 * How the names of Metro de Madrid are written: its file gives the ones of the stations in capitals and without accents.
 */
final class StationNames {

    private StationNames() {
    }

    /**
     * {@code Gran Vía} for {@code GRAN VIA}. A name that is not all in capitals is already well written, so it stays as it is.
     */
    static String written(String name) {
        throw new UnsupportedOperationException();
    }
}
