package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.RenfeText;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeTextTest {

    static Stream<Arguments> rawTextsAndTheirCleanVersion() {
        return Stream.of(
                Arguments.of("a hashtag of the line", "#MadC5 Por obras, no hay servicio.", "Por obras, no hay servicio."),
                Arguments.of("a hashtag with the word line", "#Línea C3. Entran en vigor nuevos horarios.", "Entran en vigor nuevos horarios."),
                Arguments.of("an entity and a label", "&#128226; ACTUALIZACIÓN Línea C-4 Tren circular con demora.", "Línea C-4 Tren circular con demora."),
                Arguments.of("an attention label", "ATENCIÓN Línea C3: Por obras hay un plan alternativo.", "Línea C3: Por obras hay un plan alternativo."),
                Arguments.of("a line label before the sentence", "Línea C1. Tren con salida a las 15:00h con retraso.", "Tren con salida a las 15:00h con retraso."),
                Arguments.of("the Spanish half of a bilingual text",
                        "ABAROA. 2. trenbideko igogailua zerbitzuz kanpo daude. // ABAROA. Ascensor de vía 2 fuera de servicio.",
                        "ABAROA. Ascensor de vía 2 fuera de servicio."),
                Arguments.of("an address with two slashes is not a bilingual text",
                        "Más información: https://www.renfe.com/avisos", "Más información: https://www.renfe.com/avisos"),
                Arguments.of("a trailing mark and repeated spaces", "Estación   cerrada temporalmente(-)", "Estación cerrada temporalmente"),
                Arguments.of("nothing but a symbol", "&#128226;", "")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rawTextsAndTheirCleanVersion")
    void shouldCleanTheRawText(String scenario, String raw, String clean) {
        assertThat(RenfeText.clean(raw)).isEqualTo(clean);
    }

    @Test
    void shouldTitleAnInterruptionWithItsSection() {
        String text = "Por obras de mejora, del 5 al 8 de diciembre, los trenes no prestarán servicio entre las estaciones de Villaverde Bajo y Chamartín. Durante este tiempo habrá autobuses.";

        assertThat(RenfeText.title(text, Severity.HIGH, 100)).isEqualTo("Sin servicio entre Villaverde Bajo y Chamartín");
    }

    @Test
    void shouldTitleAnythingElseWithItsFirstSentence() {
        String text = "Retrasos entre Atocha y Sol. Consulte la web.";

        assertThat(RenfeText.title(text, Severity.MODERATE, 100)).isEqualTo("Retrasos entre Atocha y Sol");
    }

    @Test
    void shouldTitleAnInterruptionWithItsFirstSentenceWhenItNamesNoSection() {
        assertThat(RenfeText.title("Servicio suspendido por huelga. Consulte alternativas.", Severity.HIGH, 100))
                .isEqualTo("Servicio suspendido por huelga");
    }

    @Test
    void shouldTitleASectionOnlyWhenItIsShortEnoughToBeAPlace() {
        String text = "Servicio ferroviario entre Lleida Pirineus - Les Borges Blanques y entre La Plana Picamoixons - Barcelona Estació de França. Servicio alternativo.";

        assertThat(RenfeText.title(text, Severity.HIGH, 100)).startsWith("Servicio ferroviario entre Lleida");
    }

    @Test
    void shouldAddTheSecondSentenceToATitleThatIsOnlyAStationName() {
        assertThat(RenfeText.title("ABAROA-SAN MIGUEL. Ascensor de vía 2 se encuentra fuera de servicio.", Severity.LOW, 100))
                .isEqualTo("ABAROA-SAN MIGUEL. Ascensor de vía 2 se encuentra fuera de servicio");
    }

    @Test
    void shouldShortenAtAWordWithAnEllipsis() {
        String shortened = RenfeText.shorten("uno dos tres cuatro cinco", 15);

        assertThat(shortened).isEqualTo("uno dos tres…");
    }

    @Test
    void shouldNotShortenWhatFits() {
        assertThat(RenfeText.shorten("uno dos", 15)).isEqualTo("uno dos");
    }
}
