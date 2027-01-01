package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidencePreviewQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetIncidencePreviewService;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidencePreview;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetIncidencePreviewServiceTest {

    private static final Incidence INCIDENCE = anIncidence()
            .withAffectedNetwork(new AffectedNetwork(new DataSource("emt-madrid", "madrid"), List.of("045", "027")))
            .build();
    private static final GetIncidencePreviewQuery QUERY = new GetIncidencePreviewQuery(INCIDENCE.getId());

    @Mock
    private IncidencePort incidencePort;

    @Mock
    private TrackedMapPort trackedMapPort;

    private GetIncidencePreviewService service;

    @BeforeEach
    void setUp() {
        service = new GetIncidencePreviewService(incidencePort, trackedMapPort);
    }

    @Test
    void shouldNameTheLinesWithTheCodeThatRidersKnowInTheOrderOfTheMap() {
        when(incidencePort.findById(INCIDENCE.getId(), Incidence.class)).thenReturn(INCIDENCE);
        when(trackedMapPort.findActiveBySource(new DataSource("emt-madrid", "madrid"))).thenReturn(Optional.of(TrackedMap.of(
                UUID.randomUUID(), new DataSource("emt-madrid", "madrid"), ZoneId.of("Europe/Madrid"),
                List.of(new TrackedLine(1L, "027", "27"), new TrackedLine(2L, "045", "45")))));

        assertThat(service.execute(QUERY)).isEqualTo(new IncidencePreview(
                List.of("27", "45"), INCIDENCE.getDescription(), INCIDENCE.getClassification().severity()));
    }

    @Test
    void shouldNameTheLinesAsTheProviderDoesWhenTheMapIsNotKnown() {
        when(incidencePort.findById(INCIDENCE.getId(), Incidence.class)).thenReturn(INCIDENCE);
        when(trackedMapPort.findActiveBySource(new DataSource("emt-madrid", "madrid"))).thenReturn(Optional.empty());

        assertThat(service.execute(QUERY).lineCodes()).containsExactly("045", "027");
    }

    @Test
    void shouldFailWhenTheIncidenceDoesNotExist() {
        when(incidencePort.findById(INCIDENCE.getId(), Incidence.class)).thenThrow(new NoSuchElementException());

        assertThatThrownBy(() -> service.execute(QUERY)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void shouldRequireAnId() {
        assertThatThrownBy(() -> new GetIncidencePreviewQuery(null)).isInstanceOf(NullPointerException.class);
    }
}
