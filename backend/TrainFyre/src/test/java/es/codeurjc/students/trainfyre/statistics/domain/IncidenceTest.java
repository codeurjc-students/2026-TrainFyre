package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultAffectedNetwork;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultClassification;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultDescription;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultOccurrence;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

class IncidenceTest {

    static Stream<Executable> invalidNullArguments() {
        return Stream.of(
                () -> anIncidence().withAffectedNetwork(null).build(),
                () -> anIncidence().withOccurrence(null).build(),
                () -> anIncidence().withDescription(null).build(),
                () -> anIncidence().withClassification(null).build()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidNullArguments")
    void shouldRejectNullArguments(Executable creation) {
        assertThrows(IllegalArgumentException.class, creation);
    }

    @Test
    void shouldKeepTheExternalIdWhenItIsGiven() {
        Incidence incidence = anIncidence().withExternalId("ext-42").build();

        assertThat(incidence.getExternalId()).isEqualTo("ext-42");
        assertThat(incidence.getIncidenceDetails().externalId()).isEqualTo("ext-42");
    }

    @Test
    void shouldCreateWithoutExternalIdWhenItIsNotGiven() {
        assertThat(anIncidence().build().getExternalId()).isNull();
    }

    @ParameterizedTest(name = "[{index}] external id \"{0}\"")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectBlankExternalId(String blank) {
        assertThrows(IllegalArgumentException.class, () -> anIncidence().withExternalId(blank).build());
    }

    @Test
    void shouldHaveNoVersionUntilItHasBeenPersisted() {
        assertThat(anIncidence().build().getVersion()).isNull();
    }

    @Test
    void shouldReconstituteWithItsIdVersionRevisionDismissalAndDetails() {
        Incidence original = anIncidence().withExternalId("ext-7").build();
        IncidenceDetails details = original.getIncidenceDetails();

        Incidence reconstituted = Incidence.reconstitute(original.getId(), 3L, 2L, true, details);

        assertThat(reconstituted.getId()).isEqualTo(original.getId());
        assertThat(reconstituted.getVersion()).isEqualTo(3L);
        assertThat(reconstituted.getRevision()).isEqualTo(2L);
        assertThat(reconstituted.isDismissed()).isTrue();
        assertThat(reconstituted.getIncidenceDetails()).isEqualTo(details);
    }

    static Stream<Executable> reconstitutionsWithANullArgument() {
        IncidenceDetails details = anIncidence().build().getIncidenceDetails();

        return Stream.of(
                () -> Incidence.reconstitute(null, 1L, 0L, false, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), null, 0L, false, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), 1L, 0L, false, null)
        );
    }

    @ParameterizedTest(name = "[{index}] an argument is null")
    @MethodSource("reconstitutionsWithANullArgument")
    void shouldRejectNullArgumentsWhenReconstituting(Executable reconstitution) {
        assertThrows(NullPointerException.class, reconstitution);
    }

    @Test
    void shouldRejectBlankExternalIdWhenReconstituting() {
        IncidenceDetails blank = new IncidenceDetails(generateDefaultAffectedNetwork(), generateDefaultOccurrence(),
                generateDefaultDescription(), generateDefaultClassification(), " ");

        assertThrows(IllegalArgumentException.class, () -> Incidence.reconstitute(UUID.randomUUID(), 1L, 0L, false, blank));
    }

    static Stream<Arguments> validIncidenceChanges() {

        Description newDescription = new Description("New Description", "This is the new description!!!");

        AffectedNetwork newAffectedNetwork = new AffectedNetwork("renfe", "map-3", List.of("line-1"));

        Occurrence newOccurrence = new Occurrence(ZonedDateTime.now(), Duration.ofMinutes(50));

        Classification newClassification = new Classification(Severity.CRITICAL, Cause.TECHNICAL_PROBLEM);

        return Stream.of(
                Arguments.of(
                        "description",
                        (Consumer<Incidence>)
                                incidence ->
                                        incidence.changeDescription(
                                                newDescription
                                        ),
                        (Function<Incidence, Object>)
                                Incidence::getDescription,
                        newDescription
                ),
                Arguments.of(
                        "affected network",
                        (Consumer<Incidence>)
                                incidence ->
                                        incidence.changeAffectedNetwork(
                                                newAffectedNetwork
                                        ),
                        (Function<Incidence, Object>)
                                Incidence::getAffectedNetwork,
                        newAffectedNetwork
                ),
                Arguments.of(
                        "occurrence",
                        (Consumer<Incidence>)
                                incidence ->
                                        incidence.changeOccurrence(
                                                newOccurrence
                                        ),
                        (Function<Incidence, Object>)
                                Incidence::getOccurrence,
                        newOccurrence
                ),
                Arguments.of(
                        "classification",
                        (Consumer<Incidence>)
                                incidence ->
                                        incidence.changeClassification(
                                                newClassification
                                        ),
                        (Function<Incidence, Object>)
                                Incidence::getClassification,
                        newClassification
                )
        );
    }

