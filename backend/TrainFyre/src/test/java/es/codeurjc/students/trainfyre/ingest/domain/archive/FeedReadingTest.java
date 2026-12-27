package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeedReadingTest {

    private static final Instant READ_AT = Instant.parse("2026-12-27T16:22:25Z");
    private static final FeedSource SOURCE = new FeedSource("renfe", FeedKind.TIMETABLE);

    static Stream<Executable> missingValues() {
        return Stream.of(
                () -> new FeedSource(null, FeedKind.TIMETABLE),
                () -> new FeedSource("renfe", null),
                () -> new FeedReading(null, READ_AT),
                () -> new FeedReading(SOURCE, null),
                () -> new ArchivedFeed(null, 1));
    }

    @ParameterizedTest(name = "[{index}] missing value")
    @MethodSource("missingValues")
    void shouldRejectMissingValues(Executable creation) {
        assertThrows(NullPointerException.class, creation);
    }

    @ParameterizedTest(name = "provider \"{0}\"")
    @ValueSource(strings = {"", " "})
    void shouldRejectBlankProvider(String provider) {
        assertThatThrownBy(() -> new FeedSource(provider, FeedKind.TIMETABLE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptAnEmptyReadingButNotANegativeSize() {
        FeedReading reading = new FeedReading(SOURCE, READ_AT);

        assertThat(new ArchivedFeed(reading, 0).size()).isZero();
        assertThatThrownBy(() -> new ArchivedFeed(reading, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
