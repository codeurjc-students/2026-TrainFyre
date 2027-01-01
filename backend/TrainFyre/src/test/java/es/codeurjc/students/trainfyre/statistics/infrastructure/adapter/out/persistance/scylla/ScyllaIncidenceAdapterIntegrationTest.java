package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.scylla;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.config.DefaultDriverOption;
import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.cql.Row;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.scylladb.ScyllaDBContainer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.describe;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

@Testcontainers
class ScyllaIncidenceAdapterIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");
    private static final ZonedDateTime START = ZonedDateTime.parse("2026-12-22T09:30:00.123456+01:00[Europe/Madrid]");
    private static final Duration TWO_HOURS = Duration.ofHours(2);
    private static final String PROVIDER = "renfe";

    @Container
    private static final ScyllaDBContainer SCYLLA = new ScyllaDBContainer("scylladb/scylla:2026.4.2")
            .withCommand("--smp 1 --memory 512M --overprovisioned 1 --developer-mode 1");

    private static CqlSession session;

    private ScyllaIncidenceAdapter adapter;

    @BeforeAll
    static void connect() {
        // The driver waits a second after each change of the schema, and every adapter of these tests makes three.
        DriverConfigLoader withoutWaiting = DriverConfigLoader.programmaticBuilder()
                .withDuration(DefaultDriverOption.METADATA_SCHEMA_WINDOW, Duration.ofMillis(1))
                .build();
        session = CqlSession.builder()
                .withConfigLoader(withoutWaiting)
                .addContactPoint(SCYLLA.getContactPoint())
                .withLocalDatacenter("datacenter1")
                .build();
    }

    @AfterAll
    static void disconnect() {
        session.close();
    }

    @BeforeEach
    void setUp() {
        adapter = adapterAt(NOW);
        session.execute("TRUNCATE trainfyre.incidences");
        session.execute("TRUNCATE trainfyre.incidence_ids");
    }

    private static ScyllaIncidenceAdapter adapterAt(Instant now) {
        return new ScyllaIncidenceAdapter(session, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static Incidence reported(String externalId, Occurrence occurrence) {
        return anIncidence().withExternalId(externalId).withOccurrence(occurrence).build();
    }

    private static Incidence reported(String externalId) {
        return reported(externalId, new Occurrence(START, TWO_HOURS));
    }

    @Test
    void shouldReturnEveryDetailOfASavedIncidenceExactlyAsItWas() {
        Incidence incidence = reported("ext-1");

        adapter.save(incidence);
        Incidence found = adapter.findById(incidence.getId(), Incidence.class);

        assertThat(found.getId()).isEqualTo(incidence.getId());
        assertThat(found.getIncidenceDetails()).isEqualTo(incidence.getIncidenceDetails());
        assertThat(found.getVersion()).isZero();
    }

    @Test
    void shouldKeepTheZoneTheRevisionAndThatTheEndIsNotKnown() {
        Occurrence openEnded = new Occurrence(START, TWO_HOURS, true);
        Incidence incidence = reported("ext-1");
        incidence.changeDetails(incidence.getIncidenceDetails().withOccurrence(openEnded));

        adapter.save(incidence);
        Incidence found = adapter.findById(incidence.getId(), Incidence.class);

        assertThat(found.getRevision()).isEqualTo(1L);
        assertThat(found.getOccurrence()).isEqualTo(openEnded);
        assertThat(found.getOccurrence().timestamp().getZone()).isEqualTo(START.getZone());
    }

    @Test
    void shouldReadTheIncidencesOfATableCreatedByVersion020() {
        UUID id = UUID.randomUUID();
        session.execute("DROP TABLE trainfyre.incidences");
        session.execute("""
                CREATE TABLE trainfyre.incidences (
                    id uuid PRIMARY KEY, version bigint, provider text, external_id text, map_external_id text,
                    line_external_ids frozen<list<text>>, started_at text, duration_nanos bigint, ends_at timestamp,
                    name text, summary text, severity text, cause text, last_reported_at timestamp)
                """);
        session.execute("""
                INSERT INTO trainfyre.incidences (id, version, provider, map_external_id, line_external_ids, started_at,
                                                  duration_nanos, name, summary, severity, cause)
                VALUES (%s, 6, 'renfe', 'map-1', ['C1'], '%s', 0, 'Name', 'Summary', 'LOW', 'OTHER')
                """.formatted(id, START));

        Incidence found = adapterAt(NOW).findById(id, Incidence.class);

        assertThat(found.getRevision()).isEqualTo(6L);
        assertThat(found.getOccurrence()).isEqualTo(new Occurrence(START, Duration.ZERO));
    }

    @Test
    void shouldFailWhenNoIncidenceHasTheId() {
        assertThatThrownBy(() -> adapter.findById(UUID.randomUUID(), Incidence.class)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void shouldFindAnIncidenceOnlyByTheExternalIdOfItsProvider() {
        Incidence incidence = reported("ext-1");
        adapter.save(incidence);

        assertThat(adapter.findByExternalId(PROVIDER, "ext-1")).map(Incidence::getId).contains(incidence.getId());
        assertThat(adapter.findByExternalId("adif", "ext-1")).isEmpty();
        assertThat(adapter.findByExternalId(PROVIDER, "ext-2")).isEmpty();
    }

    @Test
    void shouldIncreaseTheVersionWithEachUpdateAndRejectTheOneThatReadAnOlderVersion() {
        Incidence incidence = reported("ext-1");
        adapter.save(incidence);
        Incidence first = adapter.findById(incidence.getId(), Incidence.class);
        Incidence second = adapter.findById(incidence.getId(), Incidence.class);
        describe(first, new Description("First", "First summary"));
        describe(second, new Description("Second", "Second summary"));

        adapter.save(first);

        assertThatThrownBy(() -> adapter.save(second)).isInstanceOf(ConcurrentIncidenceUpdateException.class);
        Incidence stored = adapter.findById(incidence.getId(), Incidence.class);
        assertThat(stored.getVersion()).isEqualTo(1L);
        assertThat(stored.getDescription().name()).isEqualTo("First");
    }

    @Test
    void shouldRejectTheSameExternalIdOfTheSameProviderButAcceptSeveralIncidencesWithoutOne() {
        adapter.save(reported("ext-1"));

        assertThatThrownBy(() -> adapter.save(reported("ext-1"))).isInstanceOf(IncidenceAlreadyExistsException.class);
        assertThatCode(() -> {
            adapter.save(reported(null));
            adapter.save(reported(null));
        }).doesNotThrowAnyException();
    }

    @Test
    void shouldAcceptAnExternalIdLeftBehindByAnIncidenceThatWasNeverStored() {
        session.execute("INSERT INTO trainfyre.incidence_ids (provider, external_id, id) VALUES ('renfe', 'ext-1', uuid())");
        Incidence incidence = reported("ext-1");

        assertThat(adapter.findByExternalId(PROVIDER, "ext-1")).isEmpty();
        adapter.save(incidence);

        assertThat(adapter.findByExternalId(PROVIDER, "ext-1")).map(Incidence::getId).contains(incidence.getId());
    }

    @Test
    void shouldGiveEveryIncidenceOnceAcrossThePagesWithTheTotal() {
        Set<UUID> saved = IntStream.range(0, 7).mapToObj(number -> reported("ext-" + number))
                .peek(adapter::save).map(Incidence::getId).collect(Collectors.toSet());

        List<PagedResponse<Incidence>> pages = IntStream.range(0, 4).mapToObj(page -> adapter.findAll(new Pageable(page, 3))).toList();

        assertThat(pages).extracting(page -> page.content().size()).containsExactly(3, 3, 1, 0);
        assertThat(pages).allSatisfy(page -> assertThat(page.totalElements()).isEqualTo(7));
        assertThat(pages.stream().flatMap(page -> page.content().stream()).map(Incidence::getId)).containsExactlyInAnyOrderElementsOf(saved);
    }

    @Test
    void shouldGiveOnlyTheIncidencesThatMatchTheFilterOnceAcrossThePagesWithTheirTotal() {
        Occurrence ended = new Occurrence(START.minusDays(1), TWO_HOURS);
        List<Incidence> current = IntStream.range(0, 3).mapToObj(number -> reported("ext-" + number)).toList();
        Incidence old = reported("ext-old", ended);
        DataSource map = old.getAffectedNetwork().map();
        current.forEach(adapter::save);
        adapter.save(old);

        assertThat(idsOfPages(new IncidenceFilter(map, null), 4)).hasSize(4).contains(old.getId());
        assertThat(idsOfPages(new IncidenceFilter(null, NOW), 3))
                .containsExactlyInAnyOrderElementsOf(current.stream().map(Incidence::getId).toList());
        assertThat(idsOfPages(new IncidenceFilter(new DataSource("emt-madrid", map.externalId()), NOW), 0)).isEmpty();
        assertThat(idsOfPages(IncidenceFilter.NONE, 4)).hasSize(4);
    }

    /** The ids of the first pages of two incidences, once it is checked that each one says the expected total. */
    private List<UUID> idsOfPages(IncidenceFilter filter, int total) {
        List<PagedResponse<Incidence>> pages = IntStream.range(0, 3).mapToObj(page -> adapter.findAll(new Pageable(page, 2), filter)).toList();

        assertThat(pages).extracting(PagedResponse::totalElements).containsOnly((long) total);

        return pages.stream().flatMap(page -> page.content().stream()).map(Incidence::getId).toList();
    }

    @Test
    void shouldFindTheIncidencesOfAMapThatStartBeforeAnInstant() {
        Incidence before = reported("before", new Occurrence(START.minusDays(1), TWO_HOURS));
        adapter.save(before);
        adapter.save(reported("at-the-instant"));
        adapter.save(anIncidence().withExternalId("other-map").withOccurrence(new Occurrence(START.minusDays(1), TWO_HOURS))
                .withAffectedNetwork(new AffectedNetwork(new DataSource(PROVIDER, "another"), List.of("line-1"))).build());
        DataSource map = before.getAffectedNetwork().map();

        assertThat(adapter.findAllByMapStartingBefore(map, START)).extracting(reported -> reported.details().externalId()).containsExactly("before");
    }

    @Test
    void shouldDeleteAnIncidenceAndFreeItsExternalId() {
        Incidence incidence = reported("ext-1");
        adapter.save(incidence);

        adapter.delete(incidence.getId());
        adapter.delete(incidence.getId());

        assertThat(adapter.findByExternalId(PROVIDER, "ext-1")).isEmpty();
        assertThat(adapter.findAll(new Pageable(0, 10)).totalElements()).isZero();
        assertThatCode(() -> adapter.save(reported("ext-1"))).doesNotThrowAnyException();
    }

    @Test
    void shouldExpireByItselfThirtyOneDaysAfterTheEndSoTheStatisticsCanBeRecoveredBefore() {
        Incidence running = reported("running", new Occurrence(NOW.atZone(ZoneOffset.UTC), Duration.ofDays(10)));
        Incidence ended = reported("ended", new Occurrence(NOW.atZone(ZoneOffset.UTC).minusDays(300), Duration.ZERO));

        adapter.save(running);
        adapter.save(ended);

        assertThat(timeToLiveOf(running)).isCloseTo(Duration.ofDays(41).toSeconds(), within(60L));
        assertThat(timeToLiveOf(ended)).isCloseTo(Duration.ofDays(31).toSeconds(), within(60L));
    }

    @Test
    void shouldLastLongerWithoutChangingTheVersionWhenItsProviderStillReportsIt() {
        Incidence incidence = reported("ext-1");
        adapter.save(incidence);
        Instant muchLater = NOW.plus(Duration.ofDays(20));

        adapter.noteReported(incidence.getId(), muchLater);

        assertThat(adapter.deleteEndedAndNotReportedSince(muchLater, muchLater)).isZero();
        assertThat(adapter.findById(incidence.getId(), Incidence.class).getVersion()).isZero();
        assertThatCode(() -> adapter.noteReported(UUID.randomUUID(), NOW)).doesNotThrowAnyException();
    }

    @Test
    void shouldDeleteOnlyTheIncidencesThatEndedAndAreNoLongerReported() {
        Incidence ended = reported("ended", new Occurrence(START.minusDays(30), TWO_HOURS));
        Incidence running = reported("running", new Occurrence(START.minusDays(30), Duration.ofDays(90)));
        adapter.save(ended);
        adapter.save(running);
        Instant aWeekAgo = NOW.minus(Duration.ofDays(7));

        assertThat(adapter.deleteEndedAndNotReportedSince(aWeekAgo, NOW)).isZero();
        assertThat(adapter.deleteEndedAndNotReportedSince(aWeekAgo, NOW.plusSeconds(1))).isEqualTo(1);

        assertThat(adapter.findByExternalId(PROVIDER, "ended")).isEmpty();
        assertThat(adapter.findByExternalId(PROVIDER, "running")).isPresent();
    }

    private Incidence savedAndDismissed(Incidence incidence) {
        adapter.save(incidence);
        Incidence stored = adapter.findById(incidence.getId(), Incidence.class);
        stored.dismiss();
        adapter.save(stored);

        return incidence;
    }

    @Test
    void shouldFindADismissedIncidenceOnlyByItsExternalId() {
        Incidence seen = reported("seen");
        adapter.save(seen);
        UUID id = savedAndDismissed(reported("dismissed")).getId();
        DataSource map = seen.getAffectedNetwork().map();

        assertThat(adapter.findByExternalId(PROVIDER, "dismissed")).get().matches(Incidence::isDismissed);
        assertThatThrownBy(() -> adapter.findById(id, Incidence.class)).isInstanceOf(NoSuchElementException.class);
        assertThat(adapter.findAllByMapStartingBefore(map, START.plusDays(1)))
                .extracting(reported -> reported.details().externalId()).containsExactly("seen");
        assertThat(idsOfPages(IncidenceFilter.NONE, 1)).containsExactly(seen.getId());
        assertThat(idsOfPages(new IncidenceFilter(map, null), 1)).containsExactly(seen.getId());
    }

    @Test
    void shouldRejectTheExternalIdOfADismissedIncidence() {
        savedAndDismissed(reported("ext-1"));

        assertThatThrownBy(() -> adapter.save(reported("ext-1"))).isInstanceOf(IncidenceAlreadyExistsException.class);
    }

    @Test
    void shouldDeleteADismissedIncidenceOnlyWhenItsProviderNoLongerReportsItAlthoughItHasNotEnded() {
        savedAndDismissed(reported("running", new Occurrence(START, Duration.ofDays(90))));
        savedAndDismissed(reported("reported"));
        adapter.save(reported("not-dismissed"));
        Instant thirtyDaysLater = NOW.plus(Duration.ofDays(30));
        adapter.noteReported(adapter.findByExternalId(PROVIDER, "reported").orElseThrow().getId(), thirtyDaysLater);

        assertThat(adapter.deleteDismissedAndNotReportedSince(NOW)).isZero();
        assertThat(adapter.deleteDismissedAndNotReportedSince(thirtyDaysLater)).isEqualTo(1);

        assertThat(adapter.findByExternalId(PROVIDER, "running")).isEmpty();
        assertThat(adapter.findByExternalId(PROVIDER, "reported")).get().matches(Incidence::isDismissed);
        assertThat(adapter.findByExternalId(PROVIDER, "not-dismissed")).isPresent();
        assertThat(adapter.deleteEndedAndNotReportedSince(thirtyDaysLater, thirtyDaysLater.plusSeconds(1))).isEqualTo(1);
        assertThat(adapter.findByExternalId(PROVIDER, "reported")).isPresent();
    }

    @Test
    void shouldNoteEachReportOfAnIncidenceWithoutAKnownEndAndKeepItWhenItIsEdited() {
        Incidence openEnded = reported("open", new Occurrence(START, TWO_HOURS, true));
        Incidence withAnEnd = reported("closed");
        adapter.save(openEnded);
        adapter.save(withAnEnd);
        Instant aMinuteLater = NOW.plusSeconds(60);

        for (Instant report : List.of(NOW, aMinuteLater)) {
            adapter.noteReported(openEnded.getId(), report);
            adapter.noteReported(withAnEnd.getId(), report);
        }
        Incidence edited = adapter.findById(openEnded.getId(), Incidence.class);
        describe(edited, new Description("Edited", "By an administrator"));
        adapter.save(edited);

        assertThat(lastSeenAt(openEnded)).isEqualTo(aMinuteLater);
        assertThat(lastSeenAt(withAnEnd)).isNull();
        assertThat(adapter.findAllByMapStartingBefore(openEnded.getAffectedNetwork().map(), START.plusDays(1)))
                .extracting(reported -> reported.details().externalId(), ReportedIncidence::lastSeenAt)
                .contains(tuple("open", aMinuteLater), tuple("closed", null));
    }

    /** Otherwise the row would lose everything but that note, and could not be read. */
    @Test
    void shouldNotLetTheNoteOfAReportOutliveTheRestOfTheIncidence() {
        Incidence dismissed = savedAndDismissed(reported("open", new Occurrence(START, Duration.ZERO, true)));
        Duration afterTheLastSave = Duration.ofHours(11);

        adapter.noteReported(dismissed.getId(), NOW.plus(afterTheLastSave));

        assertThat(timeToLiveOf(dismissed, "last_seen_at"))
                .isCloseTo(timeToLiveOf(dismissed) - afterTheLastSave.toSeconds(), within(60L));
    }

    private static Instant lastSeenAt(Incidence incidence) {
        return session.execute("SELECT last_seen_at FROM trainfyre.incidences WHERE id = " + incidence.getId()).one().getInstant(0);
    }

    private static long timeToLiveOf(Incidence incidence) {
        return timeToLiveOf(incidence, "name");
    }

    private static long timeToLiveOf(Incidence incidence, String column) {
        Row row = session.execute("SELECT TTL(" + column + ") FROM trainfyre.incidences WHERE id = " + incidence.getId()).one();
        return row.getInt(0);
    }
}
