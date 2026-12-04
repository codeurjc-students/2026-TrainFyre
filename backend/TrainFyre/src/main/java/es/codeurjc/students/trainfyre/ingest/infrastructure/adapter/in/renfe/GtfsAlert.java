package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import java.time.Instant;
import java.util.List;

/**
 * An alert of a GTFS-Realtime feed, with only what the ingestion needs. {@code start} is {@code null} when the
 * feed does not say when it began; {@code routeIds} are the routes it informs about, with no stops.
 */
record GtfsAlert(String id, Instant start, String text, List<String> routeIds) {
}
