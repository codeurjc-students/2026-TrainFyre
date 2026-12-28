package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportMapTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportMapTimetableService;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportMapTimetableServiceTest {

    @Mock
    private ReportPublisherPort publisher;
    private ReportMapTimetableUseCase reportMapTimetableUseCase;

    @BeforeEach
    void setUp() {
        reportMapTimetableUseCase = new ReportMapTimetableService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        MapTimetableReported report = aMapTimetable();

        reportMapTimetableUseCase.execute(report);

        ArgumentCaptor<MapTimetableReported> captor = ArgumentCaptor.forClass(MapTimetableReported.class);
        verify(publisher).publishMapTimetable(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportMapTimetableUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        MapTimetableReported report = aMapTimetable();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publishMapTimetable(report);

        assertThatThrownBy(() -> reportMapTimetableUseCase.execute(report)).isSameAs(failure);
    }

    private static MapTimetableReported aMapTimetable() {
        return new MapTimetableReported("renfe", "10", Set.of("C5"), ZoneOffset.UTC, Instant.parse("2026-12-28T10:00:00Z"), Set.of(LocalDate.of(2026, 12, 28)));
    }
}
