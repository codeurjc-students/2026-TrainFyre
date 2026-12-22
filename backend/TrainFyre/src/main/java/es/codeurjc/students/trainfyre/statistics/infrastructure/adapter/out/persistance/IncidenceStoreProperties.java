package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Where the incidences are stored and, for ScyllaDB, how to reach it.
 */
@ConfigurationProperties("trainfyre.incidences")
public record IncidenceStoreProperties(@DefaultValue("postgres") Store store, @DefaultValue Scylla scylla) {

    public enum Store {
        POSTGRES, SCYLLA
    }

    public record Scylla(
            @DefaultValue("localhost") String host,
            @DefaultValue("9042") int port,
            @DefaultValue("datacenter1") String datacenter
    ) {
    }
}
