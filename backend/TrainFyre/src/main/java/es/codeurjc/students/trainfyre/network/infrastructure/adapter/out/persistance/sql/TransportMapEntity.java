package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Persistence model of a {@link TransportMap}. The metadata is stored flat, one column per value, so the
 * columns can be indexed and filtered. The lines are owned by the map and are saved and deleted with it.
 * {@code (provider, external_id)} identifies the map in the outside world.
 */
@Entity
@Table(
        name = "transport_map",
        uniqueConstraints = @UniqueConstraint(
                name = TransportMapEntity.SOURCE_CONSTRAINT,
                columnNames = {"provider", "external_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransportMapEntity {

    /** Name of the unique constraint on {@code (provider, external_id)}, so adapters can recognise its violation. */
    static final String SOURCE_CONSTRAINT = "uk_transport_map_source";

    private static final int COUNTRY_LENGTH = 2;
    private static final int URL_LENGTH = 2048;
    private static final int MICROSECONDS = 6;

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Version
    private Long version;

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String timezone;

    @Column(length = COUNTRY_LENGTH)
    private String country;

    @Column(length = URL_LENGTH)
    private String website;

    /** The corners of the bounds in degrees: either the four of them are present or none is. */
    @Column(name = "bounds_south")
    private Double boundsSouth;

    @Column(name = "bounds_west")
    private Double boundsWest;

    @Column(name = "bounds_north")
    private Double boundsNorth;

    @Column(name = "bounds_east")
    private Double boundsEast;

    @Column(name = "last_updated_at", nullable = false, secondPrecision = MICROSECONDS)
    private Instant lastUpdatedAt;

    @OneToMany(
            mappedBy = "map",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private Set<LineEntity> lines = new HashSet<>();

    public TransportMapEntity(TransportMap map) {
        MapMetadata metadata = map.getMapMetadata();

        this.id = map.getId().value();
        this.version = map.getVersion();
        this.provider = metadata.source().provider();
        this.externalId = metadata.source().externalId();
        this.name = metadata.name();
        this.timezone = metadata.timezone().getId();
        this.country = metadata.country();
        this.website = metadata.website() != null ? metadata.website().toString() : null;
        this.lastUpdatedAt = map.getLastUpdatedAt();
        MapBounds bounds = map.getMapBounds();
        if (bounds != null) {
            this.boundsSouth = bounds.southWest().latitude();
            this.boundsWest = bounds.southWest().longitude();
            this.boundsNorth = bounds.northEast().latitude();
            this.boundsEast = bounds.northEast().longitude();
        }

        map.linesByExternalId().forEach(line -> lines.add(new LineEntity(line, this)));
    }

    private MapBounds boundsOrNull() {
        if (boundsSouth == null) return null;

        return new MapBounds(new GeoPoint(boundsSouth, boundsWest), new GeoPoint(boundsNorth, boundsEast));
    }

    public TransportMap toDomain() {
        MapMetadata metadata = new MapMetadata(
                new DataSource(provider, externalId),
                name,
                ZoneId.of(timezone),
                country,
                website != null ? URI.create(website) : null
        );

        return TransportMap.reconstitute(
                new MapId(id),
                version,
                metadata,
                boundsOrNull(),
                lastUpdatedAt,
                lines.stream().map(LineEntity::toDomain).toList()
        );
    }
}
