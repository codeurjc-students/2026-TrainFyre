package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/**
 * What the providers that publish their alerts at a fixed address have in common: who they are, where the feed is,
 * the clock, and the limits of the texts of an incidence and of how long an alert stays active.
 */
public abstract class FeedGtfsAlertMapping implements GtfsAlertMapping {

    protected static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    protected static final String SPANISH = "es";
    protected static final int NAME_MAX_LENGTH = 100;
    protected static final int SUMMARY_MAX_LENGTH = 255;
    private static final Duration ACTIVE_UNTIL_AFTER_THE_HOUR = Duration.ofHours(2);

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

    /** The occurrence of an alert without a known end: a notice is instantaneous, because nobody said how long it applies. */
    protected Occurrence withoutKnownEnd(ZonedDateTime start, Severity severity) {
        return severity == Severity.INFORMATIONAL ? new Occurrence(start, Duration.ZERO) : openEndedFrom(start);
    }

    /**
     * It lasts until two hours after the current hour, so it stays active while the alert is in the feed, without
     * changing on every poll.
     */
    private Occurrence openEndedFrom(ZonedDateTime start) {
        Instant now = clock.instant();
        Instant reference = now.isAfter(start.toInstant()) ? now : start.toInstant();
        Instant calculatedEnd = reference.truncatedTo(ChronoUnit.HOURS).plus(ACTIVE_UNTIL_AFTER_THE_HOUR);

        return new Occurrence(start, Duration.between(start.toInstant(), calculatedEnd), true);
    }
}