    @ParameterizedTest(name = "should allow changing {0}")
    @MethodSource("validIncidenceChanges")
    void shouldAllowIncidenceChanges(String field, Consumer<Incidence> change, Function<Incidence, Object> getter, Object expectedValue)
    {
        Incidence incidence = anIncidence().build();

        change.accept(incidence);

        assertEquals(expectedValue, getter.apply(incidence));
    }

    static Stream<Arguments> invalidNullChanges() {
        return Stream.of(
                Arguments.of("affected network",(Executable) () -> anIncidence().build().changeAffectedNetwork(null)),
                Arguments.of("occurrence",(Executable) () -> anIncidence().build().changeOccurrence(null)),
                Arguments.of("description",(Executable) () -> anIncidence().build().changeDescription(null)),
                Arguments.of("classification",(Executable) () -> anIncidence().build().changeClassification(null))
        );
    }

    @ParameterizedTest(name = "should reject null {0} when changed")
    @MethodSource("invalidNullChanges")
    void shouldRejectNullArgumentsWhenChanged(String field, Executable change) {
        assertThrows(IllegalArgumentException.class, change);
    }

    @Test
    void shouldReturnIncidenceDetails(){

        Incidence incidence = anIncidence().build();

        IncidenceDetails incidenceDetails = incidence.getIncidenceDetails();

        assertThat(incidenceDetails.affectedNetwork()).isEqualTo(incidence.getAffectedNetwork());
        assertThat(incidenceDetails.occurrence()).isEqualTo(incidence.getOccurrence());
        assertThat(incidenceDetails.description()).isEqualTo(incidence.getDescription());
        assertThat(incidenceDetails.classification()).isEqualTo(incidence.getClassification());

    }


    private static final ZonedDateTime DETAILS_TIMESTAMP = ZonedDateTime.parse("2026-02-02T08:00:00Z");
    private static final AffectedNetwork NEW_NETWORK = new AffectedNetwork("adif", "map-9", List.of("line-9"));
    private static final Description NEW_DESCRIPTION = new Description("New name", "New summary");
    private static final Occurrence LASTING = new Occurrence(DETAILS_TIMESTAMP, Duration.ofMinutes(30));
    private static final Classification INFORMATIONAL = new Classification(Severity.INFORMATIONAL, Cause.MAINTENANCE);
    private static final Classification SERIOUS = new Classification(Severity.CRITICAL, Cause.STRIKE);

    @Test
    void shouldReplaceEveryPartAndKeepTheIdentityWhenChangingDetails() {
        Incidence incidence = anIncidence().withExternalId("ext-1").build();
        UUID id = incidence.getId();

        incidence.changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, SERIOUS);

