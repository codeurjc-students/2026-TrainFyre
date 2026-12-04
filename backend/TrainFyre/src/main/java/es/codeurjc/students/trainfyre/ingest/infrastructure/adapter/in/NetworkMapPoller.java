package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in;

/**
 * A source of maps that is asked for its current state at a fixed delay and reports each map with all its lines.
 * Every implementation must pass {@code NetworkMapPollerContractTest}.
 */
public interface NetworkMapPoller {

    /**
     * Reads the source and reports every map it contains. Each map keeps the same provider and external id on
     * every poll, so repeated polls update it instead of duplicating it. A failure with one map is logged and
     * does not stop the rest.
     */
    void poll();
}
