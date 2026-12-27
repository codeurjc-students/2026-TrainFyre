package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportTimetableService;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportTimetableServiceTest {

    @Mock
    private ReportPublisherPort publisher;
    private ReportTimetableUseCase reportTimetableUseCase;

    @BeforeEach
    void setUp() {
        reportTimetableUseCase = new ReportTimetableService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        TimetableReported report = aTimetableReported().build();

        reportTimetableUseCase.execute(report);

        ArgumentCaptor<TimetableReported> captor = ArgumentCaptor.forClass(TimetableReported.class);
        verify(publisher).publishTimetable(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportTimetableUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        TimetableReported report = aTimetableReported().build();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publishTimetable(report);

        assertThatThrownBy(() -> reportTimetableUseCase.execute(report)).isSameAs(failure);
    }
}
