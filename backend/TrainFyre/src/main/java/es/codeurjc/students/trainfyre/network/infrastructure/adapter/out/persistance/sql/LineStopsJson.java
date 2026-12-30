package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;

import java.util.List;

/** Where a line stops, as it is stored in the JSON column of the line, because it is always read and written with it. */
record LineStopsJson(List<SequenceJson> sequences, List<String> stopExternalIds) {

    record SequenceJson(String headsign, List<String> stopExternalIds) {
    }

    static LineStopsJson from(LineStops stops) {
        return new LineStopsJson(
                stops.sequences().stream().map(sequence -> new SequenceJson(sequence.headsign(), sequence.stopExternalIds())).toList(),
                stops.stopExternalIds());
    }

    LineStops toDomain() {
        return new LineStops(
                sequences.stream().map(sequence -> new StopSequence(sequence.headsign(), sequence.stopExternalIds())).toList(),
                stopExternalIds);
    }
}
