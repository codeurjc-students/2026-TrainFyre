package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLine;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLineWithStops;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aStop;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NetworkMapReportedTest {

    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.0, -4.0), new GeoPoint(41.0, -3.0));
    private static final ReportedLine FIRST = aLine("001", "1", "Plaza de Cristo Rey - Prosperidad");
    private static final ReportedLine SECOND = aLine("027", "27", "Glorieta de Embajadores - Plaza de Castilla");

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        NetworkMapReported report = aNetworkMapReported().withProvider("emt-madrid").withExternalId("madrid")
                .withLines(List.of(FIRST, SECOND)).build();

        assertThat(report.provider()).isEqualTo("emt-madrid");
        assertThat(report.externalId()).isEqualTo("madrid");
        assertThat(report.description().name()).isEqualTo("EMT Madrid");
        assertThat(report.lines()).containsExactly(FIRST, SECOND);
    }

    @Test
    void shouldKeepTheBoundsWhenTheProviderKnowsThem() {
        assertThat(aNetworkMapReported().withBounds(BOUNDS).build().bounds()).isEqualTo(BOUNDS);
    }

    @Test
    void shouldHaveNoBoundsWhenTheProviderDoesNotKnowThem() {
        assertThat(aNetworkMapReported().build().bounds()).isNull();
    }

    @Test
    void shouldKeepTheStopsOfItsLinesWhateverTheirOrder() {
        NetworkMapReported report = aNetworkMapReported().withLines(List.of(aLineWithStops("A", "B"))).withStops(aStop("A"), aStop("B")).build();

        assertThat(report.stops()).containsExactly(aStop("A"), aStop("B"));
        assertThat(report)
                .isEqualTo(aNetworkMapReported().withLines(List.of(aLineWithStops("A", "B"))).withStops(aStop("B"), aStop("A")).build())
                .isNotEqualTo(aNetworkMapReported().withLines(List.of(aLineWithStops("A", "B"))).withStops(aStop("A"), aStop("B"), aStop("C")).build());
    }

    @Test
    void shouldHaveNoStopsWhenTheProviderDoesNotGiveThem() {
        assertThat(aNetworkMapReported().build().stops()).isEmpty();
    }

    @Test
    void shouldRejectTwoStopsWithTheSameExternalId() {
        var report = aNetworkMapReported().withStops(aStop("A"), aStop("A"));

        assertThatThrownBy(report::build).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectALineWithAStopThatIsNotOfTheMap() {
        var report = aNetworkMapReported().withLines(List.of(aLineWithStops("A", "B"))).withStops(aStop("A"));

        assertThatThrownBy(report::build).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptAMapWithoutLines() {
        assertThat(aNetworkMapReported().withLines(List.of()).build().lines()).isEmpty();
    }

    @Test
    void shouldRejectNullProvider() {
        assertThatThrownBy(() -> aNetworkMapReported().withProvider(null).build()).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] provider=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankProvider(String provider) {
        assertThatThrownBy(() -> aNetworkMapReported().withProvider(provider).build()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullExternalId() {
        assertThatThrownBy(() -> aNetworkMapReported().withExternalId(null).build()).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] externalId=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankExternalId(String externalId) {
        assertThatThrownBy(() -> aNetworkMapReported().withExternalId(externalId).build()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullDescription() {
        assertThatThrownBy(() -> aNetworkMapReported().withDescription(null).build()).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectNullLines() {
        assertThatThrownBy(() -> aNetworkMapReported().withLines(null).build()).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectALineThatIsNull() {
        List<ReportedLine> lines = Arrays.asList(FIRST, null);

        assertThatThrownBy(() -> aNetworkMapReported().withLines(lines).build()).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectTwoLinesWithTheSameExternalId() {
        List<ReportedLine> lines = List.of(FIRST, aLine("001", "other", "Other line"));

        assertThatThrownBy(() -> aNetworkMapReported().withLines(lines).build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("001");
    }

    @Test
    void shouldNotChangeWhenTheGivenListIsModifiedAfterwards() {
        List<ReportedLine> given = new ArrayList<>(List.of(FIRST, SECOND));
        NetworkMapReported report = aNetworkMapReported().withLines(given).build();

        given.clear();

        assertThat(report.lines()).containsExactly(FIRST, SECOND);
    }

    @Test
    void shouldNotAllowModifyingTheLines() {
        NetworkMapReported report = aNetworkMapReported().withLines(List.of(FIRST)).build();

        assertThatThrownBy(() -> report.lines().add(SECOND)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldBeEqualWhenTheLinesAreTheSameInAnotherOrder() {
        NetworkMapReported first = aNetworkMapReported().withLines(List.of(FIRST, SECOND)).build();
        NetworkMapReported second = aNetworkMapReported().withLines(List.of(SECOND, FIRST)).build();

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @Test
    void shouldBeEqualWhenTheBoundsAreTheSame() {
        NetworkMapReported first = aNetworkMapReported().withBounds(BOUNDS).build();
        NetworkMapReported second = aNetworkMapReported().withBounds(new MapBounds(BOUNDS.southWest(), BOUNDS.northEast())).build();

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @Test
    void shouldKeepTheOrderOfTheLinesAsGiven() {
        assertThat(aNetworkMapReported().withLines(List.of(SECOND, FIRST)).build().lines()).containsExactly(SECOND, FIRST);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reportsDifferentFromTheDefault")
    void shouldNotBeEqualWhenAnyValueDiffers(String difference, NetworkMapReported other) {
        NetworkMapReported report = aNetworkMapReported().withLines(List.of(FIRST, SECOND)).build();

        assertThat(report).isNotEqualTo(other);
    }

    private static Stream<Arguments> reportsDifferentFromTheDefault() {
        return Stream.of(
                Arguments.of("provider", aNetworkMapReported().withLines(List.of(FIRST, SECOND)).withProvider("renfe").build()),
                Arguments.of("external id", aNetworkMapReported().withLines(List.of(FIRST, SECOND)).withExternalId("10").build()),
                Arguments.of("description", aNetworkMapReported().withLines(List.of(FIRST, SECOND))
                        .withDescription(new MapDescription("Other", ZoneId.of("Europe/Madrid"), null, null)).build()),
                Arguments.of("bounds", aNetworkMapReported().withLines(List.of(FIRST, SECOND)).withBounds(BOUNDS).build()),
                Arguments.of("lines", aNetworkMapReported().withLines(List.of(FIRST)).build()),
                Arguments.of("a line", aNetworkMapReported().withLines(List.of(FIRST, aLine("027", "27", "Changed"))).build()));
    }
}
