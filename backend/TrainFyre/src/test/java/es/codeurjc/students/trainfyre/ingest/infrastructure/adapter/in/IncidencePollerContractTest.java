package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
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
 * What every {@link IncidencePoller} must do, whatever its source. A test of an adapter extends this class and
 * says how to build a poller over a source that holds some incidences (the tests that compare several need at
 * least two) and does not change between polls. A source with nothing to report may be offered too.
 */
public abstract class IncidencePollerContractTest {

    /** A poller over a stable source with at least two incidences, reporting through the given use case. */
    protected abstract IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase);

    /** A poller over a source with no incidences, or empty if the adapter cannot have one. */
    protected Optional<IncidencePoller> newPollerOverAnEmptySource(ReportIncidenceUseCase reportIncidenceUseCase) {
        return Optional.empty();
    }

    protected abstract Class<? extends IncidencePoller> pollerType();

    private List<IncidenceReported> pollOnce() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        newPoller(useCase).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    private static List<String> identitiesOf(List<IncidenceReported> reports) {
        return reports.stream().map(report -> report.provider() + "/" + report.externalId()).toList();
    }

    @Test
    void shouldReportNothingAndNotFailWhenTheSourceHasNoIncidences() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        IncidencePoller poller = newPollerOverAnEmptySource(useCase).orElse(null);
        assumeTrue(poller != null, "the adapter has no empty source");

        assertThatCode(poller::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldNotReportTheSameIncidenceTwiceInAPoll() {
        assertThat(identitiesOf(pollOnce())).doesNotHaveDuplicates();
    }

    @Test
    void shouldKeepTheIdentityOfTheIncidencesBetweenPollsSoTheyAreUpdatedInsteadOfDuplicated() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        IncidencePoller poller = newPoller(useCase);

        poller.poll();
        poller.poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        List<String> identities = identitiesOf(captor.getAllValues());
        int perPoll = identities.size() / 2;
        assertThat(identities.subList(perPoll, identities.size())).containsExactlyElementsOf(identities.subList(0, perPoll));
    }

    @Test
    void shouldKeepReportingTheOtherIncidencesWhenOneFails() {
        int total = pollOnce().size();
        assumeTrue(total >= 2, "the fixture needs at least two incidences to see that one failure does not stop the rest");
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        doThrow(new IllegalStateException("a listener failed")).doNothing()
                .when(useCase).execute(any(IncidenceReported.class));
        IncidencePoller poller = newPoller(useCase);

        assertThatCode(poller::poll).doesNotThrowAnyException();

        verify(useCase, times(total)).execute(any(IncidenceReported.class));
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
