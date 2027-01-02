package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedRetention;
import es.codeurjc.students.trainfyre.ingest.application.service.PurgeFeedArchiveService;
import es.codeurjc.students.trainfyre.ingest.domain.archive.ArchivedFeed;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/** On the same storage as the published version, because each one supports a different part of S3. */
@Testcontainers
class S3FeedArchiveAdapterIntegrationTest {

    private static final String BUCKET = "user-avatars";
    private static final String ACCESS_KEY = "GK000000000000000000000000";
    private static final String SECRET = "0".repeat(64);
    private static final String REGION = "garage";
    private static final int PORT = 3900;
    private static final String CONFIGURATION = """
            metadata_dir = "/tmp/meta"
            data_dir = "/tmp/data"
            db_engine = "sqlite"
            replication_factor = 1
            rpc_bind_addr = "[::]:3901"
            rpc_public_addr = "127.0.0.1:3901"
            [s3_api]
            api_bind_addr = "[::]:3900"
            s3_region = "garage"
            """;

    @Container
    private static final GenericContainer<?> GARAGE = new GenericContainer<>("dxflrs/garage:v2.6.0")
            .withCommand("/garage", "server", "--single-node", "--default-bucket")
            .withEnv("GARAGE_DEFAULT_ACCESS_KEY", ACCESS_KEY)
            .withEnv("GARAGE_DEFAULT_SECRET_KEY", SECRET)
            .withEnv("GARAGE_DEFAULT_BUCKET", BUCKET)
            .withEnv("GARAGE_RPC_SECRET", SECRET)
            .withCopyToContainer(Transferable.of(CONFIGURATION), "/etc/garage.toml")
            .withExposedPorts(PORT)
            .waitingFor(Wait.forHttp("/").forPort(PORT).forStatusCode(403));

    private static final FeedSource POSITIONS = new FeedSource("renfe", FeedKind.VEHICLE_POSITIONS);
    private static final FeedSource TIMETABLE = new FeedSource("emt-madrid", FeedKind.TIMETABLE);
    private static final Instant BEFORE_MIDNIGHT = Instant.parse("2026-12-27T23:59:50Z");
    private static final Instant AFTER_MIDNIGHT = Instant.parse("2026-12-28T00:00:10Z");

    private static S3Client client;

    private S3FeedArchiveAdapter adapter;

