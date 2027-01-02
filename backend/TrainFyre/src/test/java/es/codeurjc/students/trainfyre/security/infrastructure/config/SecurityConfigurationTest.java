package es.codeurjc.students.trainfyre.security.infrastructure.config;

import es.codeurjc.students.trainfyre.common.web.ClientAssetsWebConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigurationTest.NoController.class)
@Import({SecurityConfiguration.class, AuthenticatedUserJwtConverter.class, ClientAssetsWebConfiguration.class})
class SecurityConfigurationTest {

    private static final String X_FRAME_OPTIONS = "X-Frame-Options";
    /** The web served on a port that nobody allowed. */
    private static final String ANOTHER_ORIGIN = "https://localhost:8443";

    /** The slice needs one controller to name; none of the application is loaded. */
    @RestController
    static class NoController {
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    /** The browser says the origin of the scripts and styles of the web, although they are of its own server. */
    @Test
    void shouldServeTheFilesOfTheClientToAnyOrigin() throws Exception {
        mvc.perform(get("/assets/index-hash.js").header(HttpHeaders.ORIGIN, ANOTHER_ORIGIN))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRefuseTheApiToAnOriginThatIsNotAllowed() throws Exception {
        mvc.perform(get("/api/v2/maps").header(HttpHeaders.ORIGIN, ANOTHER_ORIGIN))
                .andExpect(status().isForbidden());
    }

    /** An address of the web can have the token of an email in it. */
    @ParameterizedTest
    @ValueSource(strings = {"/", "/insertar/estado", "/api/v2/maps"})
    void shouldNotTellOtherWebsFromWhichPageSomeoneComes(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(header().string("Referrer-Policy", "same-origin"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/insertar/estado", "/api/v2/maps"})
    void shouldGiveUpWhatTheWebDoesNotUseOfTheDevice(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()"));
    }

    /** They have no session and nothing to press that changes something, so nobody can be deceived with them. */
    @ParameterizedTest
    @ValueSource(strings = {"/insertar/estado", "/insertar/resumen",
            "/insertar/incidencias", "/insertar/puntualidad", "/insertar/comparativa"})
    void shouldLetOtherWebsShowTheBoxes(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(header().doesNotExist(X_FRAME_OPTIONS));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/acceso", "/cuenta", "/insertar", "/insertar/otro", "/insertar/estado/otro", "/api/v2/maps"})
    void shouldNotLetOtherWebsShowTheRestOfThePages(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(header().string(X_FRAME_OPTIONS, "DENY"));
    }
}
