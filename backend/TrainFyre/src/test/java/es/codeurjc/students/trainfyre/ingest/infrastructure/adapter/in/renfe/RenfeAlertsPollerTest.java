package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.stopAlert;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RenfeAlertsPollerTest extends IncidencePollerContractTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-04T11:25:00Z"), ZoneOffset.UTC);
    private static final long START = 1796127120L;
    private static final String MADRID_FEED = feed(
            alert("AVISO_1", START, "Por obras, los trenes no prestarán servicio entre Atocha y Chamartín.", "10T0011C4", "10T0012C4"),
            alert("AVISO_2", START, "Retrasos por avería de un tren.", "10T0007C3"),
            alert("AVISO_3", START, "Servicio suspendido por huelga en Barcelona.", "51T0139R13"));

    @Override
    protected IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase) {
        return pollerOver(reportIncidenceUseCase, MADRID_FEED);
    }

    @Override
    protected Optional<IncidencePoller> newPollerOverAnEmptySource(ReportIncidenceUseCase reportIncidenceUseCase) {
        return Optional.of(pollerOver(reportIncidenceUseCase, EMPTY_FEED));
    }

    @Override
    protected Class<? extends IncidencePoller> pollerType() {
        return RenfeAlertsPoller.class;
    }

    private static IncidencePoller pollerOver(ReportIncidenceUseCase useCase, String json) {
        return new RenfeAlertsPoller(useCase, () -> json, CLOCK);
    }

    private static List<IncidenceReported> reportedFrom(String json) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        pollerOver(useCase, json).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void shouldReportTheAlertsOfEveryNucleusEvenWhenTheirMapIsNotKnown() {
        List<IncidenceReported> reports = reportedFrom(MADRID_FEED);

        assertThat(reports).extracting(IncidenceReported::externalId).containsExactly("AVISO_1", "AVISO_2", "AVISO_3");
        assertThat(reports).extracting(report -> report.affectedNetwork().mapExternalId()).containsExactly("10", "10", "51");
    }

    @Test
    void shouldSkipTheAlertsWithoutRoutesAndReportTheOthers() {
        String json = feed(
                stopAlert("INFO_1", START, "Ascensor averiado.", "10200"),
                alert("AVISO_1", START, "Retrasos por avería.", "10T0007C3"));

        assertThat(reportedFrom(json)).extracting(IncidenceReported::externalId).containsExactly("AVISO_1");
    }

    @Test
    void shouldReportOnlyTheFirstOfTwoAlertsThatShareTheIdSoTheyDoNotOverwriteEachOtherOnEveryPoll() {
        String json = feed(
                alert("AVISO_1", START, "Retrasos por avería de un tren.", "10T0007C3"),
                alert("AVISO_1", START, "Servicio suspendido por huelga.", "51T0139R13"));

        List<IncidenceReported> reports = reportedFrom(json);

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().affectedNetwork().lineExternalIds()).containsExactly("C3");
    }

    @ParameterizedTest(name = "[{index}] ''{0}''")
    @ValueSource(strings = {"", "not json", "{\"entity\": 3}"})
    void shouldNotFailNorReportWhenTheFeedIsNotValid(String json) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);

        assertThatCode(pollerOver(useCase, json)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldNotFailNorReportWhenTheFeedCannotBeRead() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        GtfsAlertsFeed unreachable = () -> {
            throw new IOException("connection refused");
        };

        assertThatCode(new RenfeAlertsPoller(useCase, unreachable, CLOCK)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldExistOnlyInTheDevProfile() {
        Profile profile = RenfeAlertsPoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
    }
}