    @BeforeAll
    static void connect() {
        client = S3Client.builder()
                .endpointOverride(URI.create("http://%s:%d".formatted(GARAGE.getHost(), GARAGE.getMappedPort(PORT))))
                .region(Region.of(REGION))
                .forcePathStyle(true)
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(ACCESS_KEY, SECRET)))
                .build();
    }

    @AfterAll
    static void disconnect() {
        client.close();
    }

    @BeforeEach
    void setUp() {
        keys().forEach(key -> client.deleteObject(request -> request.bucket(BUCKET).key(key)));
        adapter = new S3FeedArchiveAdapter(client, new FeedArchiveProperties(BUCKET, DataSize.ofGigabytes(1)));
    }

    private static List<String> keys() {
        return client.listObjectsV2Paginator(request -> request.bucket(BUCKET)).contents().stream().map(S3Object::key).toList();
    }

    private static byte[] bytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }

    private static void putObject(String key) {
        client.putObject(request -> request.bucket(BUCKET).key(key), RequestBody.fromString("something else"));
    }

    @Test
    void shouldNameEachReadingByItsProviderKindAndUtcTime() {
        adapter.save(new FeedReading(POSITIONS, BEFORE_MIDNIGHT), bytes("a"));
        adapter.save(new FeedReading(TIMETABLE, AFTER_MIDNIGHT), bytes("b"));

        assertThat(keys()).containsExactlyInAnyOrder(
                "feeds/renfe/vehicle-positions/2026-12-27/235950.gz",
                "feeds/emt-madrid/timetable/2026-12-28/000010.gz");
    }

    @Test
    void shouldReadAgainTheLastReadingOfASourceAsItWasSaved() {
        adapter.save(new FeedReading(POSITIONS, AFTER_MIDNIGHT), bytes("last"));
        adapter.save(new FeedReading(POSITIONS, BEFORE_MIDNIGHT), bytes("first"));
        adapter.save(new FeedReading(TIMETABLE, AFTER_MIDNIGHT.plusSeconds(60)), bytes("another source"));

        assertThat(adapter.findLatestContent(POSITIONS)).hasValue(bytes("last"));
    }

    @Test
    void shouldKeepTheReadingsOfTheLastSevenDaysAndTheCurrentTimetableWhenItIsPurgedEveryDay() {
        PurgeFeedArchiveService purge = new PurgeFeedArchiveService(adapter, new FeedRetention(7, DataSize.ofGigabytes(1).toBytes()));
        FeedReading timetable = new FeedReading(TIMETABLE, AFTER_MIDNIGHT);
        adapter.save(timetable, bytes("timetable"));

        for (int day = 0; day < 10; day++) {
            Instant now = AFTER_MIDNIGHT.plus(Duration.ofDays(day));
            adapter.save(new FeedReading(POSITIONS, now), bytes("day " + day));

            assertThat(purge.execute(now)).isEqualTo(day > 7 ? 1 : 0);
        }

        assertThat(adapter.findAll()).extracting(ArchivedFeed::reading).contains(timetable).hasSize(9)
                .filteredOn(reading -> reading.source().equals(POSITIONS))
                .allSatisfy(reading -> assertThat(reading.readAt()).isAfterOrEqualTo(AFTER_MIDNIGHT.plus(Duration.ofDays(2))));
    }

    @Test
    void shouldFindNothingWhenTheSourceHasNoReadings() {
        adapter.save(new FeedReading(POSITIONS, BEFORE_MIDNIGHT), bytes("a"));

        assertThat(adapter.findLatestContent(TIMETABLE)).isEmpty();
    }

    @Test
    void shouldIgnoreWhatIsNotAReadingWhenLookingForTheLastOne() {
        adapter.save(new FeedReading(TIMETABLE, BEFORE_MIDNIGHT), bytes("a"));
        putObject("feeds/emt-madrid/timetable/notes.txt");

        assertThat(adapter.findLatestContent(TIMETABLE)).hasValue(bytes("a"));
    }

    @Test
    void shouldListTheReadingsWithTheSpaceTheyTakeAndIgnoreTheRestOfTheStorage() {
        FeedReading reading = new FeedReading(POSITIONS, BEFORE_MIDNIGHT);
        adapter.save(reading, bytes("a".repeat(10_000)));
        putObject("00000000-0000-0000-0000-000000000001");
        putObject("feeds/renfe/something-else/2026-12-27/235950.gz");
        putObject("feeds/notes.txt");

        assertThat(adapter.findAll()).singleElement().satisfies(feed -> {
            assertThat(feed.reading()).isEqualTo(reading);
            assertThat(feed.size()).isBetween(1L, 1_000L);
        });
    }

    @Test
    void shouldListAndDeleteMoreReadingsThanFitInARequest() {
        List<FeedReading> readings = IntStream.range(0, 1_001)
                .mapToObj(second -> new FeedReading(POSITIONS, BEFORE_MIDNIGHT.plusSeconds(second)))
                .toList();
        readings.parallelStream().forEach(reading -> adapter.save(reading, bytes("a")));
        FeedReading kept = new FeedReading(TIMETABLE, BEFORE_MIDNIGHT);
        adapter.save(kept, bytes("a"));
        assertThat(adapter.findAll()).hasSize(1_002);

        adapter.deleteAll(readings);

        assertThat(adapter.findAll()).extracting(ArchivedFeed::reading).containsExactly(kept);
    }

    @Test
    void shouldDoNothingWhenTheReadingToDeleteIsNotKept() {
        List<FeedReading> notKept = List.of(new FeedReading(POSITIONS, BEFORE_MIDNIGHT));

        assertThatCode(() -> adapter.deleteAll(notKept)).doesNotThrowAnyException();
    }
}
