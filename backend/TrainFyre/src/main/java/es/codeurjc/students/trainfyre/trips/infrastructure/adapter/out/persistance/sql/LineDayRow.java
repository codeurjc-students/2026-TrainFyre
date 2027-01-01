package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;

import java.time.LocalDate;

/** A line and a day that have any trip, as they are read. */
public record LineDayRow(String provider, String mapExternalId, String lineExternalId, LocalDate serviceDate) {

    LineDay toDomain() {
        return new LineDay(new LineSource(new DataSource(provider, mapExternalId), lineExternalId), serviceDate);
    }
}
