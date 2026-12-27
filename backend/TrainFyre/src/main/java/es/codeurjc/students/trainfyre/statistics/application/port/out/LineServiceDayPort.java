package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;

import java.util.List;
import java.util.Optional;

public interface LineServiceDayPort {

    Optional<LineServiceDay> findById(LineServiceDayId id);

    /** The days that are not compacted, which are the ones that can still change. */
    List<LineServiceDayId> findAllOpenIds();

    /**
     * @throws ConcurrentLineServiceDayUpdateException if the day was saved by someone else since it was read
     */
    void save(LineServiceDay day);
}
