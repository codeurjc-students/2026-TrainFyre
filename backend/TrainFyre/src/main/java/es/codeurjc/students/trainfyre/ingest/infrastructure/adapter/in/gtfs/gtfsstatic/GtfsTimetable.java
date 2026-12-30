package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;

import java.util.stream.Stream;

/**
 * What a zip says of the next days of some maps.
 *
 * @param reports one for each line and day, made one by one as they are asked for
 * @param complete whether it has trips, and no day of a map was left out because most of its lines had none. The days after the
 *                 end of the calendar are not missing
 */
record GtfsTimetable(Stream<TimetableReported> reports, boolean complete) {
}
