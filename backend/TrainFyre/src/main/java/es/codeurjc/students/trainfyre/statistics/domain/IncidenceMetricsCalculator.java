package es.codeurjc.students.trainfyre.statistics.domain;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;

public final class IncidenceMetricsCalculator {

    private IncidenceMetricsCalculator() {
    }

    public static IncidenceMetrics calculate(Collection<IncidenceDetails> incidences, LocalDate day, ZoneId zone) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
