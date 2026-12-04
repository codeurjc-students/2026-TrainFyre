package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsAlertMapping;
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
 * each nucleus it informs about. Renfe gives no severity, cause, title or end, so they are deduced from the text
 * and the clock:
 * <ul>
 *   <li>A route id is the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5). A
 *   lowercase letter after the line number is a variant of the same line ({@code C4a} is {@code C4}).</li>
 *   <li>An interruption is {@code HIGH}, a delay {@code MODERATE}, works {@code LOW}; a notice with no known
 *   cause is {@code INFORMATIONAL} and instantaneous.</li>
 *   <li>With no end, an incidence lasts until two hours after the current hour, so it stays active while
 *   the alert remains in the feed and does not change on every poll.</li>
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
    private static final Pattern HASHTAG = Pattern.compile("^#\\S+\\s*");
    private static final int NAME_MAX_LENGTH = 100;
    private static final int SUMMARY_MAX_LENGTH = 255;
    private static final Duration ACTIVE_UNTIL_AFTER_THE_HOUR = Duration.ofHours(2);

    private static final List<String> INTERRUPTION = List.of(
            "no prestarán servicio", "no prestan servicio", "suspendid", "interrump", "interrupción", "sin servicio");
    private static final List<String> DELAY = List.of("retraso", "demora");
    private static final Map<Cause, Pattern> CAUSE_WORDS = causeWords();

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
        String text = textOf(alert);
        Instant start = startOf(alert);
        if (alertId.isBlank() || text.isBlank() || start == null || linesByNucleus.isEmpty()) return List.of();

        String description = HASHTAG.matcher(text).replaceFirst("");
        Classification classification = classify(text.toLowerCase(Locale.ROOT));
        Occurrence occurrence = occurrenceOf(start, classification.severity());
        Description names = new Description(
                shorten(firstSentence(description), NAME_MAX_LENGTH), shorten(description, SUMMARY_MAX_LENGTH));
        boolean severalNuclei = linesByNucleus.size() > 1;

        return linesByNucleus.entrySet().stream()
                .map(nucleus -> new IncidenceReported(
                        PROVIDER,
                        severalNuclei ? alertId + "/" + nucleus.getKey() : alertId,
                        new AffectedNetwork(nucleus.getKey(), List.copyOf(nucleus.getValue())),
                        occurrence,
                        names,
                        classification))
                .toList();
    }

    /** The text Renfe puts in the description of the alert, or in its header if one day it has one. */
    private static String textOf(Alert alert) {
        TranslatedString text = alert.hasDescriptionText() ? alert.getDescriptionText() : alert.getHeaderText();

        return text.getTranslationCount() == 0 ? "" : text.getTranslation(0).getText().strip();
    }

    private static Instant startOf(Alert alert) {
        return alert.getActivePeriodCount() > 0 && alert.getActivePeriod(0).hasStart()
                ? Instant.ofEpochSecond(alert.getActivePeriod(0).getStart())
                : null;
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

    private static Classification classify(String lowerCaseText) {
        Cause cause = CAUSE_WORDS.entrySet().stream()
                .filter(words -> words.getValue().matcher(lowerCaseText).find())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(Cause.OTHER);

        return new Classification(severityOf(lowerCaseText, cause), cause);
    }

    private static Severity severityOf(String lowerCaseText, Cause cause) {
        if (containsAny(lowerCaseText, INTERRUPTION)) return Severity.HIGH;
        if (containsAny(lowerCaseText, DELAY)) return Severity.MODERATE;
        if (cause == Cause.MAINTENANCE) return Severity.LOW;
        return cause == Cause.OTHER ? Severity.INFORMATIONAL : Severity.MODERATE;
    }

    private Occurrence occurrenceOf(Instant start, Severity severity) {
        ZonedDateTime startedAt = start.atZone(ZONE);
        if (severity == Severity.INFORMATIONAL) return new Occurrence(startedAt, Duration.ZERO);

        Instant reference = clock.instant().isAfter(start) ? clock.instant() : start;
        Instant end = reference.truncatedTo(ChronoUnit.HOURS).plus(ACTIVE_UNTIL_AFTER_THE_HOUR);

        return new Occurrence(startedAt, Duration.between(start, end));
    }

    private static String firstSentence(String text) {
        int end = text.indexOf(". ");
        String sentence = end < 0 ? text : text.substring(0, end);

        return sentence.strip().replaceAll("\\.$", "");
    }

    private static String shorten(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1).stripTrailing() + "…";
    }

    private static boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(text::contains);
    }

    private static Map<Cause, Pattern> causeWords() {
        Map<Cause, Pattern> words = new LinkedHashMap<>();
        words.put(Cause.STRIKE, Pattern.compile("huelga"));
        words.put(Cause.WEATHER, Pattern.compile("\\b(temporal(es)?|nieve|nevada|lluvias?|vientos?|meteorol\\w*|inundaci\\w*)\\b"));
        words.put(Cause.TECHNICAL_PROBLEM, Pattern.compile("aver[ií]a|incidencia técnica|problema técnico|\\bfallo"));
        words.put(Cause.MEDICAL_EMERGENCY, Pattern.compile("asistencia sanitaria|enferm"));
        words.put(Cause.POLICE_ACTION, Pattern.compile("polic[ií]a"));
        words.put(Cause.MAINTENANCE, Pattern.compile("obras|mantenimiento"));

        return words;
    }
}
