package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsTripMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Renfe strategy for the trains that are running. Each feed has the trains of all the nuclei of Cercanías, and Renfe
 * publishes both again every 20 seconds. The id of a trip starts with its nucleus and ends with its line
 * ({@code 3060D23657C4}: nucleus 30, train 23657, line C4), and the label of a train may name its platform
 * ({@code C4-23657-PLATF.(8)}).
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class RenfeTripMapping implements GtfsTripMapping {

    public static final String PROVIDER_ID = "renfe";
    public static final String DEFAULT_POSITIONS_URL = "https://gtfsrt.renfe.com/vehicle_positions.pb";
    public static final String DEFAULT_FORECASTS_URL = "https://gtfsrt.renfe.com/trip_updates.pb";

    private static final Pattern TRIP = Pattern.compile("(\\d{2})\\d{2}[A-Z]\\d+[A-Z].*");
    private static final Pattern PLATFORM = Pattern.compile("PLATF\\.\\(([^)]+)\\)");
    private static final String UNKNOWN_STOP = "00000";

    private final URI positionsUri;
    private final URI forecastsUri;

    public RenfeTripMapping(
            @Value("${trainfyre.ingest.renfe.positions-url:" + DEFAULT_POSITIONS_URL + "}") String positionsUrl,
            @Value("${trainfyre.ingest.renfe.forecasts-url:" + DEFAULT_FORECASTS_URL + "}") String forecastsUrl) {
        this.positionsUri = URI.create(positionsUrl);
        this.forecastsUri = URI.create(forecastsUrl);
    }

    @Override
    public String provider() {
        return PROVIDER_ID;
    }

    @Override
    public URI positionsUri() {
        return positionsUri;
    }

    @Override
    public URI forecastsUri() {
        return forecastsUri;
    }

    @Override
    public Optional<String> mapOf(String tripId) {
        Matcher trip = TRIP.matcher(tripId);

        return trip.matches() ? Optional.of(trip.group(1)) : Optional.empty();
    }

    /** Renfe goes on naming the stop that the train has left until it arrives at the next one. */
    @Override
    public VehicleStatus statusInTransit() {
        return VehicleStatus.DEPARTED;
    }

    @Override
    public Optional<String> platformIn(String vehicleLabel) {
        Matcher platform = PLATFORM.matcher(vehicleLabel);

        return platform.find() ? Optional.of(platform.group(1)) : Optional.empty();
    }

    @Override
    public boolean isStop(String stopId) {
        return !stopId.isBlank() && !stopId.equals(UNKNOWN_STOP);
    }
}
