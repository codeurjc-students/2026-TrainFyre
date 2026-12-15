package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

/**
 * What the providers that publish their alerts at a fixed address have in common: who they are, where the feed is,
 * the clock, and the limits of the texts of an incidence and of how long an alert stays active.
 */
public abstract class FeedGtfsAlertMapping implements GtfsAlertMapping {

    protected static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    protected static final String SPANISH = "es";
    protected static final int NAME_MAX_LENGTH = 100;
    protected static final int SUMMARY_MAX_LENGTH = 255;
    protected static final Duration ACTIVE_UNTIL_AFTER_THE_HOUR = Duration.ofHours(2);

    protected final Clock clock;
    private final String provider;
    private final URI feedUri;

    protected FeedGtfsAlertMapping(String provider, Clock clock, String feedUrl) {
        this.provider = provider;
        this.clock = clock;
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return provider;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }
}
