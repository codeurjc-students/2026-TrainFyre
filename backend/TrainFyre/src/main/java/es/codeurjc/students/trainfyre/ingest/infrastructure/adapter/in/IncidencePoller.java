package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in;

/**
 * A source of incidences that is asked for its current state at a fixed delay and reports each incidence it
 * finds. Every implementation must pass {@code IncidencePollerContractTest}.
 */
public interface IncidencePoller {

    /**
     * Reads the source and reports every incidence it contains. Each incidence keeps the same provider and
     * external id on every poll, so repeated polls update it instead of duplicating it. A failure with one
     * incidence is logged and does not stop the rest.
     */
    void poll();
}
