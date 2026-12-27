package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TranslatedString.Translation;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.RenfeAlertMapping;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.alertWith;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.translated;
import static org.assertj.core.api.Assertions.assertThat;

class RenfeAlertMappingTest {

    private static final Instant NOW = Instant.parse("2026-12-04T11:25:00Z");
    private static final Instant STARTED = Instant.parse("2026-12-03T08:00:00Z");
    private static final String WORKS_TEXT =
            "Por obras de mejora en la infraestructura, los trenes no prestarán servicio entre Villaverde Alto y Atocha.";
    private static final String FEED_URL = "https://renfe.test/alerts.pb";

    private final RenfeAlertMapping mapping = mappingAt(NOW);

    private static RenfeAlertMapping mappingAt(Instant now) {
        return new RenfeAlertMapping(Clock.fixed(now, ZoneOffset.UTC), FEED_URL);
    }

    private static Alert.Builder alert(String text, String... routeIds) {
        Alert.Builder alert = alertWith(text, STARTED.getEpochSecond());
        Arrays.stream(routeIds).forEach(routeId -> alert.addInformedEntity(EntitySelector.newBuilder().setRouteId(routeId)));

        return alert;
    }

    private List<IncidenceReported> translate(Alert.Builder alert) {
        return mapping.toReports("AVISO_1", alert.build());
    }

    private IncidenceReported single(Alert.Builder alert) {
        List<IncidenceReported> reports = translate(alert);
        assertThat(reports).hasSize(1);
        return reports.getFirst();
    }

    @Test
    void shouldBeTheRenfeProviderReadingTheProtobufFeedOfTheGivenUrl() {
        assertThat(mapping.provider()).isEqualTo("renfe");
        assertThat(mapping.feedUri()).isEqualTo(URI.create(FEED_URL));
    }

    @Test
    void shouldReportWithTheRenfeProviderTheIdOfTheAlertAndTheNucleusAsMap() {
        IncidenceReported report = single(alert(WORKS_TEXT, "10T0017C5"));

        assertThat(report.provider()).isEqualTo("renfe");
        assertThat(report.externalId()).isEqualTo("AVISO_1");
        assertThat(report.affectedNetwork().mapExternalId()).isEqualTo("10");
        assertThat(report.affectedNetwork().lineExternalIds()).containsExactly("C5");
    }

