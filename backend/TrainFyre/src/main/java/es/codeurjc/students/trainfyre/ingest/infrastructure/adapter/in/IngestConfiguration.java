package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on the {@code @Scheduled} methods of the ingestion adapters.
 */
@Configuration
@EnableScheduling
public class IngestConfiguration {
}
