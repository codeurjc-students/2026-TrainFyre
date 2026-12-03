package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.IncidenceReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportIncidenceService;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportIncidenceServiceTest {

    @Mock
    private IncidenceReportPublisherPort publisher;
    private ReportIncidenceUseCase reportIncidenceUseCase;

    @BeforeEach
    void setUp() {
        reportIncidenceUseCase = new ReportIncidenceService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        IncidenceReported report = anIncidenceReported().build();

        reportIncidenceUseCase.execute(report);

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(publisher).publishIncidence(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportIncidenceUseCase.execute(null))
                .isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        IncidenceReported report = anIncidenceReported().build();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publishIncidence(report);

        assertThatThrownBy(() -> reportIncidenceUseCase.execute(report)).isSameAs(failure);
    }
}
