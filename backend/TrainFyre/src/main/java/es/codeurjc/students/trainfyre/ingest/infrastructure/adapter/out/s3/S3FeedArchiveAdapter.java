package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.s3;

import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.ArchivedFeed;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.awscore.AwsRequestOverrideConfiguration;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Keeps each reading compressed in the storage of the avatars, with a key that says everything about it:
 * {@code feeds/<provider>/<kind>/<UTC date>/<UTC time>.gz}. The keys of a source are in order of time, to the second.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class S3FeedArchiveAdapter implements FeedArchivePort {

    private static final String PREFIX = "feeds/";
    private static final Pattern KEY = Pattern.compile(PREFIX + "([^/]+)/([^/]+)/(\\d{4}-\\d{2}-\\d{2}/\\d{6})\\.gz");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd/HHmmss").withZone(ZoneOffset.UTC);
    private static final Map<String, FeedKind> KINDS =
            Arrays.stream(FeedKind.values()).collect(Collectors.toMap(S3FeedArchiveAdapter::nameOf, Function.identity()));
    /** The most that the storage accepts in a request. */
    private static final int DELETED_AT_ONCE = 1_000;
    /** Short, because the trains are read again in seconds and the reading waits for this. */
    private static final AwsRequestOverrideConfiguration TIMEOUT =
            AwsRequestOverrideConfiguration.builder().apiCallTimeout(Duration.ofSeconds(10)).build();

    private final S3Client s3Client;
    private final FeedArchiveProperties properties;

    @Override
    public void save(FeedReading reading, byte[] content) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(keyOf(reading))
                .overrideConfiguration(TIMEOUT)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(compress(content)));
    }

    @Override
    public Optional<byte[]> findLatestContent(FeedSource source) {
        return list(prefixOf(source))
                .max(Comparator.comparing(feed -> feed.reading().readAt()))
                .map(latest -> read(keyOf(latest.reading())));
    }

    @Override
    public List<ArchivedFeed> findAll() {
        return list(PREFIX).toList();
    }

    /**
     * @throws IllegalStateException if the storage could not delete some of them
     */
    @Override
    public void deleteAll(Collection<FeedReading> readings) {
        List<ObjectIdentifier> objects = readings.stream()
                .map(reading -> ObjectIdentifier.builder().key(keyOf(reading)).build())
                .toList();

        for (int start = 0; start < objects.size(); start += DELETED_AT_ONCE) {
            delete(objects.subList(start, Math.min(start + DELETED_AT_ONCE, objects.size())));
        }
    }

    private void delete(List<ObjectIdentifier> objects) {
        DeleteObjectsResponse response = s3Client.deleteObjects(DeleteObjectsRequest.builder()
                .bucket(properties.bucket())
                .delete(delete -> delete.objects(objects).quiet(true))
                .overrideConfiguration(TIMEOUT)
                .build());

        if (response.hasErrors()) {
            throw new IllegalStateException(response.errors().size() + " readings could not be deleted, such as " + response.errors().getFirst());
        }
    }

    private Stream<ArchivedFeed> list(String prefix) {
        ListObjectsV2Request request = ListObjectsV2Request.builder()
                .bucket(properties.bucket())
                .prefix(prefix)
                .overrideConfiguration(TIMEOUT)
                .build();

        return s3Client.listObjectsV2Paginator(request).contents().stream().flatMap(object -> toFeed(object).stream());
    }

    private byte[] read(String key) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(properties.bucket())
                .key(key)
                .overrideConfiguration(TIMEOUT)
                .build();

        return decompress(s3Client.getObjectAsBytes(request).asByteArrayUnsafe());
    }

    private static String keyOf(FeedReading reading) {
        return prefixOf(reading.source()) + TIME.format(reading.readAt()) + ".gz";
    }

    private static String prefixOf(FeedSource source) {
        return PREFIX + source.provider() + "/" + nameOf(source.kind()) + "/";
    }

    private static String nameOf(FeedKind kind) {
        return kind.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Empty if the object is not a reading. */
    private static Optional<ArchivedFeed> toFeed(S3Object object) {
        Matcher key = KEY.matcher(object.key());
        if (!key.matches() || !KINDS.containsKey(key.group(2))) return Optional.empty();

        FeedSource source = new FeedSource(key.group(1), KINDS.get(key.group(2)));

        return Optional.of(new ArchivedFeed(new FeedReading(source, TIME.parse(key.group(3), Instant::from)), object.size()));
    }

    private static byte[] compress(byte[] content) {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        return compressed.toByteArray();
    }

    private static byte[] decompress(byte[] compressed) {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            return gzip.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
