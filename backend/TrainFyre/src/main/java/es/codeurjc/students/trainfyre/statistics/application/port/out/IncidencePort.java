package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.PaginatedPort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores the incidences. A dismissed one is only found by its external id, so its provider does not create it again:
 * every other search behaves as if it did not exist, and the totals do not count it.
 */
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
     * Finds the incidence that a data provider identifies with the given external id, also if it is dismissed.
     *
     * @return the incidence, or empty if the provider has none with that external id
     * @throws NullPointerException if {@code provider} or {@code externalId} is {@code null}
     */
    Optional<Incidence> findByExternalId(String provider, String externalId);

    /**
     * Finds the incidences of a map that start before an instant, whatever their duration, so the caller can keep
     * the ones that touch a period. The instant itself is not included. Each one comes with its last report, if it is noted.
     *
     * @return the incidences found, in no particular order, or an empty list if there are none
     * @throws NullPointerException if an argument is {@code null}
     */
    List<ReportedIncidence> findAllByMapStartingBefore(DataSource map, ZonedDateTime before);

    /**
     * Notes that the provider has just reported an incidence, so it is not deleted although it has ended or is dismissed.
     * It does not change its version. While nobody has said when it ends, each report is noted, to know until when it was
     * seen; otherwise it may be noted only now and then, because reports repeat every minute.
     */
    void noteReported(UUID id, Instant now);

    /**
     * Deletes the incidences that are not dismissed, ended before {@code end} and were last saved or reported before {@code reported}.
     *
     * @return how many incidences were deleted
     */
    int deleteEndedAndNotReportedSince(Instant end, Instant reported);

    /**
     * Deletes the dismissed incidences that were last saved or reported before an instant, although they have not ended.
     *
     * @return how many incidences were deleted
     */
    int deleteDismissedAndNotReportedSince(Instant reported);
}
