package es.codeurjc.students.trainfyre.ingest;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LineStops;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;
import es.codeurjc.students.trainfyre.ingest.domain.StopSequence;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;

public class NetworkMapReportedTestBuilder {

    private String provider = "emt-madrid";
    private String externalId = "madrid";
    private MapDescription description = new MapDescription(
            "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es"));
    private MapBounds bounds;
    private List<ReportedLine> lines = List.of(
            aLine("001", "1", "Plaza de Cristo Rey - Prosperidad"),
            aLine("027", "27", "Glorieta de Embajadores - Plaza de Castilla"));
    private List<ReportedStop> stops = List.of();

    public static NetworkMapReportedTestBuilder aNetworkMapReported() {
        return new NetworkMapReportedTestBuilder();
    }

    public static ReportedLine aLine(String externalId, String shortName, String longName) {
        return new ReportedLine(externalId, new LineName(shortName, longName), TransportMode.BUS, new LineColors("0178BC", "FFFFFF"));
    }

    /** A line that goes through these stops and comes back. */
    public static ReportedLine aLineWithStops(String... stopExternalIds) {
        List<String> stops = List.of(stopExternalIds);
        return new ReportedLine("027", new LineName("27", "Glorieta de Embajadores - Plaza de Castilla"), TransportMode.BUS, null, null,
                new LineStops(List.of(new StopSequence("Plaza de Castilla", stops), new StopSequence("Embajadores", stops.reversed())), stops));
    }

    public static ReportedStop aStop(String externalId) {
        return new ReportedStop(externalId, null, "Stop " + externalId, new GeoPoint(40.4, -3.7));
    }

    public NetworkMapReportedTestBuilder withProvider(String provider) {
        this.provider = provider;
        return this;
    }

    public NetworkMapReportedTestBuilder withExternalId(String externalId) {
        this.externalId = externalId;
        return this;
    }

    public NetworkMapReportedTestBuilder withDescription(MapDescription description) {
        this.description = description;
        return this;
    }

    public NetworkMapReportedTestBuilder withBounds(MapBounds bounds) {
        this.bounds = bounds;
        return this;
    }

    public NetworkMapReportedTestBuilder withLines(List<ReportedLine> lines) {
        this.lines = lines;
        return this;
    }

    public NetworkMapReportedTestBuilder withStops(ReportedStop... stops) {
        this.stops = List.of(stops);
        return this;
    }

    public NetworkMapReported build() {
        return new NetworkMapReported(provider, externalId, description, bounds, lines, stops);
    }
}
