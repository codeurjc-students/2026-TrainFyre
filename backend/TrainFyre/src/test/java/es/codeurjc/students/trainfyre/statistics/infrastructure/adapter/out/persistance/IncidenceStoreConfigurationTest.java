package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class IncidenceStoreConfigurationTest {

    private final IncidenceJPARepository sql = mock(IncidenceJPARepository.class);
    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withUserConfiguration(IncidenceStoreConfiguration.class)
            .withBean(IncidenceJPARepository.class, () -> sql)
            .withBean(Clock.class, Clock::systemUTC);

    @Test
    void shouldStoreTheIncidencesInPostgresUnlessAnotherStoreIsConfigured() {
        application.run(context -> assertThat(context.getBean(IncidencePort.class)).isSameAs(sql));
    }

    @Test
    void shouldNotStartWithAStoreThatDoesNotExist() {
        application.withPropertyValues("trainfyre.incidences.store=paper").run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shouldNotStartWhenScyllaIsConfiguredButDoesNotAnswer() {
        application.withPropertyValues("trainfyre.incidences.store=scylla", "trainfyre.incidences.scylla.port=1")
                .run(context -> assertThat(context).hasFailed());
    }
}
