package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.scylla;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.CachedCount;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.UUID;
import java.util.stream.StreamSupport;

/**
 * Stores the incidences in ScyllaDB. The table {@code incidences} has one partition for each incidence, and
 * {@code incidence_ids} finds it by the external id of its provider. There are no transactions between partitions, so
 * the writes that need a guarantee are conditional: a version is only replaced by the next one, and an external id is
 * claimed before its incidence is stored.
 * <p>
 * The statistics cycle deletes the incidences it does not need any more. As a safeguard, every row also expires by
 * itself {@link #KEPT_AFTER_THE_END} after the incidence ends or was last reported, which is as long as the cycle can
 * go back to generate the days it missed, so no incidence is lost before it is counted.
 */
@SecondaryAdapter
public class ScyllaIncidenceAdapter implements IncidencePort {

    static final Duration KEPT_AFTER_THE_END = Duration.ofDays(31);

    private static final Duration TIME_BETWEEN_NOTES = Duration.ofHours(12);
    /** The longest one in seconds the database accepts, 20 years. */
    private static final int MAX_TIME_TO_LIVE = 630_720_000;
    private static final String ID_REQUIRED = "id should not be null";
    private static final String[] SCHEMA = {
            """
            CREATE KEYSPACE IF NOT EXISTS trainfyre
            WITH replication = {'class': 'NetworkTopologyStrategy', 'replication_factor': 1}
            """,
            """
            CREATE TABLE IF NOT EXISTS trainfyre.incidences (
                id uuid PRIMARY KEY, version bigint, provider text, external_id text, map_external_id text,
                line_external_ids frozen<list<text>>, started_at text, duration_nanos bigint, ends_at timestamp,
                name text, summary text, severity text, cause text, last_reported_at timestamp)
            """,
            """
            CREATE TABLE IF NOT EXISTS trainfyre.incidence_ids (
                provider text, external_id text, id uuid, PRIMARY KEY ((provider, external_id)))
            """
    };

    /** The columns that the first version of the table did not have, because creating a table that exists does not add them. */
    private static final Map<String, String> ADDED_COLUMNS =
            Map.of("open_ended", "boolean", "revision", "bigint", "dismissed", "boolean", "last_seen_at", "timestamp");

    private final CqlSession session;
    private final Clock clock;
    private final PreparedStatement write;
    private final PreparedStatement noteSeen;
    private final PreparedStatement selectById;
    private final PreparedStatement selectAll;
    private final PreparedStatement selectByMap;
    private final PreparedStatement selectDates;
    private final CachedCount total;
    private final PreparedStatement deleteById;
    private final PreparedStatement selectClaim;
    private final PreparedStatement writeClaim;
    private final PreparedStatement deleteClaim;

    /** Creates the keyspace, the tables and the columns that do not exist. */
    public ScyllaIncidenceAdapter(CqlSession session, Clock clock) {
        this.session = session;
        this.clock = clock;
        for (String statement : SCHEMA) session.execute(statement);
        addMissingColumns();

        write = session.prepare("""
                UPDATE trainfyre.incidences USING TTL ?
                SET provider = ?, external_id = ?, map_external_id = ?, line_external_ids = ?, started_at = ?,
                    duration_nanos = ?, open_ended = ?, ends_at = ?, name = ?, summary = ?, severity = ?, cause = ?, revision = ?,
                    last_reported_at = ?, dismissed = ?, version = ?
                WHERE id = ? IF version = ?
                """);
        noteSeen = session.prepare("UPDATE trainfyre.incidences USING TTL ? SET last_seen_at = ? WHERE id = ? IF version = ?");
        selectById = session.prepare("SELECT * FROM trainfyre.incidences WHERE id = ?");
        selectAll = session.prepare("SELECT * FROM trainfyre.incidences");
        selectByMap = session.prepare(
                "SELECT * FROM trainfyre.incidences WHERE provider = ? AND map_external_id = ? ALLOW FILTERING");
        selectDates = session.prepare("SELECT id, ends_at, last_reported_at, dismissed FROM trainfyre.incidences");
        total = new CachedCount(() -> notDismissed(selectDates.bind()).count());
        deleteById = session.prepare("DELETE FROM trainfyre.incidences WHERE id = ? IF EXISTS");
        selectClaim = session.prepare("SELECT id FROM trainfyre.incidence_ids WHERE provider = ? AND external_id = ?");
        writeClaim = session.prepare(
                "UPDATE trainfyre.incidence_ids USING TTL ? SET id = ? WHERE provider = ? AND external_id = ? IF id = ?");
        deleteClaim = session.prepare("DELETE FROM trainfyre.incidence_ids WHERE provider = ? AND external_id = ? IF id = ?");
    }

