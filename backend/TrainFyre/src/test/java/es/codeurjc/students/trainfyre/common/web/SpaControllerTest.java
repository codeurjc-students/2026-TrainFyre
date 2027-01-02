package es.codeurjc.students.trainfyre.common.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SpaController.class, properties = "trainfyre.public-url=https://trainfyre.live")
@AutoConfigureMockMvc(addFilters = false)
@Import(ClientPages.class)
class SpaControllerTest {

    private static final Path CLIENT_ROUTES = Path.of("../../frontend/src/Routes.tsx");
    private static final Pattern ROUTE = Pattern.compile("path=\"(/[^\"]*)\"");
    private static final String ID = "6f0c1f1e-0000-4000-8000-000000000001";
    /** The incidences module answers it, because its texts are the ones of the incidence. */
    private static final String INCIDENCE = "/incidencias/" + ID;

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest
    @CsvSource({
            "/, Incidencias del transporte público hoy",
            "/incidencias, Lista de incidencias del transporte público",
            "/estadisticas, Estadísticas de incidencias del transporte público",
            "/privacidad, Privacidad",
            "/aviso-legal, Aviso legal",
            "/insertar, Pon TrainFyre en tu web"
    })
    void shouldDescribeEachPublicPageAndLetSearchEnginesShowIt(String path, String title) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("<title>" + title + " · TrainFyre</title>")))
                .andExpect(content().string(containsString("href=\"https://trainfyre.live" + path + "\"")))
                .andExpect(content().string(not(containsString("noindex"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/acceso", "/registro", "/confirmar-correo", "/cuenta", "/admin/usuarios", "/incidencias/nueva", "/insertar/estado", "/insertar/resumen",
            "/insertar/incidencias", "/insertar/puntualidad", "/insertar/comparativa"})
    void shouldKeepThePrivatePagesAndTheOnesOfTheAccessOutOfSearchEngines(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("noindex")));
    }

    @ParameterizedTest
    @MethodSource("routesOfTheClient")
    void shouldAnswerEveryRouteOfTheClient(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }

    static Stream<String> routesOfTheClient() throws IOException {
        return ROUTE.matcher(Files.readString(CLIENT_ROUTES)).results()
                .map(route -> route.group(1).replace(":id", ID))
                .filter(path -> !path.equals(INCIDENCE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/no-existe", "/incidencias/a/b", "/insertar/otro", "/admin/mapas/abc", "/api/v2/no-existe", "/no-existe.png"})
    void shouldAnswerNotFoundForAnAddressThatDoesNotExist(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void shouldInviteSearchEnginesToThePublicPages() throws Exception {
        mvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("User-agent: *\nAllow: /\n\nSitemap: https://trainfyre.live/sitemap.xml\n"));

        mvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().xml("""
                        <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                          <url><loc>https://trainfyre.live/</loc></url>
                          <url><loc>https://trainfyre.live/incidencias</loc></url>
                          <url><loc>https://trainfyre.live/estadisticas</loc></url>
                          <url><loc>https://trainfyre.live/insertar</loc></url>
                          <url><loc>https://trainfyre.live/privacidad</loc></url>
                          <url><loc>https://trainfyre.live/aviso-legal</loc></url>
                        </urlset>
                        """));
    }
}
