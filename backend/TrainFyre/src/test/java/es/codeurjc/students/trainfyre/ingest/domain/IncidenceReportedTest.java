package es.codeurjc.students.trainfyre.ingest.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.ZonedDateTime;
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

    @Test
    void shouldRejectInformationalReportWithDuration() {
        Classification informational = new Classification(Severity.INFORMATIONAL, Cause.OTHER);
        Occurrence lasting = new Occurrence(TIMESTAMP, LASTING);

        assertThatThrownBy(() -> anIncidenceReported().withClassification(informational).withOccurrence(lasting).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> noDuration() {
        return Stream.of(Arguments.of((Duration) null), Arguments.of(Duration.ZERO));
    }

    @ParameterizedTest(name = "[{index}] duration={0}")
    @MethodSource("noDuration")
    void shouldAcceptInformationalReportWithoutDuration(Duration duration) {
        Classification informational = new Classification(Severity.INFORMATIONAL, Cause.OTHER);
        Occurrence instantaneous = new Occurrence(TIMESTAMP, duration);

        IncidenceReported report = anIncidenceReported().withClassification(informational).withOccurrence(instantaneous).build();

        assertThat(report.occurrence().isInstantaneous()).isTrue();
    }

    @ParameterizedTest(name = "[{index}] severity={0}")
    @EnumSource(value = Severity.class, mode = EnumSource.Mode.EXCLUDE, names = "INFORMATIONAL")
    void shouldAcceptADurationWhenTheReportIsNotInformational(Severity severity) {
        Classification classification = new Classification(severity, Cause.WEATHER);

        IncidenceReported report = anIncidenceReported().withClassification(classification)
                .withOccurrence(new Occurrence(TIMESTAMP, LASTING)).build();

        assertThat(report.occurrence().duration()).isEqualTo(LASTING);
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
