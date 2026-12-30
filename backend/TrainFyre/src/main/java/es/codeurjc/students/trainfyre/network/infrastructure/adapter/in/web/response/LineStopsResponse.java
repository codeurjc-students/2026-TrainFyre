package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Where a line stops, as the API shows it. Both lists are empty if its provider does not say it. */
public record LineStopsResponse(Long lineId, String externalId, List<StopSequenceResponse> stopSequences, List<String> stopExternalIds) {

    /** The headsign is {@code null} if the provider does not say it. */
    public record StopSequenceResponse(String headsign, List<String> stopExternalIds) {

        private static StopSequenceResponse from(StopSequence sequence) {
            return new StopSequenceResponse(sequence.headsign(), sequence.stopExternalIds());
        }
    }

    private static LineStopsResponse from(Line line) {
        LineStops stops = line.getStops();
        if (stops == null) return new LineStopsResponse(line.getId().value(), line.getExternalId(), List.of(), List.of());

        return new LineStopsResponse(line.getId().value(), line.getExternalId(),
                stops.sequences().stream().map(StopSequenceResponse::from).toList(), stops.stopExternalIds());
    }

    /** Sorts them by external id, in natural order, so the response does not depend on how the lines are stored. */
    static List<LineStopsResponse> fromAll(Collection<Line> lines) {
        return lines.stream()
                .map(LineStopsResponse::from)
                .sorted(Comparator.comparing(LineStopsResponse::externalId, NaturalOrder.COMPARATOR))
                .toList();
    }
}
