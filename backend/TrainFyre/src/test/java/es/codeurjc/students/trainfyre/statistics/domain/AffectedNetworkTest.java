package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AffectedNetworkTest {

    private static final String PROVIDER = "renfe";
    private static final String MAP_EXTERNAL_ID = "cercanias-madrid";
    private static final List<String> LINE_EXTERNAL_IDS = List.of("C1", "C2", "C10");

    @Test
    void shouldKeepTheProviderTheMapAndTheLinesWhenTheyAreValid() {
        AffectedNetwork network = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS);

        assertThat(network.provider()).isEqualTo(PROVIDER);
        assertThat(network.mapExternalId()).isEqualTo(MAP_EXTERNAL_ID);
        assertThat(network.lineExternalIds()).containsExactlyElementsOf(LINE_EXTERNAL_IDS);
    }

    @ParameterizedTest(name = "[{index}] provider=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void shouldRejectNullEmptyOrBlankProvider(String provider) {
        assertThrows(IllegalArgumentException.class,
                () -> new AffectedNetwork(provider, MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS));
    }

    @ParameterizedTest(name = "[{index}] mapExternalId=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void shouldRejectNullEmptyOrBlankMapExternalId(String mapExternalId) {
        assertThrows(IllegalArgumentException.class,
                () -> new AffectedNetwork(PROVIDER, mapExternalId, LINE_EXTERNAL_IDS));
    }

    @Test
    void shouldRejectNullLineExternalIds() {
        assertThrows(IllegalArgumentException.class, () -> new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, null));
    }

    @Test
    void shouldRejectEmptyLineExternalIds() {
        assertThrows(IllegalArgumentException.class, () -> new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lineExternalIdsWithAnInvalidElement")
    void shouldRejectLineExternalIdsContainingNullOrBlankElements(String scenario, List<String> lineExternalIds) {
        assertThatThrownBy(() -> new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, lineExternalIds))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotChangeWhenTheGivenListIsModifiedAfterwards() {
        List<String> given = new ArrayList<>(LINE_EXTERNAL_IDS);
        AffectedNetwork network = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, given);

        given.add("C3");
        given.set(0, " ");

        assertThat(network.lineExternalIds()).containsExactlyElementsOf(LINE_EXTERNAL_IDS);
    }

    @Test
    void shouldNotAllowModifyingTheLineExternalIds() {
        AffectedNetwork network = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, new ArrayList<>(LINE_EXTERNAL_IDS));

        assertThrows(UnsupportedOperationException.class, () -> network.lineExternalIds().add("C3"));
    }

    @Test
    void shouldBeEqualWhenTheLinesAreTheSameInAnotherOrder() {
        AffectedNetwork first = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C1", "C2", "C10"));
        AffectedNetwork second = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C10", "C1", "C2"));

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @Test
    void shouldBeTheSameNetworkWhateverTheCaseOfItsProvider() {
        assertThat(new AffectedNetwork("Renfe", MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS))
                .isEqualTo(new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS));
    }

    @Test
    void shouldKeepTheOrderOfTheLinesAsGiven() {
        AffectedNetwork network = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C10", "C1", "C2"));

        assertThat(network.lineExternalIds()).containsExactly("C10", "C1", "C2");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("networksDifferentFromTheDefault")
    void shouldNotBeEqualWhenTheProviderTheMapOrTheSetOfLinesDiffers(String difference, AffectedNetwork other) {
        AffectedNetwork network = new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS);

        assertThat(network).isNotEqualTo(other);
    }

    private static Stream<Arguments> networksDifferentFromTheDefault() {
        return Stream.of(
                Arguments.of("another provider", new AffectedNetwork("adif", MAP_EXTERNAL_ID, LINE_EXTERNAL_IDS)),
                Arguments.of("another map", new AffectedNetwork(PROVIDER, "other-map", LINE_EXTERNAL_IDS)),
                Arguments.of("fewer lines", new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C1", "C2"))),
                Arguments.of("other lines", new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C1", "C2", "C3")))
        );
    }

    @Test
    void shouldRejectDuplicatedLineExternalIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new AffectedNetwork(PROVIDER, MAP_EXTERNAL_ID, List.of("C1", "C2", "C1")));
    }

    private static Stream<Arguments> lineExternalIdsWithAnInvalidElement() {
        List<String> withNull = new ArrayList<>(Arrays.asList("C1", null));

        return Stream.of(
                Arguments.of("null element", withNull),
                Arguments.of("empty element", List.of("C1", "")),
                Arguments.of("blank element", List.of("C1", " "))
        );
    }
}
