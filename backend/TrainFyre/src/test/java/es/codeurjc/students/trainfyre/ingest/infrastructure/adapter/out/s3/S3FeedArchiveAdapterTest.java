package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.unit.DataSize;
import software.amazon.awssdk.awscore.AwsRequestOverrideConfiguration;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Error;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** What a storage that works well does not show. The rest is in the integration test. */
@ExtendWith(MockitoExtension.class)
class S3FeedArchiveAdapterTest {

    private static final FeedReading READING =
            new FeedReading(new FeedSource("renfe", FeedKind.TRIP_UPDATES), Instant.parse("2026-12-27T16:22:25Z"));

    @Mock
    private S3Client s3Client;
    private S3FeedArchiveAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new S3FeedArchiveAdapter(s3Client, new FeedArchiveProperties("bucket", DataSize.ofGigabytes(1)));
    }

    @Test
    void shouldNotWaitLongForASlowStorageBecauseTheNextReadingIsNear() {
        adapter.save(READING, new byte[]{1});

        ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(request.capture(), any(RequestBody.class));
        assertThat(request.getValue().overrideConfiguration().flatMap(AwsRequestOverrideConfiguration::apiCallTimeout))
                .hasValue(Duration.ofSeconds(10));
    }

    @Test
    void shouldFailWhenTheStorageCouldNotDeleteSomeReadings() {
        S3Error error = S3Error.builder().key("feeds/renfe/trip-updates/2026-12-27/162225.gz").code("InternalError").build();
        when(s3Client.deleteObjects(any(DeleteObjectsRequest.class))).thenReturn(DeleteObjectsResponse.builder().errors(error).build());
        List<FeedReading> readings = List.of(READING);

        assertThatThrownBy(() -> adapter.deleteAll(readings))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("InternalError");
    }
}
