package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.simulated;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SimulatedIncidencePollerTest extends IncidencePollerContractTest {

    private static final String SEED_PROVIDER = "seed";
    /** The maps of the development seed and the external ids of their lines. */
    private static final Map<String, Set<String>> SEED_LINES = Map.of(
            "1", Set.of("101", "102", "103", "104", "105", "106", "107", "108"),
            "2", Set.of("201", "202", "203", "204", "205", "206", "207", "208", "209", "210"),
            "3", Set.of("301", "302", "303", "304", "305", "306", "307", "308"));
    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(600);

    @Override
    protected IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase) {
        return new SimulatedIncidencePoller(reportIncidenceUseCase, clockAt(NOW));
    }

    @Override
    protected Class<? extends IncidencePoller> pollerType() {
        return SimulatedIncidencePoller.class;
    }

    private static Clock clockAt(Instant instant) {
        return Clock.fixed(instant, ZoneOffset.UTC);
    }

    /** Polls once with the clock at the given instant and returns what was reported, in order. */
    private static List<IncidenceReported> pollAt(Instant instant) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        new SimulatedIncidencePoller(useCase, clockAt(instant)).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void shouldReportOnlyIncidencesOfTheSeedProviderOnItsMapsAndLines() {
        List<IncidenceReported> reports = pollAt(NOW);

        assertThat(reports).allSatisfy(report -> {
            assertThat(report.provider()).isEqualTo(SEED_PROVIDER);
            assertThat(SEED_LINES).containsKey(report.affectedNetwork().mapExternalId());
            assertThat(SEED_LINES.get(report.affectedNetwork().mapExternalId()))
                    .containsAll(report.affectedNetwork().lineExternalIds());
        });
    }

    @Test
    void shouldKeepTheExternalIdsOfEachPollSoTheyAreUpdatedInsteadOfDuplicated() {
        Set<String> first = new HashSet<>(pollAt(NOW).stream().map(IncidenceReported::externalId).toList());
        Set<String> second = new HashSet<>(pollAt(LATER).stream().map(IncidenceReported::externalId).toList());

        assertThat(second).isEqualTo(first);
    }

    @Test
    void shouldChangeSomeDataOfAnIncidenceBetweenPollsSoThereIsSomethingToUpdate() {
        List<IncidenceReported> first = pollAt(NOW);
        List<IncidenceReported> second = pollAt(LATER);

        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void shouldStartEveryIncidenceNowAndKeepItActiveForTenMinutesExceptTheInformationalOne() {
        assertThat(pollAt(NOW)).allSatisfy(report -> {
            assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(NOW);
            assertThat(report.occurrence().duration()).isEqualTo(
                    report.classification().severity() == Severity.INFORMATIONAL
                            ? Duration.ZERO : Duration.ofMinutes(10));
        });
    }

    @Test
    void shouldReportTheSameIncidencesWhenThePollsHappenAtTheSameInstant() {
        assertThat(pollAt(NOW)).isEqualTo(pollAt(NOW));
    }

    @Test
    void shouldExistOnlyInTheDevProfile() {
        Profile profile = SimulatedIncidencePoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
    }
}
