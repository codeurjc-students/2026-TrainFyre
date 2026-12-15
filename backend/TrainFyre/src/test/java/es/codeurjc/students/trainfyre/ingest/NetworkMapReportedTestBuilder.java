package es.codeurjc.students.trainfyre.ingest;

import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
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

    public static NetworkMapReportedTestBuilder aNetworkMapReported() {
        return new NetworkMapReportedTestBuilder();
    }

    public static ReportedLine aLine(String externalId, String shortName, String longName) {
        return new ReportedLine(externalId, new LineName(shortName, longName), TransportMode.BUS, new LineColors("0178BC", "FFFFFF"));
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

    public NetworkMapReported build() {
        return new NetworkMapReported(provider, externalId, description, bounds, lines);
    }
}
