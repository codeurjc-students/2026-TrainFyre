package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsAlertMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Renfe strategy for GTFS-Realtime alerts: turns an alert of its feed into the incidences it reports, one for
 * each nucleus it informs about. Renfe gives no severity, cause, title or end, and its active period only says
 * when the alert was published, so everything is read from the text:
 * <ul>
 *   <li>A route id is the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5). A
 *   lowercase letter after the line number is a variant of the same line ({@code C4a} is {@code C4}).</li>
 *   <li>The severity and the cause come from its words ({@link RenfeClassifier}), the title and the summary from
 *   the cleaned text ({@link RenfeText}).</li>
 *   <li>The dates and hours the text announces ({@link SpanishSchedule}) give the start and the end: the window
 *   that is happening or, if none is, the next one. If the text has no dates, it starts when the alert was
 *   published and lasts until two hours after the current hour, so it stays active while the alert remains in
 *   the feed and does not change on every poll.</li>
 * </ul>
 * Alerts that inform about stops and no route, or that have no id, text or start, are skipped, because without
 * a line there is no network to affect.
 */
@Component
@Profile("dev")
public class RenfeAlertMapping implements GtfsAlertMapping {

    public static final String PROVIDER = "renfe";
    public static final String DEFAULT_FEED_URL = "https://gtfsrt.renfe.com/alerts.pb";

    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final Pattern ROUTE = Pattern.compile("^(\\d+)T\\d+(.+)$");
    private static final Pattern LINE_VARIANT = Pattern.compile("^(.*\\d)[a-z]$");
    private static final String SPANISH = "es";
    private static final int NAME_MAX_LENGTH = 100;
    private static final int SUMMARY_MAX_LENGTH = 255;
    private static final Duration ACTIVE_UNTIL_AFTER_THE_HOUR = Duration.ofHours(2);

    private final Clock clock;
    private final URI feedUri;

    public RenfeAlertMapping(Clock clock, @Value("${trainfyre.ingest.renfe.alerts-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.clock = clock;
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<IncidenceReported> toReports(String alertId, Alert alert) {
        Map<String, Set<String>> linesByNucleus = linesByNucleus(alert);
        String text = RenfeText.clean(textOf(alert));
        Instant start = startOf(alert);
        if (alertId.isBlank() || text.isBlank() || start == null || linesByNucleus.isEmpty()) return List.of();

        Classification classification = RenfeClassifier.classify(text.toLowerCase(Locale.ROOT));
        Occurrence occurrence = occurrenceOf(start, text, classification.severity());
        Description description = new Description(
                RenfeText.title(text, classification.severity(), NAME_MAX_LENGTH),
                RenfeText.shorten(text, SUMMARY_MAX_LENGTH));
        boolean severalNuclei = linesByNucleus.size() > 1;

        return linesByNucleus.entrySet().stream()
                .map(nucleus -> new IncidenceReported(
                        PROVIDER,
                        severalNuclei ? alertId + "/" + nucleus.getKey() : alertId,
                        new AffectedNetwork(nucleus.getKey(), List.copyOf(nucleus.getValue())),
                        occurrence,
                        description,
                        classification))
                .toList();
    }

    /** The Spanish translation of the description, or the first one; the header if one day Renfe has no description. */
    private static String textOf(Alert alert) {
        TranslatedString text = alert.hasDescriptionText() ? alert.getDescriptionText() : alert.getHeaderText();

        return text.getTranslationList().stream()
                .filter(translation -> translation.getLanguage().toLowerCase(Locale.ROOT).startsWith(SPANISH))
                .findFirst()
                .or(() -> text.getTranslationList().stream().findFirst())
                .map(translation -> translation.getText().strip())
                .orElse("");
    }

    private static Instant startOf(Alert alert) {
        return alert.getActivePeriodCount() > 0 && alert.getActivePeriod(0).hasStart()
                ? Instant.ofEpochSecond(alert.getActivePeriod(0).getStart())
                : null;
    }

    private Occurrence occurrenceOf(Instant published, String text, Severity severity) {
        ZonedDateTime publishedAt = published.atZone(ZONE);
        TimeWindow window = currentOrNext(SpanishSchedule.windowsIn(text, publishedAt, ZONE));
        ZonedDateTime start = window == null ? publishedAt : window.start();
        if (severity == Severity.INFORMATIONAL) return new Occurrence(start, Duration.ZERO);

        ZonedDateTime end = window != null && window.end() != null ? window.end() : openEndFrom(start.toInstant()).atZone(ZONE);

        return new Occurrence(start, Duration.between(start, end));
    }

    /** The window that is happening or the next one; the last one if they have all ended; none if there are none. */
    private TimeWindow currentOrNext(List<TimeWindow> windows) {
        Instant now = clock.instant();

        return windows.stream()
                .filter(window -> window.end() == null || window.end().toInstant().isAfter(now))
                .findFirst()
                .orElse(windows.isEmpty() ? null : windows.getLast());
    }

    private Instant openEndFrom(Instant start) {
        Instant reference = clock.instant().isAfter(start) ? clock.instant() : start;

        return reference.truncatedTo(ChronoUnit.HOURS).plus(ACTIVE_UNTIL_AFTER_THE_HOUR);
    }

    private static Map<String, Set<String>> linesByNucleus(Alert alert) {
        Map<String, Set<String>> lines = new LinkedHashMap<>();

        for (EntitySelector informed : alert.getInformedEntityList()) {
            Matcher route = informed.hasRouteId() ? ROUTE.matcher(informed.getRouteId()) : null;
            if (route != null && route.matches()) {
                lines.computeIfAbsent(route.group(1), nucleus -> new LinkedHashSet<>()).add(lineOf(route.group(2)));
            }
        }

        return lines;
    }

    private static String lineOf(String routeLine) {
        Matcher variant = LINE_VARIANT.matcher(routeLine);

        return variant.matches() ? variant.group(1) : routeLine;
    }
}
