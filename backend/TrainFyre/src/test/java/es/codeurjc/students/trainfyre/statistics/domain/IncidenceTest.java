package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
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
    void shouldReconstituteWithItsIdVersionAndDetails() {
        Incidence original = anIncidence().withExternalId("ext-7").build();
        IncidenceDetails details = original.getIncidenceDetails();

        Incidence reconstituted = Incidence.reconstitute(original.getId(), 3L, details);

        assertThat(reconstituted.getId()).isEqualTo(original.getId());
        assertThat(reconstituted.getVersion()).isEqualTo(3L);
        assertThat(reconstituted.getIncidenceDetails()).isEqualTo(details);
    }

    static Stream<Executable> reconstitutionsWithANullArgument() {
        IncidenceDetails details = anIncidence().build().getIncidenceDetails();

        return Stream.of(
                () -> Incidence.reconstitute(null, 1L, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), null, details),
                () -> Incidence.reconstitute(UUID.randomUUID(), 1L, null)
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

        assertThrows(IllegalArgumentException.class, () -> Incidence.reconstitute(UUID.randomUUID(), 1L, blank));
    }

    @Test
    void shouldRejectInformationalDetailsWithDurationWhenReconstituting() {
        IncidenceDetails informationalWithDuration = new IncidenceDetails(generateDefaultAffectedNetwork(),
                generateDefaultOccurrence(), generateDefaultDescription(),
                new Classification(Severity.INFORMATIONAL, Cause.OTHER), null);

        assertThrows(IllegalArgumentException.class,
                () -> Incidence.reconstitute(UUID.randomUUID(), 1L, informationalWithDuration));
    }

    @Test
    void shouldRejectInformationalIncidenceWithNonZeroDuration(){

        Classification informalClassification = new Classification(Severity.INFORMATIONAL, Cause.MEDICAL_EMERGENCY);
        Occurrence notZeroDurationOccurrence = new Occurrence(ZonedDateTime.now(), Duration.ofMinutes(30));

        assertThrows(IllegalArgumentException.class, () -> anIncidence().withClassification(informalClassification).withOccurrence(notZeroDurationOccurrence).build());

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
    void shouldNotAllowAnInformationalIncidenceToChangeToNonZeroDuration(){

        Classification informalClassification = new Classification(Severity.INFORMATIONAL, Cause.MEDICAL_EMERGENCY);
        Occurrence zeroDurationOccurrence = new Occurrence(ZonedDateTime.now(), Duration.ZERO);
        Occurrence notZeroDurationOccurrence = new Occurrence(ZonedDateTime.now(), Duration.ofMinutes(30));

        Incidence incidence = anIncidence().withClassification(informalClassification).withOccurrence(zeroDurationOccurrence).build();

        assertThrows(IllegalArgumentException.class, () -> incidence.changeOccurrence(notZeroDurationOccurrence));

    }

    @Test
    void shouldNotAllowAnNonZeroDurationIncidenceToChangeToInformational(){

        Classification criticalClassification = new Classification(Severity.CRITICAL, Cause.MEDICAL_EMERGENCY);
        Classification informalClassification = new Classification(Severity.INFORMATIONAL, Cause.MEDICAL_EMERGENCY);
        Occurrence notZeroDurationOccurrence = new Occurrence(ZonedDateTime.now(), Duration.ofMinutes(30));

        Incidence incidence = anIncidence().withClassification(criticalClassification).withOccurrence(notZeroDurationOccurrence).build();

        assertThrows(IllegalArgumentException.class, () -> incidence.changeClassification(informalClassification));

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
    private static final Occurrence INSTANTANEOUS = new Occurrence(DETAILS_TIMESTAMP, Duration.ZERO);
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

    @Test
    void shouldRejectInformationalClassificationWithDurationWhenChangingDetails() {
        Incidence incidence = anIncidence().build();

        assertThrows(IllegalArgumentException.class,
                () -> incidence.changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, INFORMATIONAL));
    }

    static Stream<Arguments> switchesBetweenInformationalAndLasting() {
        return Stream.of(
                Arguments.of("informational without duration to serious with duration", INFORMATIONAL, INSTANTANEOUS, SERIOUS, LASTING),
                Arguments.of("serious with duration to informational without duration", SERIOUS, LASTING, INFORMATIONAL, INSTANTANEOUS)
        );
    }

    @ParameterizedTest(name = "should allow in one call: {0}")
    @MethodSource("switchesBetweenInformationalAndLasting")
    void shouldAllowSwitchingBetweenInformationalAndLastingInOneCall(
            String scenario, Classification from, Occurrence fromOccurrence, Classification to, Occurrence toOccurrence) {
        Incidence incidence = anIncidence().withClassification(from).withOccurrence(fromOccurrence).build();

        incidence.changeDetails(NEW_NETWORK, toOccurrence, NEW_DESCRIPTION, to);

        assertThat(incidence.getClassification()).isEqualTo(to);
        assertThat(incidence.getOccurrence()).isEqualTo(toOccurrence);
    }

    @Test
    void shouldChangeNothingWhenChangingDetailsFails() {
        Incidence incidence = anIncidence().build();
        IncidenceDetails before = incidence.getIncidenceDetails();

        assertThrows(IllegalArgumentException.class,
                () -> incidence.changeDetails(NEW_NETWORK, LASTING, NEW_DESCRIPTION, INFORMATIONAL));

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

}
