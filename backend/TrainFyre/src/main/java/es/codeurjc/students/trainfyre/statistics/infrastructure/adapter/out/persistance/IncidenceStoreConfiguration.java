package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import com.datastax.oss.driver.api.core.CqlSession;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.scylla.ScyllaIncidenceAdapter;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.net.InetSocketAddress;
import java.time.Clock;

/**
 * Chooses the storage of the incidences with {@code trainfyre.incidences.store}. It is decided when the application
 * starts and not with a condition, because the published image is processed ahead of time and its conditions are
 * already resolved.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IncidenceStoreProperties.class)
public class IncidenceStoreConfiguration {

    @Bean
    @Primary
    public IncidencePort incidencePort(IncidenceStoreProperties properties, IncidenceJPARepository sql, Clock clock) {
        return switch (properties.store()) {
            case POSTGRES -> sql;
            case SCYLLA -> new ScyllaIncidenceAdapter(connectTo(properties.scylla()), clock);
        };
    }

    private static CqlSession connectTo(IncidenceStoreProperties.Scylla scylla) {
        return CqlSession.builder()
                .addContactPoint(new InetSocketAddress(scylla.host(), scylla.port()))
                .withLocalDatacenter(scylla.datacenter())
                .build();
    }
}
