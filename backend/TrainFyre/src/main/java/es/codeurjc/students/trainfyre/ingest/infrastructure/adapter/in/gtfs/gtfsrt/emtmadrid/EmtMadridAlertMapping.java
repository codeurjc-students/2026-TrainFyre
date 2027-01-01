package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.FeedGtfsAlertMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The EMT Madrid strategy for GTFS-Realtime alerts. EMT follows the standard closely: every alert has a header, a
 * cause, an effect, a description and an active period with an end, and informs about one bus line. A notice that
 * affects several lines is repeated for each one with the id {@code <UUID of the notice>-<line>}, so the external id is
 * only the UUID and the poller joins the lines. That suffix is the code of the line for the public ({@code M1}), not
 * its id ({@code 601}). All the lines belong to the single map of EMT Madrid, and each route id is the external id of
 * its line. Two things are deduced: the severity, which EMT does not give, from the effect; and that the end is not
 * known when the text says "a fin de obras", because the period then ends on a made up date, months later. The header ends
 * with the lines that EMT counts ("Afectadas 3 líneas de EMT."), which are left out of the name.
 * <p>
 * EMT sometimes writes a wrong date, and the notice ends before it starts. It then starts when it is first read, and it is
 * skipped if it is already over.
 * <p>
 * Alerts that inform about stops and no route, or that have no id, text or start, are skipped, because without a
 * line there is no network to affect.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class EmtMadridAlertMapping extends FeedGtfsAlertMapping {

    public static final String PROVIDER_ID = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://openapi.emtmadrid.es/v1/bus/servicealerts/proto";

    private static final Pattern NOTICE_AND_LINE =
            Pattern.compile("(\\p{XDigit}{8}(?:-\\p{XDigit}{4}){3}-\\p{XDigit}{12})-.+");

    private static final String LINE_COUNT_START = "afectad";
    private static final Pattern LINE_COUNT = Pattern.compile(
            LINE_COUNT_START + "[ao]s? (?:todas las líneas|\\d+ líneas?|líneas? \\S+) de EMT\\.?",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.CANON_EQ);

    private static final Pattern UNTIL_THE_END_OF_THE_WORKS =
            Pattern.compile("\\ba fin de (?:las )?obras\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /** When each notice with the dates the wrong way round was first read, so that it does not change in every reading. */
    private final Map<String, Instant> firstReadings = new ConcurrentHashMap<>();

    public EmtMadridAlertMapping(Clock clock, @Value("${trainfyre.ingest.emt-madrid.alerts-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        super(PROVIDER_ID, clock, feedUrl);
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

        String notice = noticeOf(alertId);
        TimeRange period = currentOrNext(periods);
        Instant start = startOf(notice, period);
        if (endsBefore(period, start)) return List.of();

        Classification classification = new Classification(severityOf(alert.getEffect()), causeOf(alert.getCause()));

        return List.of(new IncidenceReported(
                PROVIDER_ID,
                notice,
                new AffectedNetwork(MAP_EXTERNAL_ID, lines),
                occurrenceOf(start, period, description),
                new Description(
                        shorten(header.isBlank() ? description : withoutLineCount(header), NAME_MAX_LENGTH),
                        shorten(description.isBlank() ? header : description, SUMMARY_MAX_LENGTH)),
                classification));
    }

    private static String noticeOf(String alertId) {
        Matcher matcher = NOTICE_AND_LINE.matcher(alertId);

        return matcher.matches() ? matcher.group(1) : alertId;
    }

    private static String withoutLineCount(String header) {
        int start = header.toLowerCase(Locale.ROOT).lastIndexOf(LINE_COUNT_START);
        if (start < 0 || !LINE_COUNT.matcher(header.substring(start)).matches()) return header;

        int end = start;
        while (end > 0 && ". ".indexOf(header.charAt(end - 1)) >= 0) end--;

        return end == 0 || end == start ? header : header.substring(0, end);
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

    /** The one of the period or, if EMT wrote the dates the wrong way round, when the notice was first read. */
    private Instant startOf(String notice, TimeRange period) {
        Instant start = Instant.ofEpochSecond(period.getStart());

        return endsBefore(period, start) ? firstReadings.computeIfAbsent(notice, ignored -> clock.instant()) : start;
    }

    private static boolean endsBefore(TimeRange period, Instant start) {
        return period.hasEnd() && Instant.ofEpochSecond(period.getEnd()).isBefore(start);
    }

    private Occurrence occurrenceOf(Instant start, TimeRange period, String text) {
        ZonedDateTime startsAt = start.atZone(ZONE);
        if (!period.hasEnd() || UNTIL_THE_END_OF_THE_WORKS.matcher(text).find()) return openEndedFrom(startsAt);

        return new Occurrence(startsAt, Duration.between(start, Instant.ofEpochSecond(period.getEnd())));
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
