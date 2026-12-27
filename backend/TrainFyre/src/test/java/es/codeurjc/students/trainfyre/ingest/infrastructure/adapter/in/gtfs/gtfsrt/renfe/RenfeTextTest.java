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
                Arguments.of("the Spanish half after a full stop and a single slash",
                        "Tren batzuk atzerapenarekin ibiliko dira. / Subsanada la incidencia, los trenes irán recuperando sus frecuencias.",
                        "Subsanada la incidencia, los trenes irán recuperando sus frecuencias."),
                Arguments.of("a slash between two names is not a bilingual text",
                        "Obras entre Murcia / Alicante y Elche.", "Obras entre Murcia / Alicante y Elche."),
                Arguments.of("a test of the provider", "Prueba", ""),
                Arguments.of("a test of the provider with other words", "PRUEBAS.", ""),
                Arguments.of("a notice about tests is not a test", "Pruebas de carga en el viaducto.", "Pruebas de carga en el viaducto."),
                Arguments.of("an address with two slashes is not a bilingual text",
                        "Más información: https://www.renfe.com/avisos", "Más información: https://www.renfe.com/avisos"),
                Arguments.of("a trailing mark and repeated spaces", "Estación   cerrada temporalmente(-)", "Estación cerrada temporalmente"),
                Arguments.of("letters whose accent is a separate character", "Circulacio\u0301n normalizada.", "Circulaci\u00f3n normalizada."),
                Arguments.of("hard spaces", "Tren\u00a0 con\u00a0retraso.", "Tren con retraso."),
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

    static Stream<Arguments> textsThatStartWithTheirReasonAndTheirTitle() {
        return Stream.of(
                Arguments.of("only the reason, so the title is what happens",
                        "Debido a una incidencia. Los trenes de las 06:07/08:52h hoy no prestan servicio.",
                        "Los trenes de las 06:07/08:52h hoy no prestan servicio"),
                Arguments.of("only the reason, before a train",
                        "Debido a un reajuste del servicio. Tren con salida a las 15:09h de la estación de Atocha hoy no circula.",
                        "Tren de las 15:09 de Atocha hoy no circula"),
                Arguments.of("the reason and what happens in the same sentence",
                        "Debido a una incidencia, los trenes sufren demoras. Sentimos las molestias.",
                        "Debido a una incidencia, los trenes sufren demoras"),
                Arguments.of("nothing else than the reason", "Debido a una incidencia.", "Debido a una incidencia")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("textsThatStartWithTheirReasonAndTheirTitle")
    void shouldTitleWithWhatHappensAndNotOnlyWithItsReason(String scenario, String text, String title) {
        assertThat(RenfeText.title(text, Severity.MODERATE, 140)).isEqualTo(title);
    }

    static Stream<Arguments> textsOfTrainsAndTheirTitle() {
        return Stream.of(
                Arguments.of("its departure, origin and destination in few words",
                        "Tren con salida prevista a las 12:50h de la estación de València Nord con destino Castelló, hoy no circula. Incidencia operativa.",
                        "Tren de las 12:50 de València Nord a Castelló, hoy no circula"),
                Arguments.of("without the line, which is already a badge",
                        "Línea C-1 Tren con salida a las 08:27h de la estación de LORA DEL RIO y con destino UTRERA, efectúa dicha salida con una demora de 16 minutos. Sentimos las molestias.",
                        "Tren de las 08:27 de LORA DEL RIO a UTRERA, efectúa dicha salida con una demora de 16 minutos"),
                Arguments.of("the line stuck to the train",
                        "Línea C-1Tren con salida a las 13:56h de la estación de CÁDIZ y con destino JEREZ DE LA FRONTERA, circula con una demora de 15 minutos.",
                        "Tren de las 13:56 de CÁDIZ a JEREZ DE LA FRONTERA, circula con una demora de 15 minutos"),
                Arguments.of("a circular train without origin",
                        "Línea C-4 Tren circular con salida a las 15:32 h y con destino SEVILLA SANTA JUSTA efectuará su salida con una demora aproximada de 15 minutos.",
                        "Tren circular de las 15:32 a SEVILLA SANTA JUSTA efectuará su salida con una demora aproximada de 15 minutos"),
                Arguments.of("a circular train without destination",
                        "Tren circular con salida a las 16:01h de la estación de SEVILLA SANTA JUSTA, no presta servicio.",
                        "Tren circular de las 16:01 de SEVILLA SANTA JUSTA, no presta servicio"),
                Arguments.of("a station without its preposition",
                        "Tren con salida prevista a las 06:45h de la estación Murcia del Carmen con destino Alacant-Terminal, circula con retraso.",
                        "Tren de las 06:45 de Murcia del Carmen a Alacant-Terminal, circula con retraso"),
                Arguments.of("a train that starts later",
                        "Debido a causas operativas, tren con salida a las 14:52h de la estación de Irun iniciará su recorrido con 15 minutos de retraso.",
                        "Debido a causas operativas, tren de las 14:52 de Irun iniciará su recorrido con 15 minutos de retraso"),
                Arguments.of("a train in the middle of the sentence",
                        "Los viajeros del tren con salida a las 12:17h de la estación de BENACAZÓN y con destino DOS HERMANAS, deben hacer transbordo.",
                        "Los viajeros del tren de las 12:17 de BENACAZÓN a DOS HERMANAS, deben hacer transbordo"),
                Arguments.of("a train said in another way is left as it is",
                        "Tren con salida de Príncipe Pio a las 15:09h y destino Las Rozas hoy no circula.",
                        "Tren con salida de Príncipe Pio a las 15:09h y destino Las Rozas hoy no circula")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("textsOfTrainsAndTheirTitle")
    void shouldTitleATrainWithWhatHappensToIt(String scenario, String text, String title) {
        assertThat(RenfeText.title(text, Severity.MODERATE, 140)).isEqualTo(title);
    }

    static Stream<Arguments> textsWithALineLabelAndTheirTitle() {
        return Stream.of(
                Arguments.of("a label with a hash", "Línea C3# Avería entre Loriguilla y Cheste.", "Avería entre Loriguilla y Cheste"),
                Arguments.of("a label without any mark", "Línea C-2 Avería en la señalización.", "Avería en la señalización"),
                Arguments.of("the line as the subject of the sentence", "Línea C-9 cortada por nieve.", "Línea C-9 cortada por nieve")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("textsWithALineLabelAndTheirTitle")
    void shouldTitleWithoutTheLabelOfTheLineOnlyWhenTheSentenceStartsAfterIt(String scenario, String text, String title) {
        assertThat(RenfeText.title(text, Severity.MODERATE, 140)).isEqualTo(title);
    }

    @Test
    void shouldNotEndTheTitleAtAnAbbreviation() {
        String text = "Tren 18131 Barcelona-Est. de França 16:15 h- Tortosa 19:03 h, circula con una demora de 25 minutos. Incidencia operativa.";

        assertThat(RenfeText.title(text, Severity.MODERATE, 140))
                .isEqualTo("Tren 18131 Barcelona-Est. de França 16:15 h- Tortosa 19:03 h, circula con una demora de 25 minutos");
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
