package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;

/** Tells that the timetable of all the lines of a map has been reported. */
public interface ReportMapTimetableUseCase extends UseCase<MapTimetableReported, Void> {
}
