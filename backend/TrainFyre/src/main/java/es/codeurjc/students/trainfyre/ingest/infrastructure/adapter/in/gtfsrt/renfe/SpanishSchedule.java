package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.renfe;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

final class SpanishSchedule {

    private SpanishSchedule() {
    }

    static List<TimeWindow> windowsIn(String text, ZonedDateTime publishedAt, ZoneId zone) {
        throw new UnsupportedOperationException();
    }
}
