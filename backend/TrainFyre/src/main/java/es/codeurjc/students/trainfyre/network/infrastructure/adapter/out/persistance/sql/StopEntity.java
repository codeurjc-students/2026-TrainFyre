package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Persistence model of a {@link Stop}, identified by its external id within its map. The database deletes it with its map
 * ({@code ON DELETE CASCADE}), as the lines.
 */
@Entity
@Table(name = "stop")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StopEntity {

    @EmbeddedId
    private StopEntityId id;

    @MapsId("mapId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "map_id", nullable = false, updatable = false)
    private TransportMapEntity map;

    @Column(name = "station_external_id")
    private String stationExternalId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    public StopEntity(Stop stop, TransportMapEntity map) {
        this.id = new StopEntityId(map.getId(), stop.externalId());
        this.map = map;
        this.stationExternalId = stop.stationExternalId();
        this.name = stop.name();
        this.latitude = stop.location().latitude();
        this.longitude = stop.location().longitude();
    }

    public Stop toDomain() {
        return new Stop(id.getExternalId(), stationExternalId, name, new GeoPoint(latitude, longitude));
    }
}
