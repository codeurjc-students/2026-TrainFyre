package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceDetailsTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-01-01T10:00:00Z");
    private static final Occurrence UNTIL_NOON = new Occurrence(START, Duration.ofHours(2));
    private static final Occurrence STILL_OPEN = new Occurrence(START, Duration.ofHours(2), true);

    static Stream<Executable> invalidNullArguments() {
        return Stream.of(
                () -> anIncidence().withAffectedNetwork(null).details(),
                () -> anIncidence().withOccurrence(null).details(),
                () -> anIncidence().withDescription(null).details(),
                () -> anIncidence().withClassification(null).details());
    }

    @ParameterizedTest
    @MethodSource("invalidNullArguments")
    void shouldRejectNullArguments(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldHaveNoExternalIdWhenItDoesNotComeFromAProvider() {
        assertThat(anIncidence().details().externalId()).isNull();
    }

    @ParameterizedTest(name = "[{index}] external id \"{0}\"")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectABlankExternalId(String blank) {
        assertThatThrownBy(() -> anIncidence().withExternalId(blank).details()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldLetANoticeLastBecauseItCanApplyToSeveralDays() {
        IncidenceDetails notice = anIncidence().withOccurrence(UNTIL_NOON)
                .withClassification(new Classification(Severity.INFORMATIONAL, Cause.MAINTENANCE)).details();

        assertThat(notice.occurrence()).isEqualTo(UNTIL_NOON);
        assertThat(notice.disturbsTheService()).isFalse();
    }

    static Stream<Arguments> changesThatMatter() {
        return Stream.of(
                Arguments.of("other lines", anIncidence().withOccurrence(UNTIL_NOON)
                        .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "map-1"), List.of("line-1"))).details()),
                Arguments.of("another text", anIncidence().withOccurrence(UNTIL_NOON)
                        .withDescription(new Description("New name", "New summary")).details()),
                Arguments.of("another severity", anIncidence().withOccurrence(UNTIL_NOON)
                        .withClassification(new Classification(Severity.CRITICAL, Cause.MEDICAL_EMERGENCY)).details()),
                Arguments.of("another start", anIncidence().withOccurrence(new Occurrence(START.plusHours(1), Duration.ofHours(2))).details()),
                Arguments.of("a later end", anIncidence().withOccurrence(new Occurrence(START, Duration.ofHours(3))).details()),
                Arguments.of("an end that is not known any more", anIncidence().withOccurrence(STILL_OPEN).details()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changesThatMatter")
    void shouldSayAnotherThingToARiderWhenAnythingThatTheyReadChanges(String change, IncidenceDetails other) {
        assertThat(anIncidence().withOccurrence(UNTIL_NOON).details().saysTheSameToARiderAs(other)).isFalse();
    }

    static Stream<Arguments> changesThatDoNotMatter() {
        return Stream.of(
                Arguments.of("nothing", UNTIL_NOON, UNTIL_NOON),
                Arguments.of("the zone of the same instant", UNTIL_NOON,
                        new Occurrence(START.withZoneSameInstant(ZoneId.of("Europe/Madrid")), Duration.ofHours(2))),
                Arguments.of("the calculated end of an open one", STILL_OPEN, new Occurrence(START, Duration.ofHours(3), true)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changesThatDoNotMatter")
    void shouldSayTheSameToARiderWhenOnlyAnUnknownEndMoves(String change, Occurrence before, Occurrence after) {
        assertThat(anIncidence().withOccurrence(after).details()
                .saysTheSameToARiderAs(anIncidence().withOccurrence(before).details())).isTrue();
    }

    @Test
    void shouldOnlyReplaceItsOccurrenceOrItsExternalId() {
        IncidenceDetails details = anIncidence().withExternalId("ext-1").details();

        assertThat(details.withOccurrence(STILL_OPEN)).isEqualTo(anIncidence().withExternalId("ext-1").withOccurrence(STILL_OPEN).details());
        assertThat(details.withExternalId("ext-2")).isEqualTo(anIncidence().withExternalId("ext-2").details());
    }
}
