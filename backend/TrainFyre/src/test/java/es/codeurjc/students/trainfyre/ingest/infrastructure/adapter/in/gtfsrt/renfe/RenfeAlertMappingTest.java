package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TranslatedString.Translation;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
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

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsFeedFixtures.alertWith;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsFeedFixtures.translated;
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
    void shouldMakeInformationalNoticesInstantaneous() {
        IncidenceReported report = single(alert("Los aseos públicos permanecerán cerrados.", "10T0017C5"));

        assertThat(report.occurrence().duration()).isEqualTo(Duration.ZERO);
    }

    @Test
    void shouldNameTheIncidenceWithTheFirstSentenceWithoutTheHashtag() {
        IncidenceReported report = single(alert("#MadC5 Servicio suspendido por huelga. Consulte alternativas en la web.", "10T0017C5"));

        assertThat(report.description().name()).isEqualTo("Servicio suspendido por huelga");
        assertThat(report.description().summary()).isEqualTo("Servicio suspendido por huelga. Consulte alternativas en la web.");
    }

    @Test
    void shouldShortenTheNameAndTheSummaryToWhatTheStorageAccepts() {
        String longText = "Servicio suspendido " + "por obras ".repeat(60);

        IncidenceReported report = single(alert(longText, "10T0017C5"));

        assertThat(report.description().name()).hasSizeLessThanOrEqualTo(100).endsWith("…");
        assertThat(report.description().summary()).hasSizeLessThanOrEqualTo(255).endsWith("…");
    }
}
