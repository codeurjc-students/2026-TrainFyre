package es.codeurjc.students.trainfyre.network.application.port.in.command;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateMapBoundsCommandTest {

    private static final MapRef MAP = new MapRef.BySource(new DataSource("renfe", "cercanias-madrid"));
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    static Stream<Arguments> invalidNullArguments() {
        return Stream.of(
                Arguments.of("null map", null, BOUNDS, NOW),
                Arguments.of("null bounds", MAP, null, NOW),
                Arguments.of("null now", MAP, BOUNDS, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArguments")
    void shouldThrowNullPointerExceptionWhenAnyArgumentIsNull(String scenario, MapRef map, MapBounds bounds, Instant now) {
        assertThatThrownBy(() -> new UpdateMapBoundsCommand(map, bounds, now)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldExposeTheGivenArgumentsWhenAllAreProvided() {
        UpdateMapBoundsCommand command = new UpdateMapBoundsCommand(MAP, BOUNDS, NOW);

        assertThat(command.map()).isEqualTo(MAP);
        assertThat(command.bounds()).isEqualTo(BOUNDS);
        assertThat(command.now()).isEqualTo(NOW);
    }
}
