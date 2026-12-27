package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.PurgeFeedArchiveUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedRetention;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@AllArgsConstructor
public class PurgeFeedArchiveService implements PurgeFeedArchiveUseCase {

    private final FeedArchivePort feedArchivePort;
    private final FeedRetention retention;

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        List<FeedReading> expired = retention.expired(feedArchivePort.findAll(), now);
        if (!expired.isEmpty()) feedArchivePort.deleteAll(expired);

        return expired.size();
    }
}
