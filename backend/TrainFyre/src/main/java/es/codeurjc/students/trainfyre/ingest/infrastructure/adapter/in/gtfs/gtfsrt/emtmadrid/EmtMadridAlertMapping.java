package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsAlertMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The EMT Madrid strategy for GTFS-Realtime alerts. EMT follows the standard closely: every alert has a header, a
 * cause, an effect, a description and an active period with an end, and informs about one bus line (a work that
 * affects several lines is repeated as one alert for each). So the only thing to deduce is the severity, which
 * EMT does not give, and it comes from the effect. All the lines belong to the single map of EMT Madrid, and each
 * route id is the external id of its line.
 * <p>
 * Alerts that inform about stops and no route, or that have no id, text or start, are skipped, because without a
 * line there is no network to affect.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class EmtMadridAlertMapping implements GtfsAlertMapping {

    public static final String PROVIDER_ID = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://openapi.emtmadrid.es/v1/bus/servicealerts/proto";

    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final String SPANISH = "es";
    private static final int NAME_MAX_LENGTH = 100;
    private static final int SUMMARY_MAX_LENGTH = 255;
    private static final Duration ACTIVE_UNTIL_AFTER_THE_HOUR = Duration.ofHours(2);

    private final Clock clock;
    private final URI feedUri;

    public EmtMadridAlertMapping(Clock clock, @Value("${trainfyre.ingest.emt-madrid.alerts-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.clock = clock;
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return PROVIDER_ID;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<IncidenceReported> toReports(String alertId, Alert alert) {
        List<String> lines = linesOf(alert);
        String header = textOf(alert.getHeaderText());
        String description = textOf(alert.getDescriptionText());
        List<TimeRange> periods = alert.getActivePeriodList().stream().filter(TimeRange::hasStart).toList();
        if (alertId.isBlank() || lines.isEmpty() || (header.isBlank() && description.isBlank()) || periods.isEmpty()) {
            return List.of();
        }

        Classification classification = new Classification(severityOf(alert.getEffect()), causeOf(alert.getCause()));

        return List.of(new IncidenceReported(
                PROVIDER_ID,
                alertId,
                new AffectedNetwork(MAP_EXTERNAL_ID, lines),
                occurrenceOf(currentOrNext(periods), classification.severity()),
                new Description(
                        shorten(header.isBlank() ? description : header, NAME_MAX_LENGTH),
                        shorten(description.isBlank() ? header : description, SUMMARY_MAX_LENGTH)),
                classification));
    }

    private static List<String> linesOf(Alert alert) {
        return alert.getInformedEntityList().stream()
                .filter(EntitySelector::hasRouteId)
                .map(EntitySelector::getRouteId)
                .filter(route -> !route.isBlank())
                .distinct()
                .toList();
    }

    /** The Spanish translation, or the first one, without HTML entities or repeated spaces. */
    private static String textOf(TranslatedString text) {
        Optional<TranslatedString.Translation> translation = text.getTranslationList().stream()
                .filter(candidate -> candidate.getLanguage().toLowerCase(Locale.ROOT).startsWith(SPANISH))
                .findFirst()
                .or(() -> text.getTranslationList().stream().findFirst());

        return translation
                .map(found -> HtmlUtils.htmlUnescape(found.getText()).replace('\u00A0', ' ').replaceAll("\\s+", " ").strip())
                .orElse("");
    }

    /** At most {@code maxLength} characters, cut at a word and ending in an ellipsis when it was longer. */
    private static String shorten(String text, int maxLength) {
        if (text.length() <= maxLength) return text;

        String cut = text.substring(0, maxLength - 1);
        int lastSpace = cut.lastIndexOf(' ');

        return (lastSpace > maxLength / 2 ? cut.substring(0, lastSpace) : cut).stripTrailing() + "…";
    }

    /** The period that is happening or the next one; the last one if they have all ended. */
    private TimeRange currentOrNext(List<TimeRange> periods) {
        long now = clock.instant().getEpochSecond();

        return periods.stream()
                .filter(period -> !period.hasEnd() || period.getEnd() > now)
                .findFirst()
                .orElse(periods.getLast());
    }

    private Occurrence occurrenceOf(TimeRange period, Severity severity) {
        Instant start = Instant.ofEpochSecond(period.getStart());
        ZonedDateTime startsAt = start.atZone(ZONE);
        if (severity == Severity.INFORMATIONAL) return new Occurrence(startsAt, Duration.ZERO);

        Instant end = period.hasEnd() ? Instant.ofEpochSecond(period.getEnd()) : openEndFrom(start);

        return new Occurrence(startsAt, Duration.between(start, end));
    }

    /** With no end the alert stays active while it is in the feed, without changing on every poll. */
    private Instant openEndFrom(Instant start) {
        Instant reference = clock.instant().isAfter(start) ? clock.instant() : start;

        return reference.truncatedTo(ChronoUnit.HOURS).plus(ACTIVE_UNTIL_AFTER_THE_HOUR);
    }

    private static Severity severityOf(Alert.Effect effect) {
        return switch (effect) {
            case NO_SERVICE -> Severity.HIGH;
            case REDUCED_SERVICE, SIGNIFICANT_DELAYS, DETOUR, MODIFIED_SERVICE -> Severity.MODERATE;
            case ADDITIONAL_SERVICE, NO_EFFECT -> Severity.INFORMATIONAL;
            default -> Severity.LOW;
        };
    }

    private static Cause causeOf(Alert.Cause cause) {
        return switch (cause) {
            case CONSTRUCTION, MAINTENANCE -> Cause.MAINTENANCE;
            case TECHNICAL_PROBLEM -> Cause.TECHNICAL_PROBLEM;
            case STRIKE -> Cause.STRIKE;
            case WEATHER -> Cause.WEATHER;
            case MEDICAL_EMERGENCY -> Cause.MEDICAL_EMERGENCY;
            case POLICE_ACTIVITY -> Cause.POLICE_ACTION;
            case HOLIDAY -> Cause.HOLIDAY;
            default -> Cause.OTHER;
        };
    }
}
