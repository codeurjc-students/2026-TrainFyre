package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.FeedGtfsAlertMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.renfe.RenfeRouteId;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
 *   <li>The external id is the id of the alert, then the nucleus if there are several, and then the first day of the
 *   window if the text says it ({@code AVISO_1/10/2026-12-05}). So the works of three nights are three incidences,
 *   each one with its date, and not a single one that moves. Only the current or next window is reported: the rest
 *   may still be cancelled.</li>
 * </ul>
 * Alerts that inform about stops and no route, or that have no id, text or start, are skipped, because without
 * a line there is no network to affect.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class RenfeAlertMapping extends FeedGtfsAlertMapping {

    public static final String PROVIDER_ID = "renfe";
    public static final String DEFAULT_FEED_URL = "https://gtfsrt.renfe.com/alerts.pb";

    public RenfeAlertMapping(Clock clock, @Value("${trainfyre.ingest.renfe.alerts-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        super(PROVIDER_ID, clock, feedUrl);
    }

    @Override
    public List<IncidenceReported> toReports(String alertId, Alert alert) {
        Map<String, Set<String>> linesByNucleus = linesByNucleus(alert);
        String text = RenfeText.clean(textOf(alert));
        Instant published = startOf(alert);
        if (alertId.isBlank() || text.isBlank() || published == null || linesByNucleus.isEmpty()) return List.of();

        ZonedDateTime publishedAt = published.atZone(ZONE);
        TimeWindow window = currentOrNext(SpanishSchedule.windowsIn(text, publishedAt, ZONE), publishedAt);
        Classification classification = RenfeClassifier.classify(text.toLowerCase(Locale.ROOT));
        Occurrence occurrence = occurrenceOf(window, classification.severity());
        String day = window.start().equals(publishedAt) ? "" : "/" + window.start().toLocalDate();
        Description description = new Description(
                RenfeText.title(text, classification.severity(), NAME_MAX_LENGTH),
                RenfeText.shorten(text, SUMMARY_MAX_LENGTH));
        boolean severalNuclei = linesByNucleus.size() > 1;

        return linesByNucleus.entrySet().stream()
                .map(nucleus -> new IncidenceReported(
                        PROVIDER_ID,
                        (severalNuclei ? alertId + "/" + nucleus.getKey() : alertId) + day,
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

    private Occurrence occurrenceOf(TimeWindow window, Severity severity) {
        if (severity == Severity.INFORMATIONAL) return new Occurrence(window.start(), Duration.ZERO);

        if (window.end() == null) return openEndedFrom(window.start());

        return new Occurrence(window.start(), Duration.between(window.start(), window.end()));
    }

    /**
     * The window that is happening or the next one; the last one if they have all ended. A text without dates has a
     * single window without an end, which starts when the alert was published.
     */
    private TimeWindow currentOrNext(List<TimeWindow> windows, ZonedDateTime publishedAt) {
        if (windows.isEmpty()) return new TimeWindow(publishedAt, null);

        Instant now = clock.instant();

        return windows.stream()
                .filter(window -> window.end() == null || window.end().toInstant().isAfter(now))
                .findFirst()
                .orElse(windows.getLast());
    }

    private static Map<String, Set<String>> linesByNucleus(Alert alert) {
        Map<String, Set<String>> lines = new LinkedHashMap<>();

        for (EntitySelector informed : alert.getInformedEntityList()) {
            Optional<RenfeRouteId> route = informed.hasRouteId() ? RenfeRouteId.parse(informed.getRouteId()) : Optional.empty();
            route.ifPresent(found -> lines.computeIfAbsent(found.nucleus(), nucleus -> new LinkedHashSet<>()).add(found.line()));
        }

        return lines;
    }
}
