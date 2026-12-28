package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.ReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportSourceReadService;
import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportSourceReadServiceTest {

    @Mock
    private ReportPublisherPort publisher;
    private ReportSourceReadUseCase reportSourceReadUseCase;

    @BeforeEach
    void setUp() {
        reportSourceReadUseCase = new ReportSourceReadService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        SourceRead report = aSourceRead();

        reportSourceReadUseCase.execute(report);

        ArgumentCaptor<SourceRead> captor = ArgumentCaptor.forClass(SourceRead.class);
        verify(publisher).publishSourceRead(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportSourceReadUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        SourceRead report = aSourceRead();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publishSourceRead(report);

        assertThatThrownBy(() -> reportSourceReadUseCase.execute(report)).isSameAs(failure);
    }

    private static SourceRead aSourceRead() {
        return new SourceRead("renfe", SourceKind.TRIPS, Instant.parse("2026-12-28T10:00:00Z"));
    }
}
