package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SpringDataTripRepository extends JpaRepository<TripEntity, TripEntityId> {

    @Query("""
        SELECT t
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.lineExternalId = :line AND t.id.serviceDate = :day
        ORDER BY t.departsAt, t.id.tripExternalId
    """)
    List<TripEntity> findAllOf(@Param("provider") String provider, @Param("map") String mapExternalId,
                               @Param("line") String lineExternalId, @Param("day") LocalDate serviceDate);

    @Query("""
        SELECT t.id
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.lineExternalId <> :line AND t.id.serviceDate = :day
            AND t.id.tripExternalId IN :trips
    """)
    List<TripEntityId> findIdsInOtherLines(@Param("provider") String provider, @Param("map") String mapExternalId, @Param("line") String lineExternalId,
                                           @Param("day") LocalDate serviceDate, @Param("trips") Collection<String> tripExternalIds);

    @Query("""
        SELECT t
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.id.tripExternalId IN :trips
            AND t.id.serviceDate BETWEEN :first AND :last
    """)
    List<TripEntity> findAllBetween(@Param("provider") String provider, @Param("map") String mapExternalId,
                                    @Param("trips") Collection<String> tripExternalIds,
                                    @Param("first") LocalDate first, @Param("last") LocalDate last);

    @Query("""
        SELECT t
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.lineExternalId = :line AND t.seenAt >= :since
        ORDER BY t.departsAt, t.id.tripExternalId
    """)
    List<TripEntity> findAllSeenSince(@Param("provider") String provider, @Param("map") String mapExternalId,
                                      @Param("line") String lineExternalId, @Param("since") Instant since);

    @Query("""
        SELECT t
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.lineExternalId = :line AND t.departsAt >= :since
        ORDER BY t.departsAt, t.id.tripExternalId
    """)
    List<TripEntity> findAllDepartingSince(@Param("provider") String provider, @Param("map") String mapExternalId,
                                           @Param("line") String lineExternalId, @Param("since") Instant since);

    @Query("""
        SELECT COUNT(t) > 0
        FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.id.serviceDate IN :days AND t.departsAt <= :now
    """)
    boolean existsDepartedBy(@Param("provider") String provider, @Param("map") String mapExternalId,
                             @Param("days") Collection<LocalDate> serviceDates, @Param("now") Instant now);

    @Query("""
        SELECT DISTINCT new es.codeurjc.students.trainfyre.trips.domain.LineDay(t.id.provider, t.id.mapExternalId, t.lineExternalId, t.id.serviceDate)
        FROM TripEntity t
    """)
    List<LineDay> findLineDays();

    @Modifying
    @Query("""
        DELETE FROM TripEntity t
        WHERE t.id.provider = :provider AND t.id.mapExternalId = :map AND t.lineExternalId = :line AND t.id.serviceDate = :day
    """)
    int deleteAllOf(@Param("provider") String provider, @Param("map") String mapExternalId,
                    @Param("line") String lineExternalId, @Param("day") LocalDate serviceDate);
}
