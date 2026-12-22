package es.codeurjc.students.trainfyre.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ClientAssetsWebConfigurationTest.NoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ClientAssetsWebConfiguration.class)
class ClientAssetsWebConfigurationTest {

    /** The slice needs one controller to name; none of the application is loaded. */
    @RestController
    static class NoController {
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldLetBrowsersKeepTheHashedFilesOfTheClientForAYearWithoutAskingAgain() throws Exception {
        mvc.perform(get("/assets/index-hash.js"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=31536000, public, immutable"));
    }

    @Test
    void shouldAnswerNotFoundForAFileOfAnOlderVersion() throws Exception {
        mvc.perform(get("/assets/index-old.js")).andExpect(status().isNotFound());
    }
}
