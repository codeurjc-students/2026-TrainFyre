package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * Turns every map reported by the ingest module into an upsert of the network module. It runs in the thread and
 * transaction of whoever publishes the event, so a failure of the upsert reaches the publisher. Modes are
 * translated to line types by name: both modules must keep the same constants. A line without colors gets the
 * default ones of its external id. The bounds, the geometries and the stops are copied as they come, latitude first in
 * both modules, and absent ones stay absent so the stored ones are kept.
 */
@Slf4j
@Component
@PrimaryAdapter
@AllArgsConstructor
public class NetworkMapReportedListener {

    private final UpsertTransportMapUseCase upsertTransportMapUseCase;
    private final Clock clock;

    @EventListener
    public void onNetworkMapReported(NetworkMapReported event) {
        Objects.requireNonNull(event, "event should not be null");

        UpsertResult result = upsertTransportMapUseCase.execute(toCommand(event));
        log.info("Map {}/{} reported: {}", event.provider(), event.externalId(), result);
    }

    private UpsertTransportMapCommand toCommand(NetworkMapReported event) {
        var description = event.description();
        MapMetadata metadata = new MapMetadata(
                new DataSource(event.provider(), event.externalId()),
                description.name(),
                description.timezone(),
                description.country(),
                description.website());

        return new UpsertTransportMapCommand(
                metadata,
                toBounds(event.bounds()),
                event.lines().stream().map(NetworkMapReportedListener::toLine).toList(),
                event.stops().stream().map(NetworkMapReportedListener::toStop).toList(),
                Instant.now(clock));
    }

    private static MapBounds toBounds(es.codeurjc.students.trainfyre.ingest.domain.MapBounds bounds) {
        return bounds == null ? null : new MapBounds(toPoint(bounds.southWest()), toPoint(bounds.northEast()));
    }

    private static LineGeometry toGeometry(es.codeurjc.students.trainfyre.ingest.domain.LineGeometry geometry) {
        return geometry == null ? null : new LineGeometry(geometry.paths().stream()
                .map(path -> new LinePath(path.points().stream().map(NetworkMapReportedListener::toPoint).toList()))
                .toList());
    }

    private static GeoPoint toPoint(es.codeurjc.students.trainfyre.ingest.domain.GeoPoint point) {
        return new GeoPoint(point.latitude(), point.longitude());
    }

    private static Line toLine(ReportedLine line) {
        return Line.createLine(line.externalId(), new LineData(
                new LineName(line.name().shortName(), line.name().longName()),
                LineType.valueOf(line.mode().name()),
                toColors(line),
                toGeometry(line.geometry()),
                toLineStops(line.stops())));
    }

    private static LineColors toColors(ReportedLine line) {
        return line.colors() == null
                ? LineColors.defaultFor(line.externalId())
                : new LineColors(new HexColor(line.colors().color()), new HexColor(line.colors().textColor()));
    }

    private static LineStops toLineStops(es.codeurjc.students.trainfyre.ingest.domain.LineStops stops) {
        return stops == null ? null : new LineStops(
                stops.sequences().stream().map(sequence -> new StopSequence(sequence.headsign(), sequence.stopExternalIds())).toList(),
                stops.stopExternalIds());
    }

    private static Stop toStop(ReportedStop stop) {
        return new Stop(stop.externalId(), stop.stationExternalId(), stop.name(), toPoint(stop.location()));
    }
}
