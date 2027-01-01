package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LineServiceDayPort {

    Optional<LineServiceDay> findById(LineServiceDayId id);

    /**
     * The days of some lines of a map between two dates, both included, in no particular order. If it is not known how any of
     * their trips went there are none, because they are many and they say nothing.
     */
    List<LineServiceDay> findAllBetween(
            DataSource map, Collection<String> lineExternalIds, LocalDate from, LocalDate to);

    /** The days that are not compacted, which are the ones that can still change. */
    List<LineServiceDayId> findAllOpenIds();

    /**
     * @throws ConcurrentLineServiceDayUpdateException if the day was saved by someone else since it was read
     */
    void save(LineServiceDay day);
}
