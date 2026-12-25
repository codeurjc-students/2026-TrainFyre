package es.codeurjc.students.trainfyre.ingest.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceReportedTest {

    private static final ZonedDateTime TIMESTAMP = ZonedDateTime.parse("2026-01-01T10:00:00Z");
    private static final Duration LASTING = Duration.ofMinutes(30);

    @Test
    void shouldKeepEveryValueWhenTheReportIsValid() {
        AffectedNetwork network = new AffectedNetwork("map-1", List.of("line-1"));
        Occurrence occurrence = new Occurrence(TIMESTAMP, LASTING);
        Description description = new Description("Train failure", "The engine has broken down.");
        Classification classification = new Classification(Severity.HIGH, Cause.TECHNICAL_PROBLEM);

        IncidenceReported report = new IncidenceReported("renfe", "ext-1", network, occurrence, description, classification);

        assertThat(report.provider()).isEqualTo("renfe");
        assertThat(report.externalId()).isEqualTo("ext-1");
        assertThat(report.affectedNetwork()).isEqualTo(network);
        assertThat(report.occurrence()).isEqualTo(occurrence);
        assertThat(report.description()).isEqualTo(description);
        assertThat(report.classification()).isEqualTo(classification);
    }

    @Test
    void shouldRejectNullProvider() {
        assertThatThrownBy(() -> anIncidenceReported().withProvider(null).build())
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] provider=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankProvider(String provider) {
        assertThatThrownBy(() -> anIncidenceReported().withProvider(provider).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullExternalId() {
        assertThatThrownBy(() -> anIncidenceReported().withExternalId(null).build())
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] externalId=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankExternalId(String externalId) {
        assertThatThrownBy(() -> anIncidenceReported().withExternalId(externalId).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Executable> missingGroups() {
        return Stream.of(
                () -> anIncidenceReported().withAffectedNetwork(null).build(),
                () -> anIncidenceReported().withOccurrence(null).build(),
                () -> anIncidenceReported().withDescription(null).build(),
                () -> anIncidenceReported().withClassification(null).build()
        );
    }

    @ParameterizedTest(name = "[{index}] a group is null")
    @MethodSource("missingGroups")
    void shouldRejectNullGroups(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> severitiesAndDurations() {
        return Arrays.stream(Severity.values()).flatMap(severity -> Stream.of(Duration.ZERO, LASTING)
                .map(duration -> Arguments.of(severity, duration)));
    }

    @ParameterizedTest(name = "severity={0} duration={1}")
    @MethodSource("severitiesAndDurations")
    void shouldAcceptAnyDurationWhateverTheSeverity(Severity severity, Duration duration) {
        IncidenceReported report = anIncidenceReported().withClassification(new Classification(severity, Cause.WEATHER))
                .withOccurrence(new Occurrence(TIMESTAMP, duration)).build();

        assertThat(report.occurrence().duration()).isEqualTo(duration);
    }

    @Test
    void shouldBeEqualWhenEveryValueIsEqual() {
        IncidenceReported first = anIncidenceReported().build();
        IncidenceReported second = anIncidenceReported().build();

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        assertThat(first).isNotEqualTo(anIncidenceReported().withExternalId("ext-2").build());
        assertThat(first).isNotEqualTo(anIncidenceReported().withProvider("adif").build());
    }
}
