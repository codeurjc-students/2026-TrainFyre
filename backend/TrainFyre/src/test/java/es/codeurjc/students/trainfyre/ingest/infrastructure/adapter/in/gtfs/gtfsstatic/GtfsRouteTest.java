package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class GtfsRouteTest {

    private static GtfsRoute route(String routeType) {
        return new GtfsRoute("027", "27", "Glorieta de Embajadores - Plaza de Castilla", routeType, "0178BC", "FFFFFF");
    }

    @Test
    void shouldBecomeALineWithTheRouteIdAsExternalIdItsNamesItsModeAndItsColors() {
        ReportedLine line = route("3").toLine();

        assertThat(line).isEqualTo(new ReportedLine(
                "027",
                new LineName("27", "Glorieta de Embajadores - Plaza de Castilla"),
                TransportMode.BUS,
                new LineColors("0178BC", "FFFFFF")));
    }

    @ParameterizedTest(name = "route_type {0} -> {1}")
    @CsvSource({
            "0, TRAM", "1, METRO", "2, RAIL", "3, BUS", "4, FERRY",
            "5, OTHER", "6, OTHER", "7, OTHER", "11, OTHER", "12, OTHER",
            "100, RAIL", "109, RAIL", "200, BUS", "400, METRO", "700, BUS", "715, BUS", "900, TRAM", "1000, FERRY",
            "1300, OTHER", "9999, OTHER"})
    void shouldMapTheGtfsRouteTypeToATransportMode(String routeType, TransportMode mode) {
        assertThat(route(routeType).toLine().mode()).isEqualTo(mode);
    }

    @ParameterizedTest(name = "route_type ''{0}''")
    @CsvSource(value = {"null", "''", "' '", "bus", "3.5"}, nullValues = "null")
    void shouldMapAMissingOrUnreadableRouteTypeToOther(String routeType) {
        assertThat(route(routeType).toLine().mode()).isEqualTo(TransportMode.OTHER);
    }

    @ParameterizedTest(name = "[{index}] short=''{0}'' long=''{1}'' -> {2}")
    @MethodSource("namesWithGaps")
    void shouldFallBackToTheRouteIdWhenTheRouteHasNoName(String shortName, String longName, LineName expected) {
        GtfsRoute route = new GtfsRoute("N1", shortName, longName, "3", null, null);

        assertThat(route.toLine().name()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[{index}] color=''{0}'' text=''{1}'' -> {2}")
    @MethodSource("colorsOfARoute")
    void shouldReadTheColorsAndLeaveThemOutWhenTheyAreMissingOrInvalid(String color, String textColor, LineColors expected) {
        GtfsRoute route = new GtfsRoute("027", "27", "Name", "3", color, textColor);

        assertThat(route.toLine().colors()).isEqualTo(expected);
    }

    private static Stream<Arguments> namesWithGaps() {
        return Stream.of(
                Arguments.of("27", null, new LineName("27", "27")),
                Arguments.of(null, "Long name", new LineName("Long name", "Long name")),
                Arguments.of("", " ", new LineName("N1", "N1")),
                Arguments.of(null, null, new LineName("N1", "N1")));
    }

    private static Stream<Arguments> colorsOfARoute() {
        return Stream.of(
                Arguments.of("0178BC", "FFFFFF", new LineColors("0178BC", "FFFFFF")),
                Arguments.of("#0178bc", "ffffff", new LineColors("0178BC", "FFFFFF")),
                Arguments.of("0178BC", null, new LineColors("0178BC", "000000")),
                Arguments.of("0178BC", "", new LineColors("0178BC", "000000")),
                Arguments.of("0178BC", "nonsense", new LineColors("0178BC", "000000")),
                Arguments.of(null, "FFFFFF", null),
                Arguments.of("", "FFFFFF", null),
                Arguments.of("nonsense", "FFFFFF", null),
                Arguments.of(null, null, null));
    }
}
