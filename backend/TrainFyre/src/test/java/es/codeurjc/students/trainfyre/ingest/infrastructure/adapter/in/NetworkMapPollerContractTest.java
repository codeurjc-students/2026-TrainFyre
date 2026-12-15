package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * What every {@link NetworkMapPoller} must do, whatever its source. A test of an adapter extends this class and
 * says how to build a poller over a source that holds some maps (the tests that compare several need at least
 * two) and does not change between polls. A source with nothing to report may be offered too.
 */
public abstract class NetworkMapPollerContractTest {

    /** A poller over a stable source with at least two maps, reporting through the given use case. */
    protected abstract NetworkMapPoller newPoller(ReportNetworkMapUseCase reportNetworkMapUseCase);

    /** A poller over a source with no maps, or empty if the adapter cannot have one. */
    protected Optional<NetworkMapPoller> newPollerOverAnEmptySource(ReportNetworkMapUseCase reportNetworkMapUseCase) {
        return Optional.empty();
    }

    protected abstract Class<? extends NetworkMapPoller> pollerType();

    private List<NetworkMapReported> pollOnce() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        newPoller(useCase).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    private static List<String> identitiesOf(List<NetworkMapReported> reports) {
        return reports.stream().map(report -> report.provider() + "/" + report.externalId()).toList();
    }

    @Test
    void shouldReportNothingAndNotFailWhenTheSourceHasNoMaps() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        NetworkMapPoller poller = newPollerOverAnEmptySource(useCase).orElse(null);
        assumeTrue(poller != null, "the adapter has no empty source");

        assertThatCode(poller::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldNotReportTheSameMapTwiceInAPoll() {
        assertThat(identitiesOf(pollOnce())).doesNotHaveDuplicates();
    }

    @Test
    void shouldKeepTheIdentityOfTheMapsBetweenPollsSoTheyAreUpdatedInsteadOfDuplicated() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        NetworkMapPoller poller = newPoller(useCase);

        poller.poll();
        poller.poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        List<String> identities = identitiesOf(captor.getAllValues());
        int perPoll = identities.size() / 2;
        assertThat(identities.subList(perPoll, identities.size())).containsExactlyElementsOf(identities.subList(0, perPoll));
    }

    @Test
    void shouldKeepReportingTheOtherMapsWhenOneFails() {
        int total = pollOnce().size();
        assumeTrue(total >= 2, "the fixture needs at least two maps to see that one failure does not stop the rest");
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        doThrow(new IllegalStateException("a listener failed")).doNothing()
                .when(useCase).execute(any(NetworkMapReported.class));
        NetworkMapPoller poller = newPoller(useCase);

        assertThatCode(poller::poll).doesNotThrowAnyException();

        verify(useCase, times(total)).execute(any(NetworkMapReported.class));
    }

    @Test
    void shouldBeAPrimaryAdapterPolledWithAFixedDelaySoPollsNeverOverlap() throws NoSuchMethodException {
        Scheduled scheduled = pollerType().getMethod("poll").getAnnotation(Scheduled.class);

        assertThat(pollerType().getAnnotation(PrimaryAdapter.class)).isNotNull();
        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString()).isNotBlank();
        assertThat(scheduled.fixedRateString()).isEmpty();
        assertThat(scheduled.fixedRate()).isEqualTo(-1L);
    }
}
