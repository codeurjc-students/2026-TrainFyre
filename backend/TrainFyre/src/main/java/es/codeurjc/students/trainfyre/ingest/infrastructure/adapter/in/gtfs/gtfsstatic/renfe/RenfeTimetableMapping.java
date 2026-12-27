package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsTimetableMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.MapLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.renfe.RenfeRouteId;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** The timetable of the 15 networks of Cercanías, whose routes are the ones of {@link RenfeMapMapping}. */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class RenfeTimetableMapping implements GtfsTimetableMapping {

    @Override
    public String provider() {
        return RenfeMapMapping.PROVIDER_ID;
    }

    @Override
    public Optional<MapLine> lineOf(String routeId) {
        return RenfeRouteId.parse(routeId).map(route -> new MapLine(route.nucleus(), route.line()));
    }
}
