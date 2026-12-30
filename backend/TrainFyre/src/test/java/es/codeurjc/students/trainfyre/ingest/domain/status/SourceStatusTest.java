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

    private static final SourceStatus NOT_READ = SourceStatus.of(TIMETABLE);

    @Test
    void shouldKnowNothingBeforeTheFirstReading() {
        assertThat(NOT_READ).usingRecursiveComparison().isEqualTo(SourceStatus.reconstitute(TIMETABLE, null, null, null, null));
    }

    @Test
    void shouldRememberTheLastGoodReadingAndTheEndOfItsCalendar() {
        SourceStatus status = NOT_READ.after(new SourceReading.Good(NOON, END)).after(new SourceReading.Good(MIDNIGHT, END.plusDays(7)));

        assertThat(status).usingRecursiveComparison().isEqualTo(SourceStatus.reconstitute(TIMETABLE, MIDNIGHT, null, null, END.plusDays(7)));
    }

    @Test
    void shouldKeepTheLastGoodReadingWhenAnotherOneFails() {
        SourceStatus status = NOT_READ.after(new SourceReading.Good(NOON, END)).after(new SourceReading.Failed(MIDNIGHT, SourceError.INCOMPLETE));

        assertThat(status).usingRecursiveComparison()
                .isEqualTo(SourceStatus.reconstitute(TIMETABLE, NOON, MIDNIGHT, SourceError.INCOMPLETE, END));
    }

    @Test
    void shouldKeepTheLastErrorWhenTheSourceIsReadAgain() {
        SourceStatus status = NOT_READ.after(new SourceReading.Failed(NOON, SourceError.UNREACHABLE)).after(new SourceReading.Good(MIDNIGHT, END));

        assertThat(status).usingRecursiveComparison()
                .isEqualTo(SourceStatus.reconstitute(TIMETABLE, MIDNIGHT, NOON, SourceError.UNREACHABLE, END));
    }
}
