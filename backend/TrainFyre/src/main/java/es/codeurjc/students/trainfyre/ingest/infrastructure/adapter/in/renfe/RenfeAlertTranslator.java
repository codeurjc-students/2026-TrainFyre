package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;

import java.time.Clock;
import java.util.List;

/**
 * Turns an alert of the Renfe feed into the incidences it reports, one for each nucleus it informs about.
 * Renfe gives no severity, cause, title or end, so they are deduced from the text and the clock.
 */
class RenfeAlertTranslator {

    static final String PROVIDER = "renfe";

    RenfeAlertTranslator(Clock clock) {
        throw new UnsupportedOperationException();
    }

    List<IncidenceReported> translate(GtfsAlert alert) {
        throw new UnsupportedOperationException();
    }
}
