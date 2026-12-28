package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportTripsService;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportTripsServiceTest {

    @Mock
    private ReportPublisherPort publisher;
    private ReportTripsUseCase reportTripsUseCase;

    @BeforeEach
    void setUp() {
        reportTripsUseCase = new ReportTripsService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        TripsReported report = aTripsReported();

        reportTripsUseCase.execute(report);

        ArgumentCaptor<TripsReported> captor = ArgumentCaptor.forClass(TripsReported.class);
        verify(publisher).publishTrips(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportTripsUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        TripsReported report = aTripsReported();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publishTrips(report);

        assertThatThrownBy(() -> reportTripsUseCase.execute(report)).isSameAs(failure);
    }

    private static TripsReported aTripsReported() {
        return new TripsReported("renfe", "10", Instant.parse("2026-12-28T10:00:00Z"), List.of(new TripCancelled("T1")));
    }
}
