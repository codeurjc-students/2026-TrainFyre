package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsTripMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;

/**
 * The Renfe strategy for the trains that are running. Each feed has the trains of all the nuclei of Cercanías, and Renfe
 * publishes both again every 20 seconds.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class RenfeTripMapping implements GtfsTripMapping {

    public static final String PROVIDER_ID = "renfe";
    public static final String DEFAULT_POSITIONS_URL = "https://gtfsrt.renfe.com/vehicle_positions.pb";
    public static final String DEFAULT_FORECASTS_URL = "https://gtfsrt.renfe.com/trip_updates.pb";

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
        return Optional.empty();
    }

    @Override
    public Optional<String> platformIn(String vehicleLabel) {
        return Optional.empty();
    }

    @Override
    public boolean isStop(String stopId) {
        return true;
    }
}
