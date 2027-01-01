package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpsertIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.service.UpsertIncidenceService;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultAffectedNetwork;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultClassification;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultDescription;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultOccurrence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpsertIncidenceServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");
    private static final String EXTERNAL_ID = "ext-1";
    private static final AffectedNetwork NETWORK = generateDefaultAffectedNetwork();
    private static final String PROVIDER = NETWORK.map().provider();
    private static final Occurrence OCCURRENCE = generateDefaultOccurrence();
    private static final Description DESCRIPTION = generateDefaultDescription();
    private static final Classification CLASSIFICATION = generateDefaultClassification();
    private static final Description NEW_DESCRIPTION = new Description("New name", "New summary");
    private static final Occurrence INSTANTANEOUS = new Occurrence(OCCURRENCE.timestamp(), Duration.ZERO);
    private static final Occurrence TOMORROW = new Occurrence(NOW.atZone(ZoneOffset.UTC).plusDays(1), Duration.ofHours(1));
    private static final Occurrence SINCE_AN_HOUR_AGO = new Occurrence(NOW.atZone(ZoneOffset.UTC).minusHours(1), Duration.ofHours(3), true);
    private static final String NOTICE_ID = EXTERNAL_ID + "/notice";
    private static final Classification INFORMATIONAL = new Classification(Severity.INFORMATIONAL, Cause.MAINTENANCE);

    @Mock
    private IncidencePort incidencePort;
    @Mock
    private IncidenceChangePublisherPort changePublisher;
    private UpsertIncidenceUseCase upsertIncidenceUseCase;

    @BeforeEach
    void setUp() {
        upsertIncidenceUseCase = new UpsertIncidenceService(incidencePort, changePublisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static UpsertIncidenceCommand commandWithTheDefaultData() {
        return new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION);
    }

    private static Incidence storedWithTheDefaultData() {
        return anIncidence().withExternalId(EXTERNAL_ID).build();
    }

    private void whenTheStoreHas(Incidence stored) {
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID)).thenReturn(Optional.ofNullable(stored));
    }

    @Test
    void shouldCreateAndSaveTheIncidenceWhenNoneHasTheExternalIdOfTheProvider() {
        whenTheStoreHas(null);

        UpsertResult result = upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        IncidenceDetails saved = captor.getValue().getIncidenceDetails();
        assertThat(result).isEqualTo(UpsertResult.CREATED);
        assertThat(saved).isEqualTo(new IncidenceDetails(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION, EXTERNAL_ID));
    }

    @Test
    void shouldDoNothingAndReturnUnchangedWhenTheIncidenceHasTheSameData() {
        whenTheStoreHas(storedWithTheDefaultData());

        UpsertResult result = upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort, never()).save(any(Incidence.class));
    }

    @Test
    void shouldNoteThatTheProviderStillReportsTheIncidenceWhenItHasNotChanged() {
        Incidence stored = storedWithTheDefaultData();
        whenTheStoreHas(stored);

        upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        verify(incidencePort).noteReported(stored.getId(), NOW);
    }

    @Test
    void shouldAlsoNoteTheReportThatCreatesOrChangesTheIncidenceBecauseSavingItDoesNot() {
        Incidence stored = storedWithTheDefaultData();
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID)).thenReturn(Optional.empty(), Optional.of(stored));

        upsertIncidenceUseCase.execute(commandWithTheDefaultData());
        upsertIncidenceUseCase.execute(new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION));

        ArgumentCaptor<Incidence> saved = ArgumentCaptor.forClass(Incidence.class);
        InOrder order = inOrder(incidencePort);
        order.verify(incidencePort).save(saved.capture());
        order.verify(incidencePort).noteReported(saved.getValue().getId(), NOW);
        order.verify(incidencePort).save(stored);
        order.verify(incidencePort).noteReported(stored.getId(), NOW);
    }

    @Test
    void shouldOnlyNoteTheReportOfADismissedIncidenceAlthoughItsProviderChangesIt() {
        Incidence dismissed = anIncidence().withExternalId(EXTERNAL_ID).withVersion(3L).dismissed().build();
        whenTheStoreHas(dismissed);

        UpsertResult result = upsertIncidenceUseCase.execute(
                new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION));

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort).noteReported(dismissed.getId(), NOW);
        verify(incidencePort, never()).save(any(Incidence.class));
        verifyNoInteractions(changePublisher);
    }

    static Stream<Arguments> commandsThatDifferInOnePart() {
        AffectedNetwork otherNetwork = new AffectedNetwork(new DataSource(PROVIDER, "map-9"), List.of("line-9"));
        Occurrence otherOccurrence = new Occurrence(OCCURRENCE.timestamp(), Duration.ofMinutes(90));
        Description otherDescription = new Description("New name", "New summary");
        Classification otherClassification = new Classification(Severity.CRITICAL, Cause.STRIKE);

        return Stream.of(
                Arguments.of("affected network",
                        new UpsertIncidenceCommand(EXTERNAL_ID, otherNetwork, OCCURRENCE, DESCRIPTION, CLASSIFICATION)),
                Arguments.of("occurrence",
                        new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, otherOccurrence, DESCRIPTION, CLASSIFICATION)),
                Arguments.of("description",
                        new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, otherDescription, CLASSIFICATION)),
                Arguments.of("classification",
                        new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, otherClassification))
        );
    }

    @ParameterizedTest(name = "should update and save when the {0} differs")
    @MethodSource("commandsThatDifferInOnePart")
    void shouldUpdateAndSaveTheStoredIncidenceWhenAnyPartDiffers(String part, UpsertIncidenceCommand command) {
        Incidence stored = storedWithTheDefaultData();
        var id = stored.getId();
        whenTheStoreHas(stored);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        Incidence saved = captor.getValue();
        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        assertThat(saved).isSameAs(stored);
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(saved.getIncidenceDetails()).isEqualTo(new IncidenceDetails(
                command.affectedNetwork(), command.occurrence(), command.description(), command.classification(), EXTERNAL_ID));
    }

    static Stream<Arguments> switchesBetweenInformationalAndLasting() {
        return Stream.of(
                Arguments.of("informational without duration to moderate with duration",
                        anIncidence().withExternalId(EXTERNAL_ID).withClassification(INFORMATIONAL).withOccurrence(INSTANTANEOUS).build(),
                        commandWithTheDefaultData()),
                Arguments.of("moderate that has not started to informational",
                        anIncidence().withExternalId(EXTERNAL_ID).withOccurrence(TOMORROW).build(),
                        new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, TOMORROW, DESCRIPTION, INFORMATIONAL)),
                Arguments.of("informational without duration to informational with duration",
                        anIncidence().withExternalId(EXTERNAL_ID).withClassification(INFORMATIONAL).withOccurrence(INSTANTANEOUS).build(),
                        new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, INFORMATIONAL))
        );
    }

    @ParameterizedTest(name = "should update in one report: {0}")
    @MethodSource("switchesBetweenInformationalAndLasting")
    void shouldUpdateWhenTheReportSwitchesBetweenInformationalAndLasting(
            String scenario, Incidence stored, UpsertIncidenceCommand command) {
        whenTheStoreHas(stored);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(incidencePort).save(stored);
        assertThat(stored.getClassification()).isEqualTo(command.classification());
        assertThat(stored.getOccurrence()).isEqualTo(command.occurrence());
    }

    @Test
    void shouldReturnUnchangedWhenTheOnlyDifferenceIsTheOrderOfTheLines() {
        whenTheStoreHas(storedWithTheDefaultData());
        AffectedNetwork reordered = new AffectedNetwork(NETWORK.map(), NETWORK.lineExternalIds().reversed());
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, reordered, OCCURRENCE, DESCRIPTION, CLASSIFICATION);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort, never()).save(any(Incidence.class));
    }

    @Test
    void shouldReturnUnchangedWhenTheOnlyDifferenceIsTheZoneOfTheSameInstant() {
        whenTheStoreHas(storedWithTheDefaultData());
        Occurrence inMadrid = new Occurrence(
                OCCURRENCE.timestamp().withZoneSameInstant(ZoneId.of("Europe/Madrid")), OCCURRENCE.duration());

        UpsertResult result = upsertIncidenceUseCase.execute(
                new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, inMadrid, DESCRIPTION, CLASSIFICATION));

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort, never()).save(any(Incidence.class));
        verifyNoInteractions(changePublisher);
    }

    @Test
    void shouldContinueWithTheStoredIncidenceWhenAnotherReportCreatedItFirstAndTheDataIsTheSame() {
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID))
                .thenReturn(Optional.empty(), Optional.of(storedWithTheDefaultData()));
        doThrow(new IncidenceAlreadyExistsException("already exists")).when(incidencePort).save(any(Incidence.class));

        UpsertResult result = upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort, times(1)).save(any(Incidence.class));
    }

    @Test
    void shouldUpdateTheIncidenceCreatedByAnotherReportWhenTheDataDiffers() {
        Incidence createdByTheOther = storedWithTheDefaultData();
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID))
                .thenReturn(Optional.empty(), Optional.of(createdByTheOther));
        doThrow(new IncidenceAlreadyExistsException("already exists")).doNothing().when(incidencePort).save(any(Incidence.class));
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(incidencePort).save(createdByTheOther);
        assertThat(createdByTheOther.getDescription()).isEqualTo(NEW_DESCRIPTION);
    }

    @Test
    void shouldLetTheDuplicatedExternalIdReachTheCallerWhenTheIncidenceStillCannotBeFound() {
        IncidenceAlreadyExistsException duplicated = new IncidenceAlreadyExistsException("already exists");
        whenTheStoreHas(null);
        doThrow(duplicated).when(incidencePort).save(any(Incidence.class));

        assertThatThrownBy(() -> upsertIncidenceUseCase.execute(commandWithTheDefaultData())).isSameAs(duplicated);

        verify(incidencePort, times(2)).findByExternalId(PROVIDER, EXTERNAL_ID);
    }

    @Test
    void shouldReloadAndApplyTheUpdateAgainWhenAnotherTransactionChangedTheIncidence() {
        Incidence loaded = storedWithTheDefaultData();
        Incidence reloaded = storedWithTheDefaultData();
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID)).thenReturn(Optional.of(loaded), Optional.of(reloaded));
        doThrow(new ConcurrentIncidenceUpdateException("changed")).doNothing().when(incidencePort).save(any(Incidence.class));
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(incidencePort).save(loaded);
        verify(incidencePort).save(reloaded);
        assertThat(reloaded.getDescription()).isEqualTo(NEW_DESCRIPTION);
    }

    @Test
    void shouldReturnUnchangedWhenTheOtherTransactionAlreadyAppliedTheSameData() {
        Incidence loaded = storedWithTheDefaultData();
        Incidence reloaded = anIncidence().withExternalId(EXTERNAL_ID).withDescription(NEW_DESCRIPTION).build();
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID)).thenReturn(Optional.of(loaded), Optional.of(reloaded));
        doThrow(new ConcurrentIncidenceUpdateException("changed")).when(incidencePort).save(any(Incidence.class));
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION);

        UpsertResult result = upsertIncidenceUseCase.execute(command);

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort, times(1)).save(any(Incidence.class));
    }

    @Test
    void shouldLetTheConflictReachTheCallerWhenItHappensAgainAfterTheRetry() {
        ConcurrentIncidenceUpdateException conflict = new ConcurrentIncidenceUpdateException("changed");
        when(incidencePort.findByExternalId(PROVIDER, EXTERNAL_ID))
                .thenReturn(Optional.of(storedWithTheDefaultData()), Optional.of(storedWithTheDefaultData()));
        doThrow(conflict).when(incidencePort).save(any(Incidence.class));
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION);

        assertThatThrownBy(() -> upsertIncidenceUseCase.execute(command)).isSameAs(conflict);

        verify(incidencePort, times(2)).save(any(Incidence.class));
    }

    @Test
    void shouldPublishTheCreatedIncidenceWithTheFirstRevision() {
        whenTheStoreHas(null);

        upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        verify(changePublisher).publish(IncidenceChanged.of(captor.getValue()));
        assertThat(publishedChange().revision()).isZero();
    }

    @Test
    void shouldPublishTheUpdatedIncidenceWithItsNextRevision() {
        Incidence stored = anIncidence().withExternalId(EXTERNAL_ID).withVersion(9L).withRevision(4L).build();
        whenTheStoreHas(stored);

        upsertIncidenceUseCase.execute(new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, NEW_DESCRIPTION, CLASSIFICATION));

        assertThat(publishedChange().revision()).isEqualTo(5L);
    }

    @Test
    void shouldSaveAndPublishTheMovedEndOfAnOpenEndedIncidenceWithTheSameRevision() {
        Incidence stored = anIncidence().withExternalId(EXTERNAL_ID).withVersion(9L).withRevision(4L)
                .withOccurrence(new Occurrence(OCCURRENCE.timestamp(), Duration.ofHours(2), true)).build();
        whenTheStoreHas(stored);
        Occurrence oneHourLater = new Occurrence(OCCURRENCE.timestamp(), Duration.ofHours(3), true);

        UpsertResult result = upsertIncidenceUseCase.execute(
                new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, oneHourLater, DESCRIPTION, CLASSIFICATION));

        assertThat(result).isEqualTo(UpsertResult.UPDATED);
        verify(incidencePort).save(stored);
        IncidenceChanged published = publishedChange();
        assertThat(published.revision()).isEqualTo(4L);
        assertThat(published.openEnded()).isTrue();
        assertThat(published.end()).isEqualTo(oneHourLater.endsAt().toInstant());
    }

    @Test
    void shouldEndTheIncidenceThatDisturbedTheServiceAndCreateTheNoticeWhenItsProviderSaysThatItIsSolved() {
        Incidence stored = anIncidence().withExternalId(EXTERNAL_ID).withOccurrence(SINCE_AN_HOUR_AGO).build();
        whenTheStoreHas(stored);
        when(incidencePort.findByExternalId(PROVIDER, NOTICE_ID)).thenReturn(Optional.empty());

        UpsertResult result = upsertIncidenceUseCase.execute(solvedReport());

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort, times(2)).save(captor.capture());
        assertThat(result).isEqualTo(UpsertResult.CREATED);
        assertThat(captor.getAllValues()).extracting(Incidence::getIncidenceDetails).containsExactly(
                new IncidenceDetails(NETWORK, new Occurrence(SINCE_AN_HOUR_AGO.timestamp(), Duration.ofHours(1)),
                        DESCRIPTION, CLASSIFICATION, EXTERNAL_ID),
                new IncidenceDetails(NETWORK, SINCE_AN_HOUR_AGO, NEW_DESCRIPTION, INFORMATIONAL, NOTICE_ID));
        captor.getAllValues().forEach(saved -> verify(changePublisher).publish(IncidenceChanged.of(saved)));
    }

    @Test
    void shouldOnlyNoteBothIncidencesWhenItsProviderRepeatsThatItIsSolved() {
        Incidence ended = anIncidence().withExternalId(EXTERNAL_ID)
                .withOccurrence(new Occurrence(SINCE_AN_HOUR_AGO.timestamp(), Duration.ofMinutes(50))).build();
        Incidence notice = anIncidence().withExternalId(NOTICE_ID).withOccurrence(SINCE_AN_HOUR_AGO)
                .withDescription(NEW_DESCRIPTION).withClassification(INFORMATIONAL).build();
        whenTheStoreHas(ended);
        when(incidencePort.findByExternalId(PROVIDER, NOTICE_ID)).thenReturn(Optional.of(notice));

        UpsertResult result = upsertIncidenceUseCase.execute(solvedReport());

        assertThat(result).isEqualTo(UpsertResult.UNCHANGED);
        verify(incidencePort).noteReported(ended.getId(), NOW);
        verify(incidencePort).noteReported(notice.getId(), NOW);
        verify(incidencePort, never()).save(any(Incidence.class));
        verifyNoInteractions(changePublisher);
    }

    private static UpsertIncidenceCommand solvedReport() {
        return new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, SINCE_AN_HOUR_AGO, NEW_DESCRIPTION, INFORMATIONAL);
    }

    private IncidenceChanged publishedChange() {
        ArgumentCaptor<IncidenceChanged> captor = ArgumentCaptor.forClass(IncidenceChanged.class);
        verify(changePublisher).publish(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldNotPublishAnythingWhenTheReportChangesNothing() {
        whenTheStoreHas(storedWithTheDefaultData());

        upsertIncidenceUseCase.execute(commandWithTheDefaultData());

        verifyNoInteractions(changePublisher);
    }

    @Test
    void shouldNotPublishAnythingWhenSavingFails() {
        whenTheStoreHas(null);
        RuntimeException failure = new RuntimeException("database down");
        doThrow(failure).when(incidencePort).save(any(Incidence.class));
        UpsertIncidenceCommand command = commandWithTheDefaultData();

        assertThatThrownBy(() -> upsertIncidenceUseCase.execute(command)).isSameAs(failure);

        verifyNoInteractions(changePublisher);
    }

}
