package es.codeurjc.students.trainfyre.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BasemapWebConfigurationTest.NoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(BasemapWebConfiguration.class)
class BasemapWebConfigurationTest {

    /** The slice needs one controller to name; none of the application is loaded. */
    @RestController
    static class NoController {
    }

    private static final String CONTENT = "PMTiles-bytes";
    private static final Path DIRECTORY = createDirectory();

    private static Path createDirectory() {
        try {
            Path directory = Files.createTempDirectory("basemap");
            Files.writeString(directory.resolve("spain.pmtiles"), CONTENT);
            Files.writeString(directory.resolve("..secret.txt"), "secret");
            return directory;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void basemapDirectory(DynamicPropertyRegistry registry) {
        registry.add("trainfyre.basemap.directory", DIRECTORY::toString);
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldServeAFileOfTheBasemapDirectory() throws Exception {
        mvc.perform(get("/basemap/spain.pmtiles"))
                .andExpect(status().isOk())
                .andExpect(content().string(CONTENT))
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"));
    }

    @Test
    void shouldAnswerARangeRequestWithOnlyThoseBytesBecauseThatIsHowPmtilesAreRead() throws Exception {
        mvc.perform(get("/basemap/spain.pmtiles").header(HttpHeaders.RANGE, "bytes=0-6"))
                .andExpect(status().isPartialContent())
                .andExpect(content().string(CONTENT.substring(0, 7)))
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-6/" + CONTENT.length()));
    }

    @Test
    void shouldAllowTheBrowserToKeepTheFileForAWhile() throws Exception {
        mvc.perform(get("/basemap/spain.pmtiles"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, org.hamcrest.Matchers.containsString("max-age=")));
    }

    @Test
    void shouldChangeTheIdentityOfTheFileWhenItIsReplacedSoTheBrowserDoesNotMixPiecesOfBoth() throws Exception {
        String before = mvc.perform(get("/basemap/spain.pmtiles")).andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        String same = mvc.perform(get("/basemap/spain.pmtiles").header(HttpHeaders.RANGE, "bytes=0-6")).andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        Files.writeString(DIRECTORY.resolve("spain.pmtiles"), CONTENT + "-of-another-release");
        String after = mvc.perform(get("/basemap/spain.pmtiles")).andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        Files.writeString(DIRECTORY.resolve("spain.pmtiles"), CONTENT);

        assertThat(before).isNotBlank().isEqualTo(same).isNotEqualTo(after);
    }

    @Test
    void shouldAnswerNotFoundForAFileThatDoesNotExist() throws Exception {
        mvc.perform(get("/basemap/world.pmtiles")).andExpect(status().isNotFound());
    }

    @Test
    void shouldNotServeFilesOutsideTheDirectory() throws Exception {
        mvc.perform(get("/basemap/../application.yaml")).andExpect(status().isNotFound());
        mvc.perform(get("/basemap/%2e%2e/application.yaml")).andExpect(status().is4xxClientError());
    }
}
