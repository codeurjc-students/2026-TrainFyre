package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@AllArgsConstructor
@SecondaryAdapter
@Repository
public class StatisticJPARepository implements StatisticPort {

    private final SpringDataStatisticRepository repository;

    @Override
    public void save(Statistic statistic) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Statistic findById(StatisticKey key, Class<Statistic> statisticClass) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public List<Statistic> findAllByTargetAndGranularityBetween(StatisticTarget target, Granularity granularity, LocalDate from, LocalDate to) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
