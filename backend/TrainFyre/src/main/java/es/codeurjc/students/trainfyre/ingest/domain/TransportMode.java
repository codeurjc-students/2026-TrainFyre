package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * The transport mode of a reported line. Deliberately small: the codes of each provider (e.g. the GTFS
 * {@code route_type}) are mapped to these values by the adapters that read them.
 */
@ValueObject
public enum TransportMode {

    /** Tram, streetcar or light rail. */
    TRAM,

    /** Underground or subway. */
    METRO,

    /** Intercity, regional or commuter trains. */
    RAIL,

    /** Road buses, including coaches. */
    BUS,

    /** Boats and water transport. */
    FERRY,

    /** Any other mode: cable car, funicular, trolleybus, monorail, unknown. */
    OTHER
}
