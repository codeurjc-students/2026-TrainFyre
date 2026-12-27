package es.codeurjc.students.trainfyre.ingest.infrastructure.config;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedRetention;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3.FeedArchiveProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gives the rule of how long the readings are kept the days and the size of the configuration. The days are the ones of
 * all the detail of the service, not only of the readings.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(FeedArchiveProperties.class)
public class FeedArchiveConfiguration {

    @Bean
    public FeedRetention feedRetention(FeedArchiveProperties properties, @Value("${trainfyre.service-detail.days}") int detailDays) {
        return new FeedRetention(detailDays, properties.maxSize().toBytes());
    }
}
