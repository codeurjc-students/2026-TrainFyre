package es.codeurjc.students.trainfyre.ingest.domain.status;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SourceStatusTest {

    private static final FeedSource TIMETABLE = new FeedSource("renfe", FeedKind.TIMETABLE);
    private static final Instant NOON = Instant.parse("2026-12-30T12:00:00Z");
    private static final Instant MIDNIGHT = Instant.parse("2026-12-31T00:00:00Z");
    private static final LocalDate END = LocalDate.of(2027, 1, 21);

    private final SourceStatus status = SourceStatus.of(TIMETABLE);

    @Test
    void shouldKnowNothingBeforeTheFirstReading() {
        assertThat(status).usingRecursiveComparison().isEqualTo(SourceStatus.reconstitute(TIMETABLE, null, null, null, null));
    }

    @Test
    void shouldRememberTheLastGoodReadingAndTheEndOfItsCalendar() {
        status.note(new SourceReading.Good(NOON, END));
        status.note(new SourceReading.Good(MIDNIGHT, END.plusDays(7)));

        assertThat(status).usingRecursiveComparison().isEqualTo(SourceStatus.reconstitute(TIMETABLE, MIDNIGHT, null, null, END.plusDays(7)));
    }

    @Test
    void shouldKeepTheLastGoodReadingWhenAnotherOneFails() {
        status.note(new SourceReading.Good(NOON, END));
        status.note(new SourceReading.Failed(MIDNIGHT, SourceError.INCOMPLETE));

        assertThat(status).usingRecursiveComparison()
                .isEqualTo(SourceStatus.reconstitute(TIMETABLE, NOON, MIDNIGHT, SourceError.INCOMPLETE, END));
    }

    @Test
    void shouldKeepTheLastErrorWhenTheSourceIsReadAgain() {
        status.note(new SourceReading.Failed(NOON, SourceError.UNREACHABLE));
        status.note(new SourceReading.Good(MIDNIGHT, END));

        assertThat(status).usingRecursiveComparison()
                .isEqualTo(SourceStatus.reconstitute(TIMETABLE, MIDNIGHT, NOON, SourceError.UNREACHABLE, END));
    }
}
