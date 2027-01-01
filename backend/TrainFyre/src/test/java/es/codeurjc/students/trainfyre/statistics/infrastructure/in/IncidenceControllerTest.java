package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.application.port.in.*;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetAllIncidencesPaginatedQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidenceByIdQuery;
import es.codeurjc.students.trainfyre.statistics.domain.*;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.IncidenceController;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.IncidenceExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class IncidenceControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");

    @Mock
    private CreateIncidenceUseCase createIncidenceUseCase;
    @Mock
    private GetAllIncidencesPaginatedUseCase getAllIncidencesPaginatedUseCase;
    @Mock
    private GetIncidenceByIdUseCase getIncidenceByIdUseCase;
    @Mock
    private UpdateIncidenceUseCase updateIncidenceUseCase;
    @Mock
    private DeleteIncidenceUseCase deleteIncidenceUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new IncidenceController(createIncidenceUseCase, getAllIncidencesPaginatedUseCase, getIncidenceByIdUseCase, updateIncidenceUseCase, deleteIncidenceUseCase, Clock.fixed(NOW, ZoneOffset.UTC)))
                .setControllerAdvice(new IncidenceExceptionHandler())
                .build();
    }

    @Test
    void shouldCreateAnIncidenceAndReturnId() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        CreateIncidenceCommand createIncidenceCommand = new CreateIncidenceCommand(
                new AffectedNetwork(new DataSource("renfe", "map-1"), List.of("line-2", "line-3")),
                new Occurrence(
                        ZonedDateTime.parse("2026-09-30T10:00:00Z"),
                        Duration.ofMinutes(5)
                ),
                new Description("Avería", "Interrupción del servicio"),
                new Classification(Severity.MODERATE, Cause.WEATHER)
        );

        when(createIncidenceUseCase.execute(createIncidenceCommand)).thenReturn(id);

        String json = """
                {
                  "affectedNetwork": {
                    "provider": "renfe",
                    "mapExternalId": "map-1",
                    "lineExternalIds": ["line-2", "line-3"]
                  },
                  "occurrence": {
                    "timestamp": "2026-09-30T10:00:00Z",
                    "duration": "PT5M"
                  },
                  "description": {
                    "name": "Avería",
                    "summary": "Interrupción del servicio"
                  },
                  "classification": {
                    "severity": "%s",
                    "cause": "%s"
                  }
                }
                """.formatted(Severity.MODERATE.name(), Cause.WEATHER.name());

        mockMvc.perform(post("/api/v2/incidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(createIncidenceUseCase).execute(createIncidenceCommand);
    }

    @Test
    void shouldAnswerConflictWhenTheExternalIdAlreadyExists() throws Exception {
        when(createIncidenceUseCase.execute(any(CreateIncidenceCommand.class)))
                .thenThrow(new IncidenceAlreadyExistsException("an incidence with external id ext-1 already exists for provider renfe"));

        String json = """
                {
                  "affectedNetwork": {"provider": "renfe", "mapExternalId": "map-1", "lineExternalIds": ["line-2"]},
                  "occurrence": {"timestamp": "2026-09-30T10:00:00Z", "duration": "PT5M"},
                  "description": {"name": "Avería", "summary": "Interrupción del servicio"},
                  "classification": {"severity": "MODERATE", "cause": "WEATHER"},
                  "externalId": "ext-1"
                }
                """;

        mockMvc.perform(post("/api/v2/incidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("an incidence with external id ext-1 already exists for provider renfe"));
    }

    @Test
    void shouldAnswerConflictWhenAnotherTransactionChangedTheIncidenceBeingUpdated() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        when(updateIncidenceUseCase.execute(any(UpdateIncidenceCommand.class)))
                .thenThrow(new ConcurrentIncidenceUpdateException("the incidence was changed by another transaction"));

        mockMvc.perform(put("/api/v2/incidences/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": {\"name\": \"Avería\", \"summary\": \"Servicio restablecido\"}}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("the incidence was changed by another transaction"));
    }

    @Test
    void shouldExposeTheExternalIdOfAnIncidence() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        GetIncidenceByIdQuery query = new GetIncidenceByIdQuery(id);

        when(getIncidenceByIdUseCase.execute(query))
                .thenReturn(anIncidence().withExternalId("ext-3").build().getIncidenceDetails());

        mockMvc.perform(get("/api/v2/incidences/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalId").value("ext-3"));
    }

    @Test
    void shouldGetIncidencesPaginated() throws Exception {

        GetAllIncidencesPaginatedQuery getAllIncidencesPaginatedQuery = new GetAllIncidencesPaginatedQuery(new Pageable(0, 10), IncidenceFilter.NONE);

        when(getAllIncidencesPaginatedUseCase.execute(getAllIncidencesPaginatedQuery))
                .thenReturn(
                        new PagedResponse<>(
                                List.of(anIncidence().build()),
                                0,
                                10,
                                1
                        )
                );

        mockMvc.perform(get("/api/v2/incidences")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description.name").value("Train failure"))
                .andExpect(jsonPath("$.content[0].affectedNetwork.provider").value("renfe"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(getAllIncidencesPaginatedUseCase).execute(getAllIncidencesPaginatedQuery);
    }

    static Stream<Arguments> filters() {
        return Stream.of(
                Arguments.of("provider=renfe&mapExternalId=10", new IncidenceFilter(new DataSource("renfe", "10"), null)),
                Arguments.of("current=true", new IncidenceFilter(null, NOW)),
                Arguments.of("current=false", IncidenceFilter.NONE),
                Arguments.of("provider=renfe&mapExternalId=10&current=true", new IncidenceFilter(new DataSource("renfe", "10"), NOW))
        );
    }

    @ParameterizedTest(name = "?{0}")
    @MethodSource("filters")
    void shouldFilterTheIncidencesByTheMapAndTheOnesThatAreCurrentNow(String parameters, IncidenceFilter filter) throws Exception {
        GetAllIncidencesPaginatedQuery query = new GetAllIncidencesPaginatedQuery(new Pageable(0, 300), filter);
        when(getAllIncidencesPaginatedUseCase.execute(query)).thenReturn(new PagedResponse<>(List.of(anIncidence().build()), 0, 300, 1));

        mockMvc.perform(get("/api/v2/incidences?" + parameters))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @ParameterizedTest(name = "?{0}")
    @CsvSource({
            "size=301, size should not be greater than 300",
            "size=0, size should not be zero or less",
            "provider=renfe, provider and map external id should be given together and not be blank",
            "mapExternalId=10, provider and map external id should be given together and not be blank",
            "provider=&mapExternalId=10, provider and map external id should be given together and not be blank",
            "provider=renfe&mapExternalId=, provider and map external id should be given together and not be blank"
    })
    void shouldAnswerBadRequestSayingWhyWhenTheListCannotBeAsked(String parameters, String reason) throws Exception {
        mockMvc.perform(get("/api/v2/incidences?" + parameters))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(reason));

        verifyNoInteractions(getAllIncidencesPaginatedUseCase);
    }

    @Test
    void shouldGetIncidenceById() throws Exception {

        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        GetIncidenceByIdQuery getIncidenceByIdQuery = new GetIncidenceByIdQuery(id);
        Incidence incidence = anIncidence().build();

        when(getIncidenceByIdUseCase.execute(getIncidenceByIdQuery)).thenReturn(incidence.getIncidenceDetails());

        mockMvc.perform(get("/api/v2/incidences/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.classification.severity").value("MODERATE"))
                .andExpect(jsonPath("$.occurrence.openEnded").value(false));

        verify(getIncidenceByIdUseCase).execute(getIncidenceByIdQuery);
    }

    @Test
    void shouldUpdateIncidence() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        UpdateIncidenceCommand command = new UpdateIncidenceCommand(
                id,
                null,
                null,
                new Description("Avería actualizada", "Servicio restablecido"),
                null
        );

        String json = """
                {
                  "description": {
                    "name": "Avería actualizada",
                    "summary": "Servicio restablecido"
                  }
                }
                """;

        mockMvc.perform(put("/api/v2/incidences/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(updateIncidenceUseCase).execute(command);
    }

    @Test
    void shouldDeleteIncidence() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        DeleteIncidenceCommand command = new DeleteIncidenceCommand(id);

        mockMvc.perform(delete("/api/v2/incidences/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(deleteIncidenceUseCase).execute(command);
    }

    @Test
    void shouldRejectAnIncompleteCreationWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/v2/incidences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(createIncidenceUseCase);
    }

    @Test
    void shouldRejectAnUpdateWithoutChangesWithBadRequest() throws Exception {
        mockMvc.perform(put("/api/v2/incidences/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(updateIncidenceUseCase);
    }

    @Test
    void shouldAnswerNotFoundWhenTheIncidenceDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(getIncidenceByIdUseCase.execute(new GetIncidenceByIdQuery(id))).thenThrow(new NoSuchElementException("Incidence not found"));

        mockMvc.perform(get("/api/v2/incidences/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Incidence not found"));
    }

    @Test
    void shouldAnswerBadRequestWhenTheDomainRejectsTheChange() throws Exception {
        UUID id = UUID.randomUUID();
        when(updateIncidenceUseCase.execute(any())).thenThrow(new IllegalArgumentException("line external ids should not be empty"));

        mockMvc.perform(put("/api/v2/incidences/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occurrence\": {\"timestamp\": \"2026-09-30T10:00:00Z\", \"duration\": \"PT5M\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("line external ids should not be empty"));
    }
}
