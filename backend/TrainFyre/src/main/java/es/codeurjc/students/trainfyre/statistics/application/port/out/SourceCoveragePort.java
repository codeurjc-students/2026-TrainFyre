package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;

import java.util.Optional;

public interface SourceCoveragePort {

    Optional<SourceCoverage> findById(SourceCoverageId id);

    void save(SourceCoverage coverage);
}
