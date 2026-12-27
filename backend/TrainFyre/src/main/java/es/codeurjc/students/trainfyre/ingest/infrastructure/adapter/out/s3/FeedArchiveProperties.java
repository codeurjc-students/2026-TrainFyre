package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

/**
 * Where the readings are kept and how much they can take.
 */
@Validated
@ConfigurationProperties(prefix = "trainfyre.feed-archive")
public record FeedArchiveProperties(@NotBlank String bucket, @NotNull DataSize maxSize) {
}