    static Stream<Arguments> routesAndTheirLines() {
        return Stream.of(
                Arguments.of("both directions of a line count once", List.of("10T0017C5", "10T0018C5"), List.of("C5")),
                Arguments.of("a lowercase variant belongs to its line", List.of("10T0013C4a", "10T0015C4b", "10T0011C4"), List.of("C4")),
                Arguments.of("several lines keep their order of appearance", List.of("10T0007C3", "10T0017C5", "10T0008C3"), List.of("C3", "C5")),
                Arguments.of("regional lines keep their letters", List.of("51T0048RL4"), List.of("RL4")),
                Arguments.of("routes that do not follow the format are ignored", List.of("???", "10T0017C5"), List.of("C5"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("routesAndTheirLines")
    void shouldDeduceTheLinesFromTheRoutes(String scenario, List<String> routeIds, List<String> expectedLines) {
        IncidenceReported report = single(alert(WORKS_TEXT, routeIds.toArray(String[]::new)));

        assertThat(report.affectedNetwork().lineExternalIds()).containsExactlyElementsOf(expectedLines);
    }

    @Test
    void shouldReportOneIncidenceForEachNucleusWithADifferentExternalId() {
        List<IncidenceReported> reports = translate(alert(WORKS_TEXT, "10T0017C5", "30T0036C3", "10T0018C5"));

        assertThat(reports).extracting(report -> report.affectedNetwork().mapExternalId()).containsExactly("10", "30");
        assertThat(reports).extracting(IncidenceReported::externalId).containsExactly("AVISO_1/10", "AVISO_1/30");
    }

    @Test
    void shouldReportNothingWhenNoRouteIsUsable() {
        assertThat(translate(alert(WORKS_TEXT))).isEmpty();
        assertThat(translate(alert(WORKS_TEXT, "???"))).isEmpty();
    }

    @Test
    void shouldReportNothingWhenTheAlertInformsOnlyAboutStops() {
        Alert.Builder alert = alertWith(WORKS_TEXT, STARTED.getEpochSecond())
                .addInformedEntity(EntitySelector.newBuilder().setStopId("10200"));

        assertThat(translate(alert)).isEmpty();
    }

    @Test
    void shouldReportNothingWhenTheAlertHasNoStart() {
        Alert.Builder withoutPeriod = alert(WORKS_TEXT, "10T0017C5").clearActivePeriod();

        assertThat(translate(withoutPeriod)).isEmpty();
    }

    @Test
    void shouldReportNothingWhenTheAlertHasNoId() {
        assertThat(mapping.toReports("", alert(WORKS_TEXT, "10T0017C5").build())).isEmpty();
    }

    @Test
    void shouldReportNothingWhenTheAlertHasNoText() {
        assertThat(translate(alert("   ", "10T0017C5"))).isEmpty();
        assertThat(translate(alert(WORKS_TEXT, "10T0017C5").clearDescriptionText())).isEmpty();
    }

    @Test
    void shouldReportNothingWhenTheAlertIsATestOfTheProvider() {
        assertThat(mapping.toReports("AVISO_1", alert("Prueba", "10T0017C5").build())).isEmpty();
    }

    @Test
    void shouldTakeTheFirstTranslationOfTheDescription() {
        Alert.Builder alert = alert("Texto en castellano", "10T0017C5");
        alert.getDescriptionTextBuilder().addTranslation(
                Translation.newBuilder().setText("Text en català").setLanguage("ca"));

        assertThat(single(alert).description().summary()).isEqualTo("Texto en castellano");
    }

    @Test
    void shouldFallBackToTheHeaderWhenTheAlertHasNoDescription() {
        Alert.Builder alert = alert(WORKS_TEXT, "10T0017C5").clearDescriptionText().setHeaderText(translated("Servicio suspendido por huelga."));

        assertThat(single(alert).description().summary()).isEqualTo("Servicio suspendido por huelga.");
    }

    static Stream<Arguments> textsAndTheirClassification() {
        return Stream.of(
                Arguments.of("works that stop the trains",
                        WORKS_TEXT, Severity.HIGH, Cause.MAINTENANCE),
                Arguments.of("service suspended by a strike",
                        "Servicio suspendido por huelga de maquinistas.", Severity.HIGH, Cause.STRIKE),
                Arguments.of("circulation interrupted by weather",
                        "Interrupción de la circulación por temporal de viento.", Severity.HIGH, Cause.WEATHER),
                Arguments.of("delays because of a technical failure",
                        "Retrasos de 15 minutos por avería de un tren.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a strike announced without interruption",
                        "Huelga convocada el próximo lunes.", Severity.MODERATE, Cause.STRIKE),
                Arguments.of("works that do not stop the trains",
                        "Obras en la estación: el ascensor permanecerá cerrado.", Severity.LOW, Cause.MAINTENANCE),
                Arguments.of("temporarily closed is not a weather problem",
                        "Debido a las obras, los aseos permanecerán temporalmente cerrados.", Severity.LOW, Cause.MAINTENANCE),
                Arguments.of("a lift out of service is a minor problem",
                        "Ascensor de la estación de Majadahonda fuera de servicio por avería.", Severity.LOW, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a bus plan replacing the trains",
                        "Plan alternativo de transporte por carretera por obras de Adif.", Severity.HIGH, Cause.MAINTENANCE),
                Arguments.of("no rail service because of works",
                        "Sin servicio ferroviario por obras en el entorno de Montcada.", Severity.HIGH, Cause.MAINTENANCE),
                Arguments.of("a long delay caused by a technical failure",
                        "Tren con salida a las 15:03h circula con una demora de 17 minutos por avería.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a short delay of a train",
                        "Tren con salida a las 15:32h con 10 minutos de retraso. Incidencia causada por el tren precedente.", Severity.LOW, Cause.OTHER),
                Arguments.of("a single train that does not run",
                        "Tren con salida prevista a las 12:50h de la estación de València Nord con destino Castelló, hoy no circula. Incidencia operativa.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("a single train said with other words",
                        "Línea C-2 Tren con salida a las 18:38h de la estación de ÁLORA no presta servicio. Viajeros encaminados a la siguiente circulación.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("a single train in part of its route",
                        "Tren circular con salida a las 16:01h no presta servicio entre las estaciones de BRENES y UTRERA. Avería técnica.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a single train given by its number and replaced by a bus",
                        "Tren 35520 Puigcerdà 07:51 - La Garriga 10:36 hoy no circula. Se establece transporte alternativo por carretera.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("a single train after its reason",
                        "Debido a un reajuste del servicio. Tren con salida de Príncipe Pio a las 15:09h hoy, no circula.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("an interrupted section that also names a train",
                        "Circulación interrumpida entre Altafulla y Sant Vicenç de Calders. El tren con salida a las 14:10h no circula.", Severity.HIGH, Cause.OTHER),
                Arguments.of("trains that will not run, with the accent as a separate character",
                        "Los trenes no prestara\u0301n servicio entre Atocha y Sol.", Severity.HIGH, Cause.OTHER),
                Arguments.of("a line that does not run",
                        "La línea C9 no presta servicio.", Severity.HIGH, Cause.OTHER),
                Arguments.of("a delay with no minutes given",
                        "Tren con salida a las 15:30h efectuará su salida con unos minutos de demora.", Severity.LOW, Cause.OTHER),
                Arguments.of("a section served by another line",
                        "Circulación ferroviaria entre Lleida y Manresa. El tramo entre Manresa y Terrassa se realiza mediante los servicios de la línea R4.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("a modified service because of works",
                        "Por obras de Adif, se modifica temporalmente el servicio de la línea R2.", Severity.MODERATE, Cause.MAINTENANCE),
                Arguments.of("a failure that has been solved is only a notice",
                        "Línea C3# Avería de la infraestructura entre Loriguilla y Cheste ha sido solucionada.", Severity.INFORMATIONAL, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a circulation that is back to normal",
                        "Circulación normalizada.", Severity.INFORMATIONAL, Cause.OTHER),
                Arguments.of("a circulation restored after the weather",
                        "Circulación ferroviaria restablecida entre Ripoll y Puigcerdà, una vez resuelta la avería por el temporal.", Severity.INFORMATIONAL, Cause.WEATHER),
                Arguments.of("a solved failure that still delays the trains",
                        "Subsanada la avería, algunos trenes circularán con retraso.", Severity.LOW, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a solved incidence at the start of the text",
                        "Subsanada la incidencia en la infraestructura entre Cuatro Vientos y Atocha. Los trenes recuperan sus frecuencias.", Severity.INFORMATIONAL, Cause.OTHER),
                Arguments.of("a solved incidence after the line and another sentence",
                        "Aviso a los viajeros. Línea C-5 Resuelta la avería en la señalización.", Severity.INFORMATIONAL, Cause.TECHNICAL_PROBLEM),
                Arguments.of("a service that waits for the failure to be solved",
                        "El servicio volverá una vez subsanada la avería.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
                Arguments.of("the station of Cuatro Vientos is not the weather",
                        "Debido a una incidencia en la estación de Cuatro Vientos, los trenes sufren demoras.", Severity.LOW, Cause.OTHER),
                Arguments.of("the wind at the station of Cuatro Vientos",
                        "Demoras en Cuatro Vientos por fuertes vientos.", Severity.LOW, Cause.WEATHER),
                Arguments.of("some trains given by their departures",
                        "Debido a una incidencia. Los trenes con origen Santurtzi y destino Bilbao - Abando de las 06:07/08:52/10:52h hoy no prestan servicio.", Severity.MODERATE, Cause.OTHER),
                Arguments.of("trains that do not run during some hours",
                        "Los trenes de las 08:00h a las 15:00h no prestarán servicio entre Atocha y Sol.", Severity.HIGH, Cause.OTHER),
                Arguments.of("trains that do not run from an hour on",
                        "Los trenes no prestarán servicio entre Atocha y Sol a partir de las 10:00h.", Severity.HIGH, Cause.OTHER),
                Arguments.of("trains that stop running before an hour",
                        "Los trenes que salgan después de las 22:00h no prestarán servicio.", Severity.HIGH, Cause.OTHER),
                Arguments.of("a solved section while another one is still interrupted",
                        "Circulación restablecida entre Ripoll y Vic. Sigue interrumpida entre Vic y Manlleu.", Severity.HIGH, Cause.OTHER),
                Arguments.of("a failure that has not been solved yet",
                        "La avería en la señalización aún no ha sido solucionada.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
                Arguments.of("new timetables are only a notice",
                        "Entran en vigor nuevos horarios a partir del 30 de noviembre.", Severity.INFORMATIONAL, Cause.OTHER),
                Arguments.of("a notice with no known cause",
                        "Los aseos públicos de la estación permanecerán cerrados.", Severity.INFORMATIONAL, Cause.OTHER)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("textsAndTheirClassification")
    void shouldDeduceTheSeverityAndTheCauseFromTheWordsOfTheText(String scenario, String text, Severity severity, Cause cause) {
        IncidenceReported report = single(alert(text, "10T0017C5"));

        assertThat(report.classification().severity()).isEqualTo(severity);
        assertThat(report.classification().cause()).isEqualTo(cause);
    }

    @Test
    void shouldStartWhenTheAlertStartsInMadridTime() {
        IncidenceReported report = single(alert(WORKS_TEXT, "10T0017C5"));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(STARTED);
        assertThat(report.occurrence().timestamp().getZone()).isEqualTo(ZoneId.of("Europe/Madrid"));
    }

    @Test
    void shouldKeepAnOngoingAlertActiveUntilTwoHoursAfterTheCurrentHour() {
        IncidenceReported report = single(alert(WORKS_TEXT, "10T0017C5"));

        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T13:00:00Z"));
    }

    @Test
    void shouldNotChangeTheDurationWhileTheHourGoesBy() {
        Alert alert = alert(WORKS_TEXT, "10T0017C5").build();
        Duration early = mappingAt(Instant.parse("2026-12-04T11:01:00Z")).toReports("AVISO_1", alert).getFirst().occurrence().duration();
        Duration late = mappingAt(Instant.parse("2026-12-04T11:59:00Z")).toReports("AVISO_1", alert).getFirst().occurrence().duration();

        assertThat(early).isEqualTo(late);
    }

    @Test
    void shouldLastTwoHoursWhenTheAlertStartsInTheFuture() {
        Alert.Builder future = alertWith(WORKS_TEXT, Instant.parse("2026-12-06T08:00:00Z").getEpochSecond())
                .addInformedEntity(EntitySelector.newBuilder().setRouteId("10T0017C5"));

        assertThat(single(future).occurrence().duration()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void shouldKeepAnInformationalNoticeWithoutDatesActiveWhileItIsPublished() {
        IncidenceReported report = single(alert("Los aseos públicos permanecerán cerrados.", "10T0017C5"));

        assertThat(report.classification().severity()).isEqualTo(Severity.INFORMATIONAL);
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T13:00:00Z"));
    }

    @Test
    void shouldNameTheIncidenceWithTheFirstSentenceWithoutTheHashtag() {
        IncidenceReported report = single(alert("#MadC5 Servicio suspendido por huelga. Consulte alternativas en la web.", "10T0017C5"));

        assertThat(report.description().name()).isEqualTo("Servicio suspendido por huelga");
        assertThat(report.description().summary()).isEqualTo("Servicio suspendido por huelga. Consulte alternativas en la web.");
    }

    @Test
    void shouldShortenTheNameAndTheSummaryToWhatTheStorageAccepts() {
        String longText = "Servicio suspendido " + "por obras ".repeat(300);

        IncidenceReported report = single(alert(longText, "10T0017C5"));

        assertThat(report.description().name()).hasSizeBetween(130, 140).endsWith("…");
        assertThat(report.description().summary()).hasSizeBetween(1990, 2000).endsWith("…");
    }

    @Test
    void shouldKeepTheWholeTextWithItsLinkEvenWhenItIsLong() {
        String text = "Plan alternativo de transporte por carretera. " + "Consulte los horarios en su estación. ".repeat(18)
                + "Más información: https://www.renfe.com/es/es/grupo-renfe/comunicacion/renfe-al-dia/avisos/plan-alternativo-obras";

        assertThat(single(alert(text, "10T0017C5")).description().summary()).isEqualTo(text);
    }

    private static final String C3_TEXT = "#MadC3 Por obras de mejora en la infraestructura, del 5 al 8 de diciembre desde inicio de servicio hasta las 08:00h, "
            + "los trenes no prestarán servicio entre las estaciones de Villaverde Bajo y Chamartín.";
    private static final Instant C3_PUBLISHED = Instant.parse("2026-12-01T11:11:00Z");

    private List<IncidenceReported> translateAt(Instant now, String text, Instant published, String... routeIds) {
        Alert.Builder alert = alertWith(text, published.getEpochSecond());
        Arrays.stream(routeIds).forEach(routeId -> alert.addInformedEntity(EntitySelector.newBuilder().setRouteId(routeId)));

        return mappingAt(now).toReports("AVISO_1", alert.build());
    }

    private IncidenceReported c3At(String now) {
        return translateAt(Instant.parse(now), C3_TEXT, C3_PUBLISHED, "10T0007C3").getFirst();
    }

    @Test
    void shouldStartAnAnnouncedWorkWhenTheTextSaysAndNotWhenTheAlertWasPublished() {
        IncidenceReported report = c3At("2026-12-04T11:25:00Z");

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-05T04:00:00Z"));
        assertThat(report.occurrence().duration()).isEqualTo(Duration.ofHours(3));
    }

    @Test
    void shouldReportTheWindowThatIsHappeningWhileItLasts() {
        IncidenceReported report = c3At("2026-12-06T05:30:00Z");

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-06T04:00:00Z"));
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-06T07:00:00Z"));
    }

    @Test
    void shouldMoveToTheNextWindowWhenTheCurrentOneHasEnded() {
        IncidenceReported report = c3At("2026-12-05T09:00:00Z");

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-06T04:00:00Z"));
    }

    @Test
    void shouldKeepTheLastWindowWhenAllOfThemHaveEnded() {
        IncidenceReported report = c3At("2026-12-20T09:00:00Z");

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-08T04:00:00Z"));
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-08T07:00:00Z"));
    }

    static Stream<Arguments> momentsAndTheIdOfTheirWindow() {
        return Stream.of(
                Arguments.of("before the first window", "2026-12-04T11:25:00Z", "AVISO_1/2026-12-05"),
                Arguments.of("during a window", "2026-12-06T05:30:00Z", "AVISO_1/2026-12-06"),
                Arguments.of("when a window has just ended", "2026-12-06T07:00:00Z", "AVISO_1/2026-12-07"),
                Arguments.of("when all of them have ended", "2026-12-20T09:00:00Z", "AVISO_1/2026-12-08"));
    }

    @ParameterizedTest(name = "{0}: {2}")
    @MethodSource("momentsAndTheIdOfTheirWindow")
    void shouldGiveEachWindowItsOwnIdSoItDoesNotMoveThePreviousOne(String scenario, String now, String externalId) {
        assertThat(c3At(now).externalId()).isEqualTo(externalId);
    }

    @Test
    void shouldAddTheNucleusAndTheDayToTheIdOfAWindowThatAffectsSeveralNuclei() {
        List<IncidenceReported> reports = translateAt(NOW, C3_TEXT, C3_PUBLISHED, "10T0007C3", "30T0036C3");

        assertThat(reports).extracting(IncidenceReported::externalId)
                .containsExactly("AVISO_1/10/2026-12-05", "AVISO_1/30/2026-12-05");
    }

    static Stream<Arguments> textsAndTheirId() {
        return Stream.of(
                Arguments.of("without dates, which starts when it is published", WORKS_TEXT, "AVISO_1"),
                Arguments.of("that only says until when, which also starts when it is published",
                        "Hasta el 14 de diciembre los trenes no prestarán servicio entre Atocha y Sol.", "AVISO_1"),
                Arguments.of("that says when it starts",
                        "Por obras, a partir del 3 de diciembre los trenes no prestarán servicio entre Atocha y Sol.", "AVISO_1/2026-12-03"),
                Arguments.of("of a notice on a day",
                        "Entran en vigor nuevos horarios a partir del 30 de noviembre.", "AVISO_1/2026-11-30"));
    }

    @ParameterizedTest(name = "a text {0}: {2}")
    @MethodSource("textsAndTheirId")
    void shouldAddTheDayToTheIdOnlyWhenTheTextSaysIt(String scenario, String text, String externalId) {
        assertThat(translateAt(NOW, text, C3_PUBLISHED, "10T0017C5")).extracting(IncidenceReported::externalId)
                .containsExactly(externalId);
    }

    @Test
    void shouldLastAllTheDaysWhenTheTextLimitsNoHours() {
        String text = "#MadC5 Por obras, los días 5, 6, 7 y 8 de diciembre, los trenes no prestarán servicio entre las estaciones de Villaverde Alto y Atocha.";

        IncidenceReported report = translateAt(NOW, text, C3_PUBLISHED, "10T0017C5").getFirst();

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-04T23:00:00Z"));
        assertThat(report.occurrence().duration()).isEqualTo(Duration.ofDays(4));
    }

    @Test
    void shouldStartAnInformationalNoticeOnItsDayAndKeepItActiveWhenItDoesNotSayUntilWhen() {
        String text = "Entran en vigor nuevos horarios a partir del 30 de noviembre.";

        IncidenceReported report = translateAt(NOW, text, Instant.parse("2026-11-25T10:00:00Z"), "10T0017C5").getFirst();

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-11-29T23:00:00Z"));
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T13:00:00Z"));
        assertThat(report.occurrence().openEnded()).isTrue();
    }

    @Test
    void shouldLastAsLongAsItsDatesWhenAnInformationalNoticeAnnouncesThem() {
        String text = "Los días 5, 6, 7 y 8 de diciembre los aseos públicos de la estación permanecerán cerrados.";

        IncidenceReported report = translateAt(NOW, text, C3_PUBLISHED, "10T0017C5").getFirst();

        assertThat(report.classification().severity()).isEqualTo(Severity.INFORMATIONAL);
        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(Instant.parse("2026-12-04T23:00:00Z"));
        assertThat(report.occurrence().duration()).isEqualTo(Duration.ofDays(4));
    }

    static Stream<Arguments> textsAndWhetherTheirEndIsUnknown() {
        return Stream.of(
                Arguments.of("without dates", WORKS_TEXT, true),
                Arguments.of("that only says when it starts",
                        "Por obras, a partir del 3 de diciembre los trenes no prestarán servicio entre Atocha y Sol.", true),
                Arguments.of("with its days and hours", C3_TEXT, false),
                Arguments.of("that says until when",
                        "Hasta el 14 de diciembre los trenes no prestarán servicio entre Atocha y Sol.", false),
                Arguments.of("of a notice without dates", "Los aseos públicos permanecerán cerrados.", true));
    }

    @ParameterizedTest(name = "a text {0}: {2}")
    @MethodSource("textsAndWhetherTheirEndIsUnknown")
    void shouldBeOpenEndedOnlyWhenTheTextDoesNotSayWhenItEnds(String scenario, String text, boolean openEnded) {
        assertThat(single(alert(text, "10T0017C5")).occurrence().openEnded()).isEqualTo(openEnded);
    }

    @Test
    void shouldIgnoreTheHourOfADepartureWhenTheTextHasNoDates() {
        String text = "Línea C1. Tren con salida a las 15:30h con destino Cádiz efectuará su salida con 30 minutos de retraso.";

        IncidenceReported report = single(alert(text, "10T0017C5"));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(STARTED);
    }

    @Test
    void shouldNameAnInterruptionWithItsSectionAndSummarizeWithTheCleanText() {
        IncidenceReported report = c3At("2026-12-04T11:25:00Z");

        assertThat(report.description().name()).isEqualTo("Sin servicio entre Villaverde Bajo y Chamartín");
        assertThat(report.description().summary()).startsWith("Por obras de mejora").doesNotContain("#MadC3");
    }

    @Test
    void shouldPreferTheSpanishTranslation() {
        Alert.Builder alert = alert("Text en català", "10T0017C5");
        alert.getDescriptionTextBuilder().clearTranslation()
                .addTranslation(Translation.newBuilder().setText("Text in English").setLanguage("en"))
                .addTranslation(Translation.newBuilder().setText("Servicio suspendido por huelga.").setLanguage("es"));

        assertThat(single(alert).description().summary()).isEqualTo("Servicio suspendido por huelga.");
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfilesAsAPrimaryAdapter() {
        org.springframework.context.annotation.Profile profile = RenfeAlertMapping.class.getAnnotation(org.springframework.context.annotation.Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
        assertThat(RenfeAlertMapping.class).hasAnnotation(org.jmolecules.architecture.hexagonal.PrimaryAdapter.class);
    }
}
