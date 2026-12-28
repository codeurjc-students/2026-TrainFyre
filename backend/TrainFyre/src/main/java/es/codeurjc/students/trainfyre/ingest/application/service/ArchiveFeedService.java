package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers the digest of the last reading of each source instead of its bytes, because a timetable takes several
 * megabytes. After a restart it takes it from the last reading that is kept.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArchiveFeedService implements ArchiveFeedUseCase {

    private final FeedArchivePort feedArchivePort;
    private final Map<FeedSource, String> lastDigests = new ConcurrentHashMap<>();

    @CommandHandler
    @Override
    public Void execute(ArchiveFeedCommand input) {
        FeedSource source = input.getReading().source();
        String digest = digestOf(input.getContent());

        if (!digest.equals(lastDigestOf(source))) {
            // If saving fails, the storage may have kept it anyway, so the next reading has to ask it again.
            lastDigests.remove(source);
            feedArchivePort.save(input.getReading(), input.getContent());
        }
        lastDigests.put(source, digest);

        return null;
    }

    private String lastDigestOf(FeedSource source) {
        String remembered = lastDigests.get(source);
        if (remembered != null) return remembered;

        try {
            return feedArchivePort.findLatestContent(source).map(ArchiveFeedService::digestOf).orElse(null);
        } catch (RuntimeException damaged) {
            // It can be listed and not read, for example after a power cut. It must not stop the next ones.
            log.warn("The last reading of {} {} cannot be read, so the new one is kept: {}", source.provider(), source.kind(), damaged.toString());
            return null;
        }
    }

    private static String digestOf(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
