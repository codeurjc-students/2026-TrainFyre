package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-01-01T10:00:00Z");
    private static final Occurrence STILL_OPEN = new Occurrence(START, Duration.ofHours(2), true);
    private static final Occurrence OPEN_ONE_HOUR_LATER = new Occurrence(START, Duration.ofHours(3), true);

    @Test
    void shouldStartWithItsDetailsAnIdAndNoVersionUntilItIsSaved() {
        IncidenceDetails details = anIncidence().withExternalId("ext-42").details();

        Incidence incidence = Incidence.createIncidence(details);

        assertThat(incidence.getId()).isNotNull();
        assertThat(incidence.getVersion()).isNull();
        assertThat(incidence.getRevision()).isZero();
        assertThat(incidence.isDismissed()).isFalse();
        assertThat(incidence.getIncidenceDetails()).isEqualTo(details);
    }

    @Test
    void shouldGiveEachPartOfItsDetails() {
        IncidenceDetails details = anIncidence().withExternalId("ext-42").details();

        Incidence incidence = Incidence.createIncidence(details);

        assertThat(incidence.getAffectedNetwork()).isEqualTo(details.affectedNetwork());
        assertThat(incidence.getOccurrence()).isEqualTo(details.occurrence());
        assertThat(incidence.getDescription()).isEqualTo(details.description());
        assertThat(incidence.getClassification()).isEqualTo(details.classification());
        assertThat(incidence.getExternalId()).isEqualTo("ext-42");
    }

    @Test
    void shouldReconstituteWithItsIdVersionRevisionDismissalAndDetails() {
        UUID id = UUID.randomUUID();
        IncidenceDetails details = anIncidence().withExternalId("ext-7").details();

        Incidence reconstituted = Incidence.reconstitute(id, 3L, 2L, true, details);

        assertThat(reconstituted.getId()).isEqualTo(id);
        assertThat(reconstituted.getVersion()).isEqualTo(3L);
        assertThat(reconstituted.getRevision()).isEqualTo(2L);
        assertThat(reconstituted.isDismissed()).isTrue();
        assertThat(reconstituted.getIncidenceDetails()).isEqualTo(details);
    }

    static Stream<Executable> callsWithANullArgument() {
        IncidenceDetails details = anIncidence().details();

        return Stream.of(
                () -> Incidence.createIncidence(null),
                () -> Incidence.reconstitute(null, 1L, 0L, false, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), null, 0L, false, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), 1L, 0L, false, null),
                () -> anIncidence().build().changeDetails(null));
    }

    @ParameterizedTest(name = "[{index}] an argument is null")
    @MethodSource("callsWithANullArgument")
    void shouldRejectNullArguments(Executable call) {
        assertThatThrownBy(call::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldBeASingleNewRevisionWithTheSameIdentityWhenItsDetailsChange() {
        Incidence incidence = anIncidence().withExternalId("ext-1").withVersion(7L).withRevision(4L).build();
        UUID id = incidence.getId();
        IncidenceDetails newDetails = anIncidence().withExternalId("ext-1")
                .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "map-9"), List.of("line-9")))
                .withOccurrence(STILL_OPEN)
                .withDescription(new Description("New name", "New summary"))
                .withClassification(new Classification(Severity.CRITICAL, Cause.STRIKE)).details();

        incidence.changeDetails(newDetails);

        assertThat(incidence.getIncidenceDetails()).isEqualTo(newDetails);
        assertThat(incidence.getRevision()).isEqualTo(5L);
        assertThat(incidence.getId()).isEqualTo(id);
        assertThat(incidence.getVersion()).isEqualTo(7L);
    }

    @Test
    void shouldKeepTheRevisionWhenTheChangeDoesNotMatterToARider() {
        Incidence incidence = anIncidence().withVersion(7L).withRevision(4L).withOccurrence(STILL_OPEN).build();

        incidence.changeDetails(anIncidence().withOccurrence(OPEN_ONE_HOUR_LATER).details());

        assertThat(incidence.getOccurrence()).isEqualTo(OPEN_ONE_HOUR_LATER);
        assertThat(incidence.getRevision()).isEqualTo(4L);
    }

    @Test
    void shouldNotBecomeAnotherIncidenceOfItsProvider() {
        Incidence incidence = anIncidence().withExternalId("ext-1").build();
        IncidenceDetails before = incidence.getIncidenceDetails();
        IncidenceDetails another = anIncidence().withExternalId("ext-2").details();

        assertThatThrownBy(() -> incidence.changeDetails(another)).isInstanceOf(IllegalArgumentException.class);

        assertThat(incidence.getIncidenceDetails()).isEqualTo(before);
        assertThat(incidence.getRevision()).isZero();
    }

    @Test
    void shouldExpectTheFirstVersionOnceANewIncidenceIsSaved() {
        assertThat(anIncidence().build().versionOnceSaved()).isZero();
    }

    @Test
    void shouldExpectTheNextVersionOnceAChangeOfAStoredIncidenceIsSaved() {
        assertThat(anIncidence().withVersion(4L).build().versionOnceSaved()).isEqualTo(5L);
    }

    @Test
    void shouldBeDismissedWithoutAChangeWorthTellingToARider() {
        Incidence incidence = anIncidence().withExternalId("ext-1").withVersion(3L).withRevision(2L).build();
        IncidenceDetails details = incidence.getIncidenceDetails();
        assertThat(incidence.isDismissed()).isFalse();

        incidence.dismiss();

        assertThat(incidence.isDismissed()).isTrue();
        assertThat(incidence.getRevision()).isEqualTo(2L);
        assertThat(incidence.getIncidenceDetails()).isEqualTo(details);
    }

    @Test
    void shouldNotBeDismissedWhenNoProviderCanReportItAgain() {
        Incidence incidence = anIncidence().build();

        assertThatThrownBy(incidence::dismiss).isInstanceOf(IllegalStateException.class);
        assertThat(incidence.isDismissed()).isFalse();
    }

    static Stream<Arguments> endsOfAnIncidence() {
        ZonedDateTime start = ZonedDateTime.parse("2026-12-28T08:00:00Z");

        return Stream.of(
                Arguments.of("whose end was calculated", new Occurrence(start, Duration.ofHours(4), true), new Occurrence(start, Duration.ofHours(2)), true),
                Arguments.of("whose known end was later", new Occurrence(start, Duration.ofHours(4)), new Occurrence(start, Duration.ofHours(2)), true),
                Arguments.of("that had already ended", new Occurrence(start, Duration.ofHours(1)), new Occurrence(start, Duration.ofHours(1)), false)
        );
    }

    @ParameterizedTest(name = "should end one {0}")
    @MethodSource("endsOfAnIncidence")
    void shouldEndAnIncidenceAtTheGivenInstantUnlessItHadAlreadyEnded(String scenario, Occurrence before, Occurrence after, boolean changes) {
        Incidence incidence = anIncidence().withOccurrence(before).build();

        boolean changed = incidence.endAt(Instant.parse("2026-12-28T10:00:00Z"));

        assertThat(changed).isEqualTo(changes);
        assertThat(incidence.getOccurrence()).isEqualTo(after);
        assertThat(incidence.getRevision()).isEqualTo(changes ? 1L : 0L);
    }
}
