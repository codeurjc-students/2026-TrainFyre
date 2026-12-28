package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event.SpringReportPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SpringReportPublisherTest {

    private static final NetworkMapReported MAP = aNetworkMapReported().build();
    private static final TimetableReported TIMETABLE = aTimetableReported().build();
    private static final MapTimetableReported LINES = new MapTimetableReported(
            "renfe", "10", Set.of("C5"), ZoneOffset.UTC, Instant.parse("2026-12-28T10:00:00Z"), Set.of(LocalDate.of(2026, 12, 28)));
    private static final IncidenceReported INCIDENCE = anIncidenceReported().build();

    @Mock
    private ApplicationEventPublisher eventPublisher;
    private ReportPublisherPort publisher;

    @BeforeEach
    void setUp() {
        publisher = new SpringReportPublisher(eventPublisher);
    }

    static Stream<Arguments> reports() {
        return Stream.of(
                Arguments.of("a map", MAP, publishing(publisher -> publisher.publishMap(MAP))),
                Arguments.of("a timetable", TIMETABLE, publishing(publisher -> publisher.publishTimetable(TIMETABLE))),
                Arguments.of("the lines of a timetable", LINES, publishing(publisher -> publisher.publishMapTimetable(LINES))),
                Arguments.of("an incidence", INCIDENCE, publishing(publisher -> publisher.publishIncidence(INCIDENCE))));
    }

    static Stream<Arguments> nullReports() {
        return Stream.of(
                Arguments.of("a map", publishing(publisher -> publisher.publishMap(null))),
                Arguments.of("a timetable", publishing(publisher -> publisher.publishTimetable(null))),
                Arguments.of("the lines of a timetable", publishing(publisher -> publisher.publishMapTimetable(null))),
                Arguments.of("an incidence", publishing(publisher -> publisher.publishIncidence(null))));
    }

    private static Consumer<ReportPublisherPort> publishing(Consumer<ReportPublisherPort> publication) {
        return publication;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reports")
    void shouldPublishTheReportItselfAsTheEvent(String kind, Object report, Consumer<ReportPublisherPort> publication) {
        publication.accept(publisher);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullReports")
    void shouldRejectNullReportWithoutPublishing(String kind, Consumer<ReportPublisherPort> publication) {
        assertThatThrownBy(() -> publication.accept(publisher)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(eventPublisher);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reports")
    void shouldLetFailuresOfTheListenersReachTheCaller(String kind, Object report, Consumer<ReportPublisherPort> publication) {
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(eventPublisher).publishEvent(report);

        assertThatThrownBy(() -> publication.accept(publisher)).isSameAs(failure);
    }
}
