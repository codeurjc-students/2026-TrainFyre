package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.AffectedNetworkRequest;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.security.TestAccessTokens;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.*;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.IncidenceCreatedResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IncidenceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @MockitoBean
    private IncidencePort incidencePort;

    @Test
    void shouldCreateReadUpdateListAndDeleteUsingRealServices() throws Exception {
        Map<UUID, Incidence> incidences = new LinkedHashMap<>();

        doAnswer(invocation -> {
            Incidence incidence = invocation.getArgument(0);
            incidences.put(incidence.getId(), incidence);
            return null;
        }).when(incidencePort).save(any(Incidence.class));

        when(incidencePort.findById(any(UUID.class), eq(Incidence.class)))
                .thenAnswer(invocation -> incidences.get(invocation.getArgument(0)));

        when(incidencePort.findAll(any(Pageable.class), eq(IncidenceFilter.NONE)))
                .thenAnswer(invocation -> new PagedResponse<>(
                        List.copyOf(incidences.values()), 0, 10, incidences.size()
                ));

        doAnswer(invocation -> {
            incidences.remove(invocation.getArgument(0));
            return null;
        }).when(incidencePort).delete(any(UUID.class));

        Map<String, Object> request = Map.of(
                "affectedNetwork", new AffectedNetworkRequest("renfe", "map-1", List.of("line-2", "line-3")),
                "occurrence", new Occurrence(
                        ZonedDateTime.parse("2026-09-30T10:00:00Z"),
                        Duration.ofMinutes(5)
                ),
                "description", new Description("Avería", "Interrupción del servicio"),
                "classification", new Classification(Severity.MODERATE, Cause.WEATHER)
        );

        String createResponse = mockMvc.perform(post("/api/v2/incidences")
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        UUID id = objectMapper.readValue(createResponse, IncidenceCreatedResponse.class).id();
        assertThat(incidences).containsKey(id);
        assertThat(incidences.get(id).getDescription())
                .isEqualTo(new Description("Avería", "Interrupción del servicio"));

        mockMvc.perform(get("/api/v2/incidences/{id}", id)
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description.name").value("Avería"));

        String updateBody = """
                {
                  "description": {
                    "name": "Avería actualizada",
                    "summary": "Servicio restablecido"
                  }
                }
                """;

        mockMvc.perform(put("/api/v2/incidences/{id}", id)
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v2/incidences/{id}", id)
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description.name").value("Avería actualizada"))
                .andExpect(jsonPath("$.description.summary").value("Servicio restablecido"));

        String listResponse = mockMvc.perform(get("/api/v2/incidences")
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        var pageJson = objectMapper.readTree(listResponse);
        assertThat(pageJson.path("page").asInt()).isEqualTo(0);
        assertThat(pageJson.path("size").asInt()).isEqualTo(10);
        assertThat(pageJson.path("totalElements").asInt()).isEqualTo(1);
        assertThat(pageJson.path("content").size()).isEqualTo(1);

        var firstIncidence = pageJson.path("content").get(0);
        assertThat(firstIncidence.path("id").asText()).isEqualTo(id.toString());
        assertThat(firstIncidence.path("description").path("name").asText())
                .isEqualTo("Avería actualizada");
        assertThat(firstIncidence.path("description").path("summary").asText())
                .isEqualTo("Servicio restablecido");

        mockMvc.perform(delete("/api/v2/incidences/{id}", id)
                        .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer)))
                .andExpect(status().isNoContent());

        assertThat(incidences).doesNotContainKey(id);

        verify(incidencePort, times(2)).save(any(Incidence.class));
        verify(incidencePort).findAll(new Pageable(0, 10), IncidenceFilter.NONE);
        verify(incidencePort).delete(id);
    }

    @Test
    void shouldLetAnyoneReadAnIncidenceButOnlyAnAdministratorWriteIt() throws Exception {
        Incidence incidence = anIncidence().build();
        when(incidencePort.findById(incidence.getId(), Incidence.class)).thenReturn(incidence);

        mockMvc.perform(get("/api/v2/incidences/{id}", incidence.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incidence.getId().toString()));
        mockMvc.perform(delete("/api/v2/incidences/{id}", incidence.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v2/incidences/{id}", incidence.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v2/incidences")).andExpect(status().isUnauthorized());

        verify(incidencePort, never()).delete(any(UUID.class));
    }
}
