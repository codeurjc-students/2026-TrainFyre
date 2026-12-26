package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.web.ClientPages;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetIncidencePreviewUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidencePreviewQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.IncidencePreview;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = IncidencePageController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ClientPages.class)
class IncidencePageControllerTest {

    private static final UUID ID = UUID.fromString("6f0c1f1e-0000-4000-8000-000000000001");
    private static final Description WORKS = new Description("Desvío por obras", "La parada de Atocha no da servicio.");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetIncidencePreviewUseCase getIncidencePreview;

    @ParameterizedTest(name = "{0} is titled «{1}»")
    @MethodSource("titles")
    void shouldTitleThePageWithTheLinesAndTheNameOfTheIncidence(List<String> lines, String title) throws Exception {
        answer(new IncidencePreview(lines, WORKS, Severity.MODERATE));

        mvc.perform(get("/incidencias/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>" + title + " · TrainFyre</title>")));
    }

    static Stream<Arguments> titles() {
        return Stream.of(
                arguments(List.of("27"), "27: Desvío por obras"),
                arguments(List.of("1", "2", "3", "4", "5"), "1, 2, 3, 4, 5: Desvío por obras"),
                arguments(List.of("1", "2", "3", "4", "5", "6"), "6 líneas: Desvío por obras"));
    }

    @Test
    void shouldNotRepeatInTheTitleTheLinesThatTheProviderCounts() throws Exception {
        Description counted = new Description("Obras: Marianistas. Afectadas 2 líneas de EMT.", "Desvío.");
        answer(new IncidencePreview(List.of("27", "45"), counted, Severity.LOW));

        mvc.perform(get("/incidencias/{id}", ID))
                .andExpect(content().string(containsString("<title>27, 45: Obras: Marianistas · TrainFyre</title>")));
    }

    @ParameterizedTest
    @CsvSource({"CRITICAL, Crítica", "HIGH, Alta", "MODERATE, Moderada", "LOW, Baja", "INFORMATIONAL, Informativa"})
    void shouldDescribeThePageWithTheSeverityAndTheNotice(Severity severity, String name) throws Exception {
        answer(new IncidencePreview(List.of("27"), WORKS, severity));

        mvc.perform(get("/incidencias/{id}", ID)).andExpect(content().string(
                containsString("name=\"description\" content=\"" + name + ". La parada de Atocha no da servicio.\"")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"palabra ", "palabra, ", "palabra. "})
    void shouldCutALongNoticeAfterAWordWithoutItsPunctuation(String word) throws Exception {
        String notice = word.repeat(40).strip();
        answer(new IncidencePreview(List.of("27"), new Description("Obras", notice), Severity.LOW));

        // The words that fit in 150 characters after «Baja. ».
        int words = (150 - "Baja. ".length()) / word.length();
        mvc.perform(get("/incidencias/{id}", ID)).andExpect(content().string(
                containsString("content=\"Baja. " + word.repeat(words - 1) + "palabra…\"")));
    }

    @Test
    void shouldKeepAnIncidenceOutOfSearchEnginesBecauseItIsDeletedSoon() throws Exception {
        answer(new IncidencePreview(List.of("27"), WORKS, Severity.LOW));

        mvc.perform(get("/incidencias/{id}", ID)).andExpect(content().string(containsString("noindex")));
    }

    @Test
    void shouldAnswerNotFoundWhenTheIncidenceDoesNotExist() throws Exception {
        when(getIncidencePreview.execute(new GetIncidencePreviewQuery(ID))).thenThrow(new NoSuchElementException());

        mvc.perform(get("/incidencias/{id}", ID)).andExpect(status().isNotFound());
    }

    @Test
    void shouldAnswerNotFoundForSomethingThatIsNotAnId() throws Exception {
        mvc.perform(get("/incidencias/abc")).andExpect(status().isNotFound());
    }

    private void answer(IncidencePreview preview) {
        when(getIncidencePreview.execute(new GetIncidencePreviewQuery(ID))).thenReturn(preview);
    }
}
