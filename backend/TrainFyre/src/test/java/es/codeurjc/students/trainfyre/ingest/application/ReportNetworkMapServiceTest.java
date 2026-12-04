package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.NetworkMapReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.application.service.ReportNetworkMapService;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReportNetworkMapServiceTest {

    @Mock
    private NetworkMapReportPublisherPort publisher;
    private ReportNetworkMapUseCase reportNetworkMapUseCase;

    @BeforeEach
    void setUp() {
        reportNetworkMapUseCase = new ReportNetworkMapService(publisher);
    }

    @Test
    void shouldPublishTheReceivedReportWhenItIsReported() {
        NetworkMapReported report = aNetworkMapReported().build();

        reportNetworkMapUseCase.execute(report);

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> reportNetworkMapUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldLetPublisherFailuresReachTheCaller() {
        NetworkMapReported report = aNetworkMapReported().build();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(publisher).publish(report);

        assertThatThrownBy(() -> reportNetworkMapUseCase.execute(report)).isSameAs(failure);
    }
}
