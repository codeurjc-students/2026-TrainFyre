package es.codeurjc.students.trainfyre.network.domain.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportMapSynchronizedTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final SynchronizedLine FIRST = new SynchronizedLine(1L, "C1", "C1");
    private static final SynchronizedLine SECOND = new SynchronizedLine(2L, "C2", "C2");

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null map id", (Executable) () -> new TransportMapSynchronized(null, "renfe", "madrid", "Madrid", ZONE, List.of())),
                Arguments.of("null provider", (Executable) () -> new TransportMapSynchronized(MAP_ID, null, "madrid", "Madrid", ZONE, List.of())),
                Arguments.of("null external id", (Executable) () -> new TransportMapSynchronized(MAP_ID, "renfe", null, "Madrid", ZONE, List.of())),
                Arguments.of("null name", (Executable) () -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", null, ZONE, List.of())),
                Arguments.of("null timezone", (Executable) () -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", null, List.of())),
                Arguments.of("null lines", (Executable) () -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, null)),
                Arguments.of("null line", (Executable) () -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, Arrays.asList(FIRST, null))));
    }

    @ParameterizedTest(name = "provider \"{0}\"")
    @ValueSource(strings = {"", " "})
    void shouldThrowIllegalArgumentExceptionWhenTheProviderIsBlank(String provider) {
        assertThatThrownBy(() -> new TransportMapSynchronized(MAP_ID, provider, "madrid", "Madrid", ZONE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "external id \"{0}\"")
    @ValueSource(strings = {"", " "})
    void shouldThrowIllegalArgumentExceptionWhenTheExternalIdIsBlank(String externalId) {
        assertThatThrownBy(() -> new TransportMapSynchronized(MAP_ID, "renfe", externalId, "Madrid", ZONE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "name \"{0}\"")
    @ValueSource(strings = {"", " "})
    void shouldThrowIllegalArgumentExceptionWhenTheNameIsBlank(String name) {
        assertThatThrownBy(() -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", name, ZONE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTwoLinesShareTheLineIdOrTheExternalId() {
        assertThatThrownBy(() -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE,
                List.of(FIRST, new SynchronizedLine(1L, "C9", "C9")))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE,
                List.of(FIRST, new SynchronizedLine(9L, "C1", "C1")))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepEveryValue() {
        TransportMapSynchronized event = new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(event.mapId()).isEqualTo(MAP_ID);
        assertThat(event.provider()).isEqualTo("renfe");
        assertThat(event.externalId()).isEqualTo("madrid");
        assertThat(event.timezone()).isEqualTo(ZONE);
        assertThat(event.lines()).containsExactly(FIRST, SECOND);
    }

    @Test
    void shouldAcceptAMapWithoutLines() {
        assertThat(new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, List.of()).lines()).isEmpty();
    }

    @Test
    void shouldKeepItsOwnCopyOfTheLinesAndNotLetThemBeModified() {
        List<SynchronizedLine> lines = new ArrayList<>(List.of(FIRST));
        TransportMapSynchronized event = new TransportMapSynchronized(MAP_ID, "renfe", "madrid", "Madrid", ZONE, lines);

        lines.add(SECOND);

        assertThat(event.lines()).containsExactly(FIRST);
        assertThatThrownBy(() -> event.lines().add(SECOND)).isInstanceOf(UnsupportedOperationException.class);
    }
}
