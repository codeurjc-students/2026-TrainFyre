package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.GetLatestFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class GetLatestFeedService implements GetLatestFeedUseCase {

    private final FeedArchivePort feedArchivePort;

    @Override
    public Optional<byte[]> execute(FeedSource input) {
        return feedArchivePort.findLatestContent(input);
    }
}
