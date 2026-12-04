package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe.RenfeFeedFixtures.stopAlert;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GtfsAlertsParserTest {

    private static final long START = 1796127120L;

    private final GtfsAlertsParser parser = new GtfsAlertsParser();

    @Test
    void shouldReadTheIdTheStartTheTextAndTheRoutesOfEveryAlert() {
        String json = feed(
                alert("AVISO_1", START, "#MadC5 Obras en la línea.", "10T0017C5", "10T0018C5"),
                alert("AVISO_2", START + 60, "Otro aviso.", "10T0007C3"));

        assertThat(parser.parse(json)).containsExactly(
                new GtfsAlert("AVISO_1", Instant.ofEpochSecond(START), "#MadC5 Obras en la línea.", List.of("10T0017C5", "10T0018C5")),
                new GtfsAlert("AVISO_2", Instant.ofEpochSecond(START + 60), "Otro aviso.", List.of("10T0007C3")));
    }

    @Test
    void shouldReadAlertsThatInformAboutAStopWithoutRoutes() {
        List<GtfsAlert> alerts = parser.parse(feed(stopAlert("INFO_1", START, "Ascensor averiado.", "10200")));

        assertThat(alerts).singleElement().satisfies(alert -> assertThat(alert.routeIds()).isEmpty());
    }

    @Test
    void shouldReadNothingFromAFeedWithoutEntities() {
        assertThat(parser.parse(EMPTY_FEED)).isEmpty();
        assertThat(parser.parse("{\"header\":{}}")).isEmpty();
    }

    @Test
    void shouldGiveANullStartWhenTheAlertHasNoActivePeriod() {
        String json = "{\"entity\":[{\"id\":\"A1\",\"alert\":{\"informedEntity\":[{\"routeId\":\"10T0017C5\"}],"
                + "\"descriptionText\":{\"translation\":[{\"text\":\"Aviso\",\"language\":\"es\"}]}}}]}";

        assertThat(parser.parse(json)).singleElement().satisfies(alert -> assertThat(alert.start()).isNull());
    }

    @Test
    void shouldTakeTheFirstTranslationOfTheText() {
        String json = "{\"entity\":[{\"id\":\"A1\",\"alert\":{\"descriptionText\":{\"translation\":["
                + "{\"text\":\"Texto en castellano\",\"language\":\"es\"},{\"text\":\"Text en català\",\"language\":\"ca\"}]}}}]}";

        assertThat(parser.parse(json)).singleElement().satisfies(alert -> assertThat(alert.text()).isEqualTo("Texto en castellano"));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "{\"entity\":[{\"alert\":{\"descriptionText\":{\"translation\":[{\"text\":\"Sin id\"}]}}}]}",
            "{\"entity\":[{\"id\":\"A1\",\"alert\":{}}]}",
            "{\"entity\":[{\"id\":\"A1\",\"alert\":{\"descriptionText\":{\"translation\":[{\"text\":\"  \"}]}}}]}",
            "{\"entity\":[{\"id\":\"A1\"}]}"
    })
    void shouldLeaveOutAlertsWithoutIdOrWithoutText(String json) {
        assertThat(parser.parse(json)).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] ''{0}''")
    @ValueSource(strings = {"", "not json", "[1, 2]", "{\"entity\": 3}"})
    void shouldRejectTextThatIsNotAFeed(String json) {
        assertThatThrownBy(() -> parser.parse(json)).isInstanceOf(IllegalArgumentException.class);
    }
}
