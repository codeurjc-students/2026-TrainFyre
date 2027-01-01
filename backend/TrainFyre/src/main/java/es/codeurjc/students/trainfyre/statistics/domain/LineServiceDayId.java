package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A line on a service day.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record LineServiceDayId(LineSource line, LocalDate serviceDate) {

    public LineServiceDayId {
        Objects.requireNonNull(line, "line should not be null");
        Objects.requireNonNull(serviceDate, "service date should not be null");
    }
}
