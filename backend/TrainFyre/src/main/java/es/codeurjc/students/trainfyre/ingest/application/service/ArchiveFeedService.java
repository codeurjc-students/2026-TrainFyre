package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ArchiveFeedService implements ArchiveFeedUseCase {

    private final FeedArchivePort feedArchivePort;

    @CommandHandler
    @Override
    public Void execute(ArchiveFeedCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
