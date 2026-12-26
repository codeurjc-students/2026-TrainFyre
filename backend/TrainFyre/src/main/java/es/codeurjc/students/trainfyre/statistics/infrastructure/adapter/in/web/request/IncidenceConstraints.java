package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

/**
 * Limits of the requests of the statistics module; they match the database columns.
 */
final class IncidenceConstraints {

    static final int TEXT_MAX_LENGTH = 255;
    static final int SUMMARY_MAX_LENGTH = 2000;

    private IncidenceConstraints() {
    }
}
