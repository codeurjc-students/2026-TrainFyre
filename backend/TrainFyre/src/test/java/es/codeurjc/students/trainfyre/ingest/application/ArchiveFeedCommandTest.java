package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ArchiveFeedCommandTest {

    static Stream<Executable> missingValues() {
        FeedReading reading = new FeedReading(new FeedSource("renfe", FeedKind.TIMETABLE), Instant.EPOCH);

        return Stream.of(
                () -> new ArchiveFeedCommand(null, new byte[0]),
                () -> new ArchiveFeedCommand(reading, null));
    }

    @ParameterizedTest(name = "[{index}] missing value")
    @MethodSource("missingValues")
    void shouldRejectMissingValues(Executable creation) {
        assertThrows(NullPointerException.class, creation);
    }
}