    private void addMissingColumns() {
        Set<String> existing = session.execute("""
                        SELECT column_name FROM system_schema.columns
                        WHERE keyspace_name = 'trainfyre' AND table_name = 'incidences'
                        """).all().stream()
                .map(row -> row.getString("column_name"))
                .collect(Collectors.toSet());
        ADDED_COLUMNS.forEach((name, type) -> {
            if (!existing.contains(name)) {
                session.execute("ALTER TABLE trainfyre.incidences ADD " + name + " " + type);
            }
        });
    }

    /**
     * @throws IncidenceAlreadyExistsException if another incidence of the provider has the same external id
     * @throws ConcurrentIncidenceUpdateException if the incidence was saved by someone else since it was loaded
     */
    @Override
    public void save(Incidence incidence) {
        Objects.requireNonNull(incidence, "incidence should not be null");

        Instant now = clock.instant();
        claimExternalId(incidence, now);
        if (!write(incidence, incidence.versionOnceSaved(), now)) {
            throw new ConcurrentIncidenceUpdateException("the incidence " + incidence.getId() + " was changed by someone else");
        }
        total.invalidate();
    }

    /**
     * @throws NoSuchElementException if no incidence has the id, or it is dismissed
     */
    @Override
    public Incidence findById(UUID id, Class<Incidence> incidenceClass) {
        Objects.requireNonNull(id, ID_REQUIRED);

        return find(id).filter(row -> !IncidenceRow.isDismissed(row)).map(IncidenceRow::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Incidence not found: " + id));
    }

    @Override
    public Optional<Incidence> findByExternalId(String provider, String externalId) {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");

        return findClaim(provider, externalId).flatMap(this::find).map(IncidenceRow::toDomain);
    }

    /** Reads every incidence of the map: they are few and only the statistics cycle asks for them. */
    @Override
    public List<ReportedIncidence> findAllByMapStartingBefore(String provider, String mapExternalId, ZonedDateTime before) {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(before, "before should not be null");

        return notDismissed(selectByMap.bind(provider, mapExternalId))
                .filter(row -> IncidenceRow.startOf(row).isBefore(before))
                .map(IncidenceRow::toReported)
                .toList();
    }

    /** The database cannot filter by dates or skip rows, so it reads every incidence of the map, or all of them. */
    @Override
    public PagedResponse<Incidence> findAll(Pageable pageable, IncidenceFilter filter) {
        Objects.requireNonNull(filter, "filter should not be null");
        if (filter.equals(IncidenceFilter.NONE)) return findAll(pageable);

        BoundStatement candidates = filter.provider() == null
                ? selectAll.bind()
                : selectByMap.bind(filter.provider(), filter.mapExternalId());
        List<Incidence> matching = notDismissed(candidates)
                .map(IncidenceRow::toDomain)
                .filter(filter::matches)
                .toList();
        List<Incidence> content = matching.stream()
                .skip((long) pageable.page() * pageable.size())
                .limit(pageable.size())
                .toList();

        return new PagedResponse<>(content, pageable.page(), pageable.size(), matching.size());
    }

    /**
     * Pages follow the order of the partitions, which is stable but not chronological. The database cannot skip rows, so
     * a page also reads the ones before it.
     */
    @Override
    public PagedResponse<Incidence> findAll(Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable should not be null");

        List<Incidence> content = notDismissed(selectAll.bind())
                .skip((long) pageable.page() * pageable.size())
                .limit(pageable.size())
                .map(IncidenceRow::toDomain)
                .toList();

        return new PagedResponse<>(content, pageable.page(), pageable.size(), total.get());
    }

    /**
     * Deleting an id that no incidence has does nothing.
     */
    @Override
    public Void delete(UUID id) {
        Objects.requireNonNull(id, ID_REQUIRED);

        find(id).ifPresent(this::delete);
        return null;
    }

    /**
     * Writes each report only while the end is not known, and otherwise at most every {@link #TIME_BETWEEN_NOTES}, because
     * the providers repeat their reports every minute. The whole row is written again so all its columns expire later.
     */
    @Override
    public void noteReported(UUID id, Instant now) {
        Objects.requireNonNull(id, ID_REQUIRED);
        Objects.requireNonNull(now, "now should not be null");

        find(id).ifPresent(row -> {
            Incidence incidence = IncidenceRow.toDomain(row);
            Instant savedAt = lastReportOf(row);
            if (savedAt.isBefore(now.minus(TIME_BETWEEN_NOTES))) {
                claimExternalId(incidence, now);
                // If someone changes it meanwhile, that change notes it too.
                write(incidence, incidence.getVersion(), now);
                savedAt = now;
            }
            if (incidence.getOccurrence().openEnded()) {
                // It expires with the rest of the row, which would not be readable with only this column.
                int timeToLive = timeToLive(incidence, savedAt) - (int) Duration.between(savedAt, now).toSeconds();
                session.execute(noteSeen.bind(timeToLive, now, id, incidence.getVersion()));
            }
        });
    }

    @Override
    public int deleteEndedAndNotReportedSince(Instant end, Instant reported) {
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(reported, "reported should not be null");

        return deleteAll(notDismissed(selectDates.bind())
                .filter(row -> Objects.requireNonNull(row.getInstant("ends_at")).isBefore(end) && lastReportOf(row).isBefore(reported)));
    }

    @Override
    public int deleteDismissedAndNotReportedSince(Instant reported) {
        Objects.requireNonNull(reported, "reported should not be null");

        return deleteAll(rowsOf(selectDates.bind())
                .filter(row -> IncidenceRow.isDismissed(row) && lastReportOf(row).isBefore(reported)));
    }

    private int deleteAll(Stream<Row> rows) {
        List<UUID> ids = rows.map(row -> row.getUuid("id")).toList();
        ids.forEach(this::delete);

        return ids.size();
    }

    /** The database cannot filter by a column that the rows of older versions do not have. */
    private Stream<Row> notDismissed(BoundStatement query) {
        return rowsOf(query).filter(row -> !IncidenceRow.isDismissed(row));
    }

    private Stream<Row> rowsOf(BoundStatement query) {
        return StreamSupport.stream(session.execute(query).spliterator(), false);
    }

    private Optional<Row> find(UUID id) {
        return Optional.ofNullable(session.execute(selectById.bind(id)).one());
    }

    private Optional<UUID> findClaim(String provider, String externalId) {
        return Optional.ofNullable(session.execute(selectClaim.bind(provider, externalId)).one()).map(row -> row.getUuid("id"));
    }

    private void delete(Row row) {
        session.execute(deleteById.bind(row.getUuid("id")));
        total.invalidate();
        if (row.getString("external_id") != null) {
            session.execute(deleteClaim.bind(row.getString("provider"), row.getString("external_id"), row.getUuid("id")));
        }
    }

    /** Whether it was written, which only happens if the stored version is still the one the incidence was loaded with. */
    private boolean write(Incidence incidence, long newVersion, Instant now) {
        Object[] columns = IncidenceRow.valuesOf(incidence, now);
        Object[] values = new Object[columns.length + 4];
        values[0] = timeToLive(incidence, now);
        System.arraycopy(columns, 0, values, 1, columns.length);
        values[values.length - 3] = newVersion;
        values[values.length - 2] = incidence.getId();
        values[values.length - 1] = incidence.getVersion();

        return session.execute(write.bind(values)).wasApplied();
    }

    /**
     * Reserves the external id for the incidence, or makes its reservation last longer. A reservation whose incidence is
     * not stored, because it expired or the process stopped before storing it, is taken over.
     */
    private void claimExternalId(Incidence incidence, Instant now) {
        String externalId = incidence.getExternalId();
        if (externalId == null) return;

        String provider = incidence.getAffectedNetwork().provider();
        UUID owner = findClaim(provider, externalId).orElse(null);
        boolean free = owner == null || owner.equals(incidence.getId()) || find(owner).isEmpty();
        if (!free || !session.execute(
                writeClaim.bind(timeToLive(incidence, now), incidence.getId(), provider, externalId, owner)).wasApplied()) {
            throw new IncidenceAlreadyExistsException(
                    "an incidence with external id " + externalId + " already exists for provider " + provider);
        }
    }

    private static Instant lastReportOf(Row row) {
        return Objects.requireNonNull(row.getInstant("last_reported_at"));
    }

    /** In seconds. */
    private static int timeToLive(Incidence incidence, Instant now) {
        Instant end = incidence.getOccurrence().endsAt().toInstant();
        Duration untilTheEnd = end.isAfter(now) ? Duration.between(now, end) : Duration.ZERO;

        return (int) Math.min(untilTheEnd.plus(KEPT_AFTER_THE_END).toSeconds(), MAX_TIME_TO_LIVE);
    }
}
