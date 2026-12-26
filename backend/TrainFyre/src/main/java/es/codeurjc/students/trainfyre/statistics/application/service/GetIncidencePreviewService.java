package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetIncidencePreviewUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidencePreviewQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidencePreview;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * A line that the map does not have, or has no longer, is named with the external id of the provider.
 */
@Service
@AllArgsConstructor
public class GetIncidencePreviewService implements GetIncidencePreviewUseCase {

    private final IncidencePort incidencePort;
    private final TrackedMapPort trackedMapPort;

    @Override
    public IncidencePreview execute(GetIncidencePreviewQuery input) {
        Incidence incidence = incidencePort.findById(input.id(), Incidence.class);

        return new IncidencePreview(
                codesOf(incidence.getAffectedNetwork()),
                incidence.getDescription(),
                incidence.getClassification().severity());
    }

    private List<String> codesOf(AffectedNetwork network) {
        return trackedMapPort.findActiveBySource(network.provider(), network.mapExternalId())
                .map(map -> network.lineExternalIds().stream().map(id -> map.codeOf(id).orElse(id)).toList())
                .orElse(network.lineExternalIds());
    }
}
