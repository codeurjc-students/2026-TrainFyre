package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Marks, at the instant given, the trips that the incidences affect, and compacts the days whose detail is not kept any more.
 * It returns the oldest service day that can still change, because the incidences that touch it are still needed, or empty if
 * there is none.
 */
public interface AssessServiceDaysUseCase extends UseCase<Instant, Optional<LocalDate>> {
}
