package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.PaginatedPort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@SecondaryPort
public interface IncidencePort extends EntityPort<Incidence, UUID>, DeletePort<UUID>, PaginatedPort<Incidence> {

    /**
     * Finds a page of the incidences that match a filter, in the same order as without it. The total only counts the
     * ones that match.
     *
     * @throws NullPointerException if an argument is {@code null}
     */
    PagedResponse<Incidence> findAll(Pageable pageable, IncidenceFilter filter);

    /**
     * Finds the incidence that a data provider identifies with the given external id.
     *
     * @return the incidence, or empty if the provider has none with that external id
     * @throws NullPointerException if {@code provider} or {@code externalId} is {@code null}
     */
    Optional<Incidence> findByExternalId(String provider, String externalId);

    /**
     * Finds the incidences of a map that start before an instant, whatever their duration, so the caller can keep
     * the ones that touch a period. The instant itself is not included.
     *
     * @return the incidences found, in no particular order, or an empty list if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    List<Incidence> findAllByMapStartingBefore(String provider, String mapExternalId, ZonedDateTime before);

    /**
     * Notes that the provider still reports an incidence that has not changed, so it is not deleted although it has
     * ended. It does not change its version. It may note it only now and then, because reports repeat every minute.
     */
    void noteReported(UUID id, Instant now);

    /**
     * Deletes the incidences that ended before {@code end} and were last saved or reported before {@code reported}.
     *
     * @return how many incidences were deleted
     */
    int deleteEndedAndNotReportedSince(Instant end, Instant reported);
}
