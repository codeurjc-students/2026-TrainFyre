package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StopRepository extends JpaRepository<StopEntity, StopEntityId> {

    @Query("select s from StopEntity s where s.id.mapId = :mapId")
    List<StopEntity> findAllOf(@Param("mapId") UUID mapId);

    /** Deletes the stops of the map in a single statement, and forgets the ones that were loaded. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from StopEntity s where s.id.mapId = :mapId")
    void deleteAllOf(@Param("mapId") UUID mapId);
}
