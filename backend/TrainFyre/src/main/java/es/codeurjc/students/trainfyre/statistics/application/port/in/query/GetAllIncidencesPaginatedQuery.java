package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * @param pageable the page to read, of {@value #MAX_SIZE} incidences at most
 * @param filter which incidences are wanted
 * @throws IllegalArgumentException if the page is larger than the maximum
 */
@QueryModel
public record GetAllIncidencesPaginatedQuery(Pageable pageable, IncidenceFilter filter) {

    public static final int MAX_SIZE = 300;

    public GetAllIncidencesPaginatedQuery {
        if (pageable.size() > MAX_SIZE) throw new IllegalArgumentException("size should not be greater than " + MAX_SIZE);
    }
}
