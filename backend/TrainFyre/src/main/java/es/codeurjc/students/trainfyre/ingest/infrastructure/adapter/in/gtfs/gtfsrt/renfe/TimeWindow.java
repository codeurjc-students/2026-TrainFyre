package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import java.time.ZonedDateTime;

/** A period in which an alert applies. {@code end} is {@code null} when the text says when it starts but not when it ends. */
record TimeWindow(ZonedDateTime start, ZonedDateTime end) {
}
