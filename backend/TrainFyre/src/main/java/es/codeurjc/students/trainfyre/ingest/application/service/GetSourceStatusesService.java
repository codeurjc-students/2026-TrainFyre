package es.codeurjc.students.trainfyre.ingest.application.service;

import es.codeurjc.students.trainfyre.ingest.application.port.in.GetSourceStatusesUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.query.GetSourceStatusesQuery;
import es.codeurjc.students.trainfyre.ingest.application.port.out.SourceStatusPort;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@AllArgsConstructor
public class GetSourceStatusesService implements GetSourceStatusesUseCase {

    private static final Comparator<FeedSource> BY_PROVIDER_AND_KIND = Comparator.comparing(FeedSource::provider).thenComparing(FeedSource::kind);

    private final SourceStatusPort sourceStatusPort;

    @Override
    public List<SourceStatus> execute(GetSourceStatusesQuery input) {
        return sourceStatusPort.findAll().stream()
                .sorted(Comparator.comparing(SourceStatus::getSource, BY_PROVIDER_AND_KIND))
                .toList();
    }
}