        assertThat(incidence.getAffectedNetwork()).isEqualTo(NEW_NETWORK);
        assertThat(incidence.getOccurrence()).isEqualTo(LASTING);
        assertThat(incidence.getDescription()).isEqualTo(NEW_DESCRIPTION);
        assertThat(incidence.getClassification()).isEqualTo(SERIOUS);
        assertThat(incidence.getId()).isEqualTo(id);
        assertThat(incidence.getExternalId()).isEqualTo("ext-1");
    }

    static Stream<Arguments> detailsWithANullPart() {
        return Stream.of(
                Arguments.of("affected network", (Executable) () -> anIncidence().build().changeDetails(null, LASTING, NEW_DESCRIPTION, SERIOUS)),
                Arguments.of("occurrence", (Executable) () -> anIncidence().build().changeDetails(NEW_NETWORK, null, NEW_DESCRIPTION, SERIOUS)),
                Arguments.of("description", (Executable) () -> anIncidence().build().changeDetails(NEW_NETWORK, LASTING, null, SERIOUS)),
                Arguments.of("classification", (Executable) () -> anIncidence().build().changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, null))
        );
    }

    @ParameterizedTest(name = "should reject null {0} when changing details")
    @MethodSource("detailsWithANullPart")
    void shouldRejectNullPartsWhenChangingDetails(String part, Executable change) {
        assertThrows(NullPointerException.class, change);
    }

    static Stream<Arguments> waysToGetAnInformationalIncidenceThatLasts() {
        return Stream.of(
                Arguments.of("created", (Supplier<Incidence>) () -> informational(LASTING)),
                Arguments.of("reconstituted", (Supplier<Incidence>) () ->
                        Incidence.reconstitute(UUID.randomUUID(), 1L, 0L, false, informational(LASTING).getIncidenceDetails())),
                Arguments.of("changing its occurrence", (Supplier<Incidence>) () -> {
                    Incidence incidence = informational(new Occurrence(DETAILS_TIMESTAMP, Duration.ZERO));
                    incidence.changeOccurrence(LASTING);
                    return incidence;
                }),
                Arguments.of("changing its classification", (Supplier<Incidence>) () -> {
                    Incidence incidence = anIncidence().withClassification(SERIOUS).withOccurrence(LASTING).build();
                    incidence.changeClassification(INFORMATIONAL);
                    return incidence;
                }),
                Arguments.of("changing its details", (Supplier<Incidence>) () -> {
                    Incidence incidence = anIncidence().build();
                    incidence.changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, INFORMATIONAL);
                    return incidence;
                }));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("waysToGetAnInformationalIncidenceThatLasts")
    void shouldLetAnInformationalIncidenceLastBecauseANoticeCanApplyToSeveralDays(String way, Supplier<Incidence> informational) {
        Incidence incidence = informational.get();

        assertThat(incidence.getClassification()).isEqualTo(INFORMATIONAL);
        assertThat(incidence.getOccurrence()).isEqualTo(LASTING);
    }

    private static Incidence informational(Occurrence occurrence) {
        return anIncidence().withClassification(INFORMATIONAL).withOccurrence(occurrence).build();
    }

    @Test
    void shouldChangeNothingWhenChangingDetailsFails() {
        Incidence incidence = anIncidence().build();
        IncidenceDetails before = incidence.getIncidenceDetails();

        assertThrows(NullPointerException.class, () -> incidence.changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, null));

        assertThat(incidence.getIncidenceDetails()).isEqualTo(before);
    }

    @Test
    void shouldExpectTheFirstVersionOnceANewIncidenceIsSaved() {
        assertEquals(0L, anIncidence().build().versionOnceSaved());
    }

    @Test
    void shouldExpectTheNextVersionOnceAChangeOfAStoredIncidenceIsSaved() {
        assertEquals(5L, anIncidence().withVersion(4L).build().versionOnceSaved());
    }

    private static final ZonedDateTime START = generateDefaultOccurrence().timestamp();
    private static final Occurrence UNTIL_NOON = new Occurrence(START, Duration.ofHours(2));
    private static final Occurrence STILL_OPEN = new Occurrence(START, Duration.ofHours(2), true);
    private static final Occurrence OPEN_ONE_HOUR_LATER = new Occurrence(START, Duration.ofHours(3), true);

    private static Incidence stored(Occurrence occurrence) {
        return anIncidence().withVersion(7L).withRevision(4L).withOccurrence(occurrence).build();
    }

    private static void report(Incidence incidence, Occurrence occurrence, Description description) {
        incidence.changeDetails(incidence.getAffectedNetwork(), occurrence, description, incidence.getClassification());
    }

    @Test
    void shouldStartAtRevisionZero() {
        assertThat(anIncidence().build().getRevision()).isZero();
    }

    static Stream<Arguments> changesOfTheForecast() {
        return Stream.of(
                Arguments.of("a known end is delayed", UNTIL_NOON, new Occurrence(START, Duration.ofHours(3))),
                Arguments.of("a known end is brought forward", UNTIL_NOON, new Occurrence(START, Duration.ofHours(1))),
                Arguments.of("the start moves", UNTIL_NOON, new Occurrence(START.plusHours(1), Duration.ofHours(2))),
                Arguments.of("the start of an open-ended one moves", STILL_OPEN, new Occurrence(START.plusHours(1), Duration.ofHours(2), true)),
                Arguments.of("the unknown end is announced", STILL_OPEN, UNTIL_NOON),
                Arguments.of("the known end is withdrawn", UNTIL_NOON, STILL_OPEN)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changesOfTheForecast")
    void shouldBeANewRevisionWhenTheForecastChanges(String scenario, Occurrence before, Occurrence after) {
        Incidence incidence = stored(before);

        report(incidence, after, incidence.getDescription());

        assertThat(incidence.getRevision()).isEqualTo(5L);
        assertThat(incidence.getOccurrence()).isEqualTo(after);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validIncidenceChanges")
    void shouldBeANewRevisionWhenAnyPartChanges(
            String part, Consumer<Incidence> change, Function<Incidence, Object> getter, Object expected) {
        Incidence incidence = stored(UNTIL_NOON);

        change.accept(incidence);

        assertThat(incidence.getRevision()).isEqualTo(5L);
    }

    @Test
    void shouldKeepTheRevisionWhenOnlyTheCalculatedEndOfAnOpenEndedIncidenceMoves() {
        Incidence incidence = stored(STILL_OPEN);

        report(incidence, OPEN_ONE_HOUR_LATER, incidence.getDescription());

        assertThat(incidence.getRevision()).isEqualTo(4L);
        assertThat(incidence.getOccurrence()).isEqualTo(OPEN_ONE_HOUR_LATER);
    }

    @Test
    void shouldBeASingleNewRevisionWhenTheCalculatedEndAndTheTextChangeTogether() {
        Incidence incidence = stored(STILL_OPEN);

        report(incidence, OPEN_ONE_HOUR_LATER, new Description("New name", "New summary"));

        assertThat(incidence.getRevision()).isEqualTo(5L);
    }

    @Test
    void shouldKeepTheRevisionWhenNothingChanges() {
        Incidence incidence = stored(UNTIL_NOON);

        report(incidence, new Occurrence(START.withZoneSameInstant(java.time.ZoneId.of("Europe/Madrid")), Duration.ofHours(2)),
                incidence.getDescription());

        assertThat(incidence.getRevision()).isEqualTo(4L);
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

        assertThrows(IllegalStateException.class, incidence::dismiss);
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
