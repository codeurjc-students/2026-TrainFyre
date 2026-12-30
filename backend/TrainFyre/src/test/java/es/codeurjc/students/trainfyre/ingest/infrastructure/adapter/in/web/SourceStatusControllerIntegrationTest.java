package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.ingest.application.port.in.GetSourceStatusesUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.query.GetSourceStatusesQuery;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import es.codeurjc.students.trainfyre.security.TestAccessTokens;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SourceStatusController.class)
@Import({
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class
})
class SourceStatusControllerIntegrationTest {

    private static final String SOURCES = "/api/v2/sources";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @MockitoBean
    private GetSourceStatusesUseCase getSourceStatusesUseCase;

    @Test
    void shouldAnswerTheStateOfEachSourceToAnAdministrator() throws Exception {
        when(getSourceStatusesUseCase.execute(new GetSourceStatusesQuery())).thenReturn(List.of(
                SourceStatus.reconstitute(new FeedSource("metro-madrid", FeedKind.TIMETABLE),
                        Instant.parse("2026-12-30T12:00:00Z"), null, null, LocalDate.of(2026, 5, 27)),
                SourceStatus.reconstitute(new FeedSource("renfe", FeedKind.ALERTS),
                        null, Instant.parse("2026-12-30T12:01:00Z"), SourceError.UNREACHABLE, null)));

        mockMvc.perform(get(SOURCES).header(HttpHeaders.AUTHORIZATION, TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"provider": "metro-madrid", "kind": "TIMETABLE", "lastReadAt": "2026-12-30T12:00:00Z",
                           "lastErrorAt": null, "lastError": null, "validUntil": "2026-05-27"},
                          {"provider": "renfe", "kind": "ALERTS", "lastReadAt": null,
                           "lastErrorAt": "2026-12-30T12:01:00Z", "lastError": "UNREACHABLE", "validUntil": null}
                        ]""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldNotAnswerToWhoIsNotAnAdministrator() throws Exception {
        mockMvc.perform(get(SOURCES)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(SOURCES).header(HttpHeaders.AUTHORIZATION, TestAccessTokens.bearerForRandomUser(accessTokenIssuer)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(getSourceStatusesUseCase);
    }
}
