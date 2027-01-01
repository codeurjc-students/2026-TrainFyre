package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.scylla;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import com.datastax.oss.driver.api.core.cql.Row;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Translates between an {@link Incidence} and a row of the table {@code incidences}.
 */
final class IncidenceRow {

    private IncidenceRow() {
    }

    /**
     * The values of the columns, in the order of the {@code UPDATE} of the adapter. The start is kept as text because
     * the timestamps of the database only have milliseconds and no time zone.
     */
    static Object[] valuesOf(Incidence incidence, Instant savedAt) {
        AffectedNetwork network = incidence.getAffectedNetwork();
        Occurrence occurrence = incidence.getOccurrence();

        return new Object[]{
                network.map().provider(),
                incidence.getExternalId(),
                network.map().externalId(),
                List.copyOf(network.lineExternalIds()),
                occurrence.timestamp().toString(),
                occurrence.duration().toNanos(),
                occurrence.openEnded(),
                occurrence.endsAt().toInstant(),
                incidence.getDescription().name(),
                incidence.getDescription().summary(),
                incidence.getClassification().severity().name(),
                incidence.getClassification().cause().name(),
                incidence.getRevision(),
                savedAt,
                incidence.isDismissed()
        };
    }

    /** The rows of version 0.2.0 have no revision and continue from their version, which is what the alerts sent have. */
    static Incidence toDomain(Row row) {
        return Incidence.reconstitute(
                row.getUuid("id"),
                row.getLong("version"),
                row.getLong(row.isNull("revision") ? "version" : "revision"),
                isDismissed(row),
                new IncidenceDetails(
                        new AffectedNetwork(new DataSource(row.getString("provider"), row.getString("map_external_id")),
                                row.getList("line_external_ids", String.class)),
                        new Occurrence(startOf(row), Duration.ofNanos(row.getLong("duration_nanos")), row.getBoolean("open_ended")),
                        new Description(row.getString("name"), row.getString("summary")),
                        new Classification(Severity.valueOf(row.getString("severity")), Cause.valueOf(row.getString("cause"))),
                        row.getString("external_id")));
    }

    static ReportedIncidence toReported(Row row) {
        return new ReportedIncidence(toDomain(row).getIncidenceDetails(), row.getInstant("last_seen_at"));
    }

    /** The rows of version 0.2.2 do not say it, which is read as false. */
    static boolean isDismissed(Row row) {
        return row.getBoolean("dismissed");
    }

    static ZonedDateTime startOf(Row row) {
        return ZonedDateTime.parse(row.getString("started_at"));
    }
}
