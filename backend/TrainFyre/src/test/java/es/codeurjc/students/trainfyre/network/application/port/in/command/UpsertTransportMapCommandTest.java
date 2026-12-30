package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpsertTransportMapCommandTest {

    private static final MapMetadata METADATA = new MapMetadata(
            new DataSource("emt-madrid", "madrid"), "EMT Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final Line LINE = Line.createLine("027", new LineName("27", "Embajadores - Castilla"), LineType.BUS, null);
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        UpsertTransportMapCommand command = new UpsertTransportMapCommand(METADATA, List.of(LINE), NOW);

        assertThat(command.mapMetadata()).isEqualTo(METADATA);
        assertThat(command.lines()).containsExactly(LINE);
        assertThat(command.now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenMapMetadataNowOrALineIsNull(String scenario, MapMetadata metadata,
                                                                        Collection<Line> lines, Instant now) {
        assertThatThrownBy(() -> new UpsertTransportMapCommand(metadata, lines, now)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheBoundsWhenTheyAreGivenAndHaveNoneWhenTheyAreNotOrAreNull() {
        assertThat(new UpsertTransportMapCommand(METADATA, BOUNDS, List.of(LINE), NOW).mapBounds()).isEqualTo(BOUNDS);
        assertThat(new UpsertTransportMapCommand(METADATA, null, List.of(LINE), NOW).mapBounds()).isNull();
        assertThat(new UpsertTransportMapCommand(METADATA, List.of(LINE), NOW).mapBounds()).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenARequiredArgumentIsNullAlsoWithBounds(String scenario, MapMetadata metadata,
                                                                                 Collection<Line> lines, Instant now) {
        assertThatThrownBy(() -> new UpsertTransportMapCommand(metadata, BOUNDS, lines, now)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldNormalizeNullLinesToAnEmptyCollection() {
        assertThat(new UpsertTransportMapCommand(METADATA, null, NOW).lines()).isNotNull().isEmpty();
    }

    @Test
    void shouldNotChangeWhenTheGivenCollectionIsModifiedAfterwards() {
        List<Line> given = new ArrayList<>(List.of(LINE));
        UpsertTransportMapCommand command = new UpsertTransportMapCommand(METADATA, given, NOW);

        given.clear();

        assertThat(command.lines()).containsExactly(LINE);
    }

    @Test
    void shouldNotAllowModifyingTheLines() {
        UpsertTransportMapCommand command = new UpsertTransportMapCommand(METADATA, List.of(LINE), NOW);

        assertThatThrownBy(() -> command.lines().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    private static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null map metadata", null, List.of(LINE), NOW),
                Arguments.of("null now", METADATA, List.of(LINE), null),
                Arguments.of("null line", METADATA, Arrays.asList(LINE, null), NOW));
    }

    @Test
    void shouldCopyTheStopsAndHaveNoneWhenTheReportDoesNotGiveThem() {
        List<Stop> given = new ArrayList<>(List.of(new Stop("A", null, "Alfa", new GeoPoint(40.0, -3.0))));
        UpsertTransportMapCommand command = new UpsertTransportMapCommand(METADATA, BOUNDS, List.of(LINE), given, NOW);

        given.clear();

        assertThat(command.stops()).extracting(Stop::name).containsExactly("Alfa");
        assertThat(new UpsertTransportMapCommand(METADATA, BOUNDS, List.of(LINE), null, NOW).stops()).isEmpty();
        assertThat(new UpsertTransportMapCommand(METADATA, BOUNDS, List.of(LINE), NOW).stops()).isEmpty();
    }
}
