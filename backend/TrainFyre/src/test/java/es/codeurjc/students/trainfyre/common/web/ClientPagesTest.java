package es.codeurjc.students.trainfyre.common.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientPagesTest {

    private static final Resource CLIENT = new ByteArrayResource(
            "<head><!-- page --><title>TrainFyre</title><!-- /page --></head><body>App</body>".getBytes(StandardCharsets.UTF_8));
    private static final PageMetadata LIST = PageMetadata.indexed("Lista de incidencias", "Las incidencias de hoy.");

    private final ClientPages pages;

    ClientPagesTest() throws IOException {
        pages = new ClientPages(CLIENT, "https://trainfyre.live");
    }

    @Test
    void shouldWriteTheTitleTheDescriptionAndThePreviewOfThePageInTheClient() {
        String html = pages.render("/incidencias", LIST);

        assertThat(html)
                .contains("<title>Lista de incidencias · TrainFyre</title>")
                .contains("<meta name=\"description\" content=\"Las incidencias de hoy.\">")
                .contains("<meta property=\"og:title\" content=\"Lista de incidencias · TrainFyre\">")
                .contains("<meta property=\"og:description\" content=\"Las incidencias de hoy.\">")
                .contains("<body>App</body>")
                .doesNotContain("<title>TrainFyre</title>");
    }

    @Test
    void shouldShareAPageWithItsOwnTitleWhenItHasOne() {
        String html = pages.render("/", LIST.sharedAs("¿Hay incidencias en tu línea?"));

        assertThat(html)
                .contains("<title>Lista de incidencias · TrainFyre</title>")
                .contains("<meta property=\"og:title\" content=\"¿Hay incidencias en tu línea? · TrainFyre\">");
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://trainfyre.live", "https://trainfyre.live/"})
    void shouldGiveCompleteAddressesFromThePublicOne(String publicUrl) throws IOException {
        String html = new ClientPages(CLIENT, publicUrl).render("/incidencias", LIST);

        assertThat(html)
                .contains("<link rel=\"canonical\" href=\"https://trainfyre.live/incidencias\">")
                .contains("<meta property=\"og:url\" content=\"https://trainfyre.live/incidencias\">")
                .contains("<meta property=\"og:image\" content=\"https://trainfyre.live/og-image.jpg\">")
                .doesNotContain("noindex");
    }

    @Test
    void shouldAskSearchEnginesToLeaveOutAHiddenPageWithoutAnOfficialAddress() {
        String html = pages.render("/acceso", PageMetadata.hidden("Acceso", "Entra en tu cuenta."));

        assertThat(html).contains("<meta name=\"robots\" content=\"noindex\">").doesNotContain("canonical");
    }

    @Test
    void shouldTellTheNameOfTheSiteOnlyInTheHomePage() {
        assertThat(pages.render("/", LIST)).contains("<script type=\"application/ld+json\">{\"@context\":\"https://schema.org\","
                + "\"@type\":\"WebSite\",\"name\":\"TrainFyre\",\"url\":\"https://trainfyre.live/\"}</script>");
        assertThat(pages.render("/incidencias", LIST)).doesNotContain("ld+json");
    }

    @Test
    void shouldNotLetTheTextOfAnIncidenceWriteHtml() {
        PageMetadata hostile = PageMetadata.hidden(
                "</title><script>alert(1)</script>", "\"><img src=x onerror='alert(1)'> & $1");

        assertThat(pages.render("/incidencias/1", hostile))
                .contains("<title>&lt;/title&gt;&lt;script&gt;alert(1)&lt;/script&gt; · TrainFyre</title>")
                .contains("content=\"&quot;&gt;&lt;img src=x onerror=&#39;alert(1)&#39;&gt; &amp; $1\"")
                .doesNotContain("<script>", "<img");
    }

    @Test
    void shouldWriteTheTextsInOneLine() {
        assertThat(pages.render("/", PageMetadata.indexed(" Corte\n en  la línea ", "Desde\r\nhoy")))
                .contains("<title>Corte en la línea · TrainFyre</title>")
                .contains("content=\"Desde hoy\"");
    }

    @Test
    void shouldAnswerNotFoundWhenTheServerRunsWithoutTheClient() throws IOException {
        ClientPages empty = new ClientPages(new ClassPathResource("static/none.html"), "https://trainfyre.live");

        assertThatThrownBy(() -> empty.render("/", LIST)).isInstanceOf(ResponseStatusException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<title>TrainFyre</title><!-- /page -->", "<!-- page --><title>TrainFyre</title>"})
    void shouldAnswerNotFoundWhenTheClientHasNoPlaceForTheTexts(String html) throws IOException {
        ClientPages unmarked = new ClientPages(new ByteArrayResource(html.getBytes(StandardCharsets.UTF_8)), "https://trainfyre.live");

        assertThatThrownBy(() -> unmarked.render("/", LIST)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void shouldNotStartWithAPublicAddressThatIsNotOne() {
        assertThatThrownBy(() -> new ClientPages(CLIENT, "https://trainfyre.live\"><script>"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
