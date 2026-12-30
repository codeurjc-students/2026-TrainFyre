package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsTimetableMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.MapLine;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The timetable of the buses of {@link EmtMadridMapMapping}, whose lines are the routes. Its zip also has a
 * {@code frequencies.txt}, which is not read: it says again, as a frequency, the same trips that are listed one by one.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class EmtMadridTimetableMapping implements GtfsTimetableMapping {

    @Override
    public String provider() {
        return EmtMadridMapMapping.PROVIDER_ID;
    }

    @Override
    public Optional<MapLine> lineOf(String routeId) {
        return Optional.ofNullable(routeId).map(line -> new MapLine(EmtMadridMapMapping.MAP_EXTERNAL_ID, line));
    }

    /** Its ids are the order of each trip in its line, so a trip more in the morning changes the ones of the whole day. */
    @Override
    public boolean keepsTripIds() {
        return false;
    }

    /** There are more than 37,000 on a working day and nothing is known of how the buses go. */
    @Override
    public boolean keepsDetail() {
        return false;
    }
}
