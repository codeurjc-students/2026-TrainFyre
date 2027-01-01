package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import com.google.transit.realtime.GtfsRealtime.TranslatedString.Translation;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid.EmtMadridAlertMapping;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.translated;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmtMadridAlertMappingTest {

    private static final Instant NOW = Instant.parse("2026-12-04T11:25:00Z");
    private static final Instant STARTS = Instant.parse("2026-12-03T08:00:00Z");
    private static final Instant ENDS = Instant.parse("2026-12-10T08:00:00Z");
    private static final String HEADER = "Obras: Plaza de Jacinto Benavente. Afectadas 7 líneas de EMT.";
    private static final String DESCRIPTION =
            "Desde las 11:00 horas del 12 de noviembre, las líneas 6 y 26 tendrán retenciones por obras.";
    private static final String FEED_URL = "https://emt.test/servicealerts.pb";
    private static final String NOTICE = "157C9C60-1431-44C7-985A-E1781B45CFD1";

    private final EmtMadridAlertMapping mapping = new EmtMadridAlertMapping(Clock.fixed(NOW, ZoneOffset.UTC), FEED_URL);

    private static Alert.Builder alert(String... routeIds) {
        Alert.Builder alert = Alert.newBuilder()
                .setHeaderText(translated(HEADER))
                .setDescriptionText(translated(DESCRIPTION))
                .setCause(Alert.Cause.CONSTRUCTION)
                .setEffect(Alert.Effect.DETOUR)
                .addActivePeriod(period(STARTS, ENDS));
        Arrays.stream(routeIds).forEach(routeId -> alert.addInformedEntity(EntitySelector.newBuilder().setRouteId(routeId)));

        return alert;
    }

    private static TimeRange.Builder period(Instant start, Instant end) {
        return TimeRange.newBuilder().setStart(start.getEpochSecond()).setEnd(end.getEpochSecond());
    }

    private static TranslatedString text(String language, String text) {
        return TranslatedString.newBuilder()
                .addTranslation(Translation.newBuilder().setLanguage(language).setText(text))
                .build();
    }

    private List<IncidenceReported> translate(Alert.Builder alert) {
        return mapping.toReports("ALERT-6", alert.build());
    }

    private IncidenceReported single(Alert.Builder alert) {
        List<IncidenceReported> reports = translate(alert);
        assertThat(reports).hasSize(1);
        return reports.getFirst();
    }

    @Test
    void shouldBeTheEmtMadridProviderReadingTheProtobufFeedOfTheGivenUrl() {
        assertThat(mapping.provider()).isEqualTo("emt-madrid");
        assertThat(mapping.feedUri()).isEqualTo(URI.create(FEED_URL));
    }

    @Test
    void shouldReportWithTheEmtProviderTheIdOfTheAlertAndTheMadridMap() {
        IncidenceReported report = single(alert("006"));

        assertThat(report.provider()).isEqualTo("emt-madrid");
        assertThat(report.externalId()).isEqualTo("ALERT-6");
        assertThat(report.affectedNetwork().mapExternalId()).isEqualTo("madrid");
        assertThat(report.affectedNetwork().lineExternalIds()).containsExactly("006");
    }

    static Stream<Arguments> alertIdsAndTheirNotice() {
        String notice = "0b6f1d3e-4a5b-4c6d-8e7f-9a0b1c2d3e4f";

        return Stream.of(
                Arguments.of("a line with a letter, whose code is not the route id", notice + "-M1", notice),
                Arguments.of("a line without its leading zeros", notice + "-65", notice),
                Arguments.of("an id in upper case", notice.toUpperCase(Locale.ROOT) + "-N16", notice.toUpperCase(Locale.ROOT)),
                Arguments.of("a notice without a line", notice, notice),
                Arguments.of("an id with another format", "ALERT-6", "ALERT-6"));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("alertIdsAndTheirNotice")
    void shouldIdentifyTheIncidenceWithTheNoticeAndNotWithTheLineItIsRepeatedFor(String scenario, String alertId, String notice) {
        assertThat(mapping.toReports(alertId, alert("601").build())).extracting(IncidenceReported::externalId).containsExactly(notice);
    }

    static Stream<Arguments> routesAndTheirLines() {
        return Stream.of(
                Arguments.of("a repeated route counts once", List.of("006", "006"), List.of("006")),
                Arguments.of("several routes keep their order of appearance", List.of("026", "006", "N22"), List.of("026", "006", "N22")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("routesAndTheirLines")
    void shouldReportTheRoutesTheAlertInformsAboutAsLines(String scenario, List<String> routeIds, List<String> lines) {
        assertThat(single(alert(routeIds.toArray(String[]::new))).affectedNetwork().lineExternalIds())
                .containsExactlyElementsOf(lines);
    }

    @Test
    void shouldNameTheIncidenceWithTheHeaderAndSummarizeItWithTheDescription() {
        IncidenceReported report = single(alert("006"));

        assertThat(report.description().name()).isEqualTo("Obras: Plaza de Jacinto Benavente");
        assertThat(report.description().summary()).isEqualTo(DESCRIPTION);
    }

    static Stream<Arguments> languages() {
        return Stream.of(
                Arguments.of("the Spanish translation over the others",
                        TranslatedString.newBuilder()
                                .addTranslation(Translation.newBuilder().setLanguage("en").setText("Works"))
                                .addTranslation(Translation.newBuilder().setLanguage("es").setText("Obras"))
                                .build(), "Obras"),
                Arguments.of("the first translation if there is none in Spanish", text("en", "Works"), "Works"),
                Arguments.of("the text without HTML entities", text("es", "Desv&iacute;o en la calle&nbsp;Mayor"), "Desvío en la calle Mayor"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("languages")
    void shouldReadTheHeaderFromTheBestTranslation(String scenario, TranslatedString header, String name) {
        assertThat(single(alert("006").setHeaderText(header)).description().name()).isEqualTo(name);
    }

    @ParameterizedTest(name = "«{0}» is named «{1}»")
    @CsvSource({
            "Obras: Marianistas. Afectadas 3 líneas de EMT., Obras: Marianistas",
            "Obras: Calle Ciclón. Afectada línea 105 de EMT., Obras: Calle Ciclón",
            "Huelga. Afectadas todas las líneas de EMT., Huelga",
            "Gran Vía. Afectadas 12 líneas de EMT, Gran Vía",
            "CORTE EN SOL. AFECTADAS 3 LÍNEAS DE EMT., CORTE EN SOL",
            "Sol. Afectadas 3 li\u0301neas de EMT., Sol"})
    void shouldLeaveOutOfTheNameTheLinesThatEmtCountsAtTheEnd(String header, String name) {
        assertThat(single(alert("006").setHeaderText(translated(header))).description().name()).isEqualTo(name);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Manifestación en Sol",
            "Afectadas 3 líneas de EMT.",
            "Afectadas 3 líneas de EMT. Desvío por obras",
            "Obras en Sol (afectadas 3 líneas de EMT)",
            "Desafectadas 3 líneas de EMT.",
            "Corte. Afectadas todas las líneas de la zona afectada.",
            "Zona afectada por obras"})
    void shouldKeepTheWholeHeaderWhenItSaysSomethingElse(String header) {
        assertThat(single(alert("006").setHeaderText(translated(header))).description().name()).isEqualTo(header);
    }

    @Test
    void shouldSummarizeWithTheHeaderWhenTheAlertHasNoDescription() {
        IncidenceReported report = single(alert("006").clearDescriptionText());

        assertThat(report.description().summary()).isEqualTo(HEADER);
    }

    @Test
    void shouldNameWithTheStartOfTheDescriptionWhenTheAlertHasNoHeader() {
        IncidenceReported report = single(alert("006").clearHeaderText());

        assertThat(report.description().name()).isEqualTo(DESCRIPTION);
    }

    @Test
    void shouldShortenAtAWordTheNameAndTheSummaryThatAreTooLong() {
        String longText = "Desvío ".repeat(400).strip();

        IncidenceReported report = single(alert("006").setHeaderText(translated(longText)).setDescriptionText(translated(longText)));

        assertThat(report.description().name()).hasSizeLessThanOrEqualTo(100).endsWith("…");
        assertThat(report.description().summary()).hasSizeBetween(1990, 2000).endsWith("…");
    }

    @Test
    void shouldTakeTheStartAndTheDurationFromTheActivePeriod() {
        IncidenceReported report = single(alert("006"));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(STARTS);
        assertThat(report.occurrence().duration()).isEqualTo(Duration.between(STARTS, ENDS));
        assertThat(report.occurrence().openEnded()).isFalse();
        assertThat(report.occurrence().timestamp().getZone()).isEqualTo(ZoneId.of("Europe/Madrid"));
    }

    @Test
    void shouldTakeTheActivePeriodThatIsRunningWhenThereAreSeveral() {
        Instant secondStart = Instant.parse("2026-12-04T10:00:00Z");
        Instant secondEnd = Instant.parse("2026-12-04T14:00:00Z");

        IncidenceReported report = single(alert("006").clearActivePeriod()
                .addActivePeriod(period(STARTS, Instant.parse("2026-12-03T12:00:00Z")))
                .addActivePeriod(period(secondStart, secondEnd))
                .addActivePeriod(period(Instant.parse("2026-12-08T10:00:00Z"), Instant.parse("2026-12-08T14:00:00Z"))));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(secondStart);
        assertThat(report.occurrence().duration()).isEqualTo(Duration.ofHours(4));
    }

    @Test
    void shouldTakeTheNextActivePeriodWhenNoneIsRunning() {
        Instant nextStart = Instant.parse("2026-12-08T10:00:00Z");

        IncidenceReported report = single(alert("006").clearActivePeriod()
                .addActivePeriod(period(STARTS, Instant.parse("2026-12-03T12:00:00Z")))
                .addActivePeriod(period(nextStart, Instant.parse("2026-12-08T14:00:00Z"))));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(nextStart);
    }

    @Test
    void shouldTakeTheLastActivePeriodWhenAllHaveEnded() {
        Instant lastStart = Instant.parse("2026-12-03T15:00:00Z");

        IncidenceReported report = single(alert("006").clearActivePeriod()
                .addActivePeriod(period(STARTS, Instant.parse("2026-12-03T12:00:00Z")))
                .addActivePeriod(period(lastStart, Instant.parse("2026-12-03T18:00:00Z"))));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(lastStart);
        assertThat(report.occurrence().duration()).isEqualTo(Duration.ofHours(3));
    }

    @Test
    void shouldBeOpenEndedAndStayActiveUntilTwoHoursAfterTheCurrentHourWhenThePeriodHasNoEnd() {
        IncidenceReported report = single(alert("006").clearActivePeriod()
                .addActivePeriod(TimeRange.newBuilder().setStart(STARTS.getEpochSecond())));

        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T13:00:00Z"));
        assertThat(report.occurrence().openEnded()).isTrue();
    }

    static Stream<Arguments> textsAndWhetherTheirEndIsUnknown() {
        return Stream.of(
                Arguments.of("Desde las 11:00 horas del 12 de noviembre a fin de obras, las líneas 6 y 26 tendrán retenciones.", true),
                Arguments.of("Del 18 de diciembre a FIN DE LAS OBRAS, la línea 32 modifica su itinerario.", true),
                Arguments.of("El 30 de diciembre, de 20:00 horas a fin de evento, la línea 2 se desvía.", false),
                Arguments.of("El 26 de diciembre, de 23:00 horas a fin de servicio, la línea 30 se desvía.", false),
                Arguments.of("La línea 65 vuelve a su parada habitual por finalización de obras.", false));
    }

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("textsAndWhetherTheirEndIsUnknown")
    void shouldNotTakeTheEndOfThePeriodAsAnnouncedWhenTheTextSaysUntilTheEndOfTheWorks(String text, boolean openEnded) {
        IncidenceReported report = single(alert("006").setDescriptionText(translated(text)));

        assertThat(report.occurrence().openEnded()).isEqualTo(openEnded);
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(openEnded ? Instant.parse("2026-12-04T13:00:00Z") : ENDS);
    }

    static Stream<Arguments> effectsAndTheirSeverity() {
        return Stream.of(
                Arguments.of(Alert.Effect.NO_SERVICE, Severity.HIGH),
                Arguments.of(Alert.Effect.REDUCED_SERVICE, Severity.MODERATE),
                Arguments.of(Alert.Effect.SIGNIFICANT_DELAYS, Severity.MODERATE),
                Arguments.of(Alert.Effect.DETOUR, Severity.MODERATE),
                Arguments.of(Alert.Effect.MODIFIED_SERVICE, Severity.MODERATE),
                Arguments.of(Alert.Effect.STOP_MOVED, Severity.LOW),
                Arguments.of(Alert.Effect.ACCESSIBILITY_ISSUE, Severity.LOW),
                Arguments.of(Alert.Effect.OTHER_EFFECT, Severity.LOW),
                Arguments.of(Alert.Effect.UNKNOWN_EFFECT, Severity.LOW),
                Arguments.of(Alert.Effect.ADDITIONAL_SERVICE, Severity.INFORMATIONAL),
                Arguments.of(Alert.Effect.NO_EFFECT, Severity.INFORMATIONAL));
    }

    @ParameterizedTest(name = "{0} is {1}")
    @MethodSource("effectsAndTheirSeverity")
    void shouldDeduceTheSeverityFromTheEffect(Alert.Effect effect, Severity severity) {
        assertThat(single(alert("006").setEffect(effect)).classification().severity()).isEqualTo(severity);
    }

    @Test
    void shouldKeepTheAnnouncedDurationOfAnInformationalAlert() {
        IncidenceReported report = single(alert("006").setEffect(Alert.Effect.ADDITIONAL_SERVICE));

        assertThat(report.occurrence().timestamp().toInstant()).isEqualTo(STARTS);
        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(ENDS);
    }

    static Stream<Arguments> informationalAlertsWithoutAKnownEnd() {
        return Stream.of(
                Arguments.of("without the end of the period", alert("006").clearActivePeriod()
                        .addActivePeriod(TimeRange.newBuilder().setStart(STARTS.getEpochSecond()))),
                Arguments.of("until the end of the works", alert("006")
                        .setDescriptionText(translated("Servicio especial desde el 3 de diciembre a fin de obras."))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("informationalAlertsWithoutAKnownEnd")
    void shouldKeepAnInformationalAlertWithoutAKnownEndActiveWhileItIsPublished(String scenario, Alert.Builder alert) {
        IncidenceReported report = single(alert.setEffect(Alert.Effect.NO_EFFECT));

        assertThat(report.occurrence().endsAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T13:00:00Z"));
        assertThat(report.occurrence().openEnded()).isTrue();
    }

    static Stream<Arguments> causesAndTheirCause() {
        return Stream.of(
                Arguments.of(Alert.Cause.CONSTRUCTION, Cause.MAINTENANCE),
                Arguments.of(Alert.Cause.MAINTENANCE, Cause.MAINTENANCE),
                Arguments.of(Alert.Cause.TECHNICAL_PROBLEM, Cause.TECHNICAL_PROBLEM),
                Arguments.of(Alert.Cause.STRIKE, Cause.STRIKE),
                Arguments.of(Alert.Cause.WEATHER, Cause.WEATHER),
                Arguments.of(Alert.Cause.MEDICAL_EMERGENCY, Cause.MEDICAL_EMERGENCY),
                Arguments.of(Alert.Cause.POLICE_ACTIVITY, Cause.POLICE_ACTION),
                Arguments.of(Alert.Cause.HOLIDAY, Cause.HOLIDAY),
                Arguments.of(Alert.Cause.ACCIDENT, Cause.OTHER),
                Arguments.of(Alert.Cause.DEMONSTRATION, Cause.OTHER),
                Arguments.of(Alert.Cause.OTHER_CAUSE, Cause.OTHER),
                Arguments.of(Alert.Cause.UNKNOWN_CAUSE, Cause.OTHER));
    }

    @ParameterizedTest(name = "{0} is {1}")
    @MethodSource("causesAndTheirCause")
    void shouldDeduceTheCauseFromTheCauseOfTheAlert(Alert.Cause cause, Cause expected) {
        assertThat(single(alert("006").setCause(cause)).classification().cause()).isEqualTo(expected);
    }

    @Test
    void shouldStartWhenTheNoticeIsFirstReadIfItsPeriodEndsBeforeItStarts() {
        Instant start = Instant.parse("2027-01-03T20:00:00Z");
        Instant end = Instant.parse("2026-12-06T01:00:00Z");
        Alert alert = alert("006").clearActivePeriod().addActivePeriod(period(start, end)).build();
        Clock clock = mock(Clock.class);
        EmtMadridAlertMapping readings = new EmtMadridAlertMapping(clock, FEED_URL);

        when(clock.instant()).thenReturn(NOW);
        Occurrence first = readings.toReports(NOTICE + "-6", alert).getFirst().occurrence();
        when(clock.instant()).thenReturn(NOW.plusSeconds(60));
        Occurrence next = readings.toReports(NOTICE + "-26", alert).getFirst().occurrence();

        assertThat(first).isEqualTo(new Occurrence(NOW.atZone(ZoneId.of("Europe/Madrid")), Duration.between(NOW, end)));
        assertThat(next).isEqualTo(first);
    }

    static Stream<Arguments> alertsToSkip() {
        return Stream.of(
                Arguments.of("that ends before it starts and is already over", alert("006").clearActivePeriod()
                        .addActivePeriod(period(STARTS, STARTS.minusSeconds(60)))),
                Arguments.of("without informed routes", alert()),
                Arguments.of("that informs only about a stop", alert().addInformedEntity(EntitySelector.newBuilder().setStopId("1234"))),
                Arguments.of("without header or description", alert("006").clearHeaderText().clearDescriptionText()),
                Arguments.of("with a blank text", alert("006").setHeaderText(translated("  ")).setDescriptionText(translated(" "))),
                Arguments.of("without an active period", alert("006").clearActivePeriod()),
                Arguments.of("whose period has no start", alert("006").clearActivePeriod().addActivePeriod(TimeRange.newBuilder().setEnd(ENDS.getEpochSecond()))));
    }

    @ParameterizedTest(name = "an alert {0}")
    @MethodSource("alertsToSkip")
    void shouldSkipTheAlertsThatCannotBePlacedOnALineOrDated(String scenario, Alert.Builder alert) {
        assertThat(translate(alert)).isEmpty();
    }

    @Test
    void shouldSkipAnAlertWithoutId() {
        assertThat(mapping.toReports(" ", alert("006").build())).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfilesAsAPrimaryAdapter() {
        org.springframework.context.annotation.Profile profile = EmtMadridAlertMapping.class.getAnnotation(org.springframework.context.annotation.Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
        assertThat(EmtMadridAlertMapping.class).hasAnnotation(org.jmolecules.architecture.hexagonal.PrimaryAdapter.class);
    }
}
