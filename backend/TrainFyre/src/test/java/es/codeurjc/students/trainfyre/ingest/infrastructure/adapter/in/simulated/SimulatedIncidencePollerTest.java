package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.simulated;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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

    /** The maps of the development seed, as provider and map external id, and the external ids of their lines. */
    private static final Map<String, Set<String>> SEED_LINES = Map.of(
            "seed/1", Set.of("101", "102", "103", "104", "105", "106", "107", "108"),
            "emt-madrid/madrid", Set.of("005", "021", "027", "034", "044", "065", "132", "133", "501", "502"),
            "renfe/10", Set.of("C1", "C2", "C3", "C4", "C5", "C7", "C8", "C9", "C10"));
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
    void shouldReportOnlyIncidencesOnTheMapsAndLinesOfTheSeed() {
        List<IncidenceReported> reports = pollAt(NOW);

        assertThat(reports).allSatisfy(report -> {
            String map = report.provider() + "/" + report.affectedNetwork().mapExternalId();

            assertThat(SEED_LINES).containsKey(map);
            assertThat(SEED_LINES.get(map)).containsAll(report.affectedNetwork().lineExternalIds());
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
    void shouldBeEnabledByDefaultAndSwitchedOffWithTheSimulatedEnabledProperty() {
        ConditionalOnProperty condition = SimulatedIncidencePoller.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(condition).isNotNull();
        assertThat(condition.name()).containsExactly("trainfyre.ingest.simulated.enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isTrue();
    }

    @Test
    void shouldExistOnlyInTheDevProfile() {
        Profile profile = SimulatedIncidencePoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
    }
}
