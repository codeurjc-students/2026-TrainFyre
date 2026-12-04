package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;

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
 * Turns an alert of the Renfe feed into the incidences it reports, one for each nucleus it informs about.
 * Renfe gives no severity, cause, title or end, so they are deduced from the text and the clock:
 * <ul>
 *   <li>A route id is the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5). A
 *   lowercase letter after the line number is a variant of the same line ({@code C4a} is {@code C4}).</li>
 *   <li>An interruption is {@code HIGH}, a delay {@code MODERATE}, works {@code LOW}; a notice with no known
 *   cause is {@code INFORMATIONAL} and instantaneous.</li>
 *   <li>With no end, an incidence lasts until two hours after the current hour, so it stays active while
 *   the alert remains in the feed and does not change on every poll.</li>
 * </ul>
 */
class RenfeAlertTranslator {

    static final String PROVIDER = "renfe";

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

    RenfeAlertTranslator(Clock clock) {
        this.clock = clock;
    }

    List<IncidenceReported> translate(GtfsAlert alert) {
        Map<String, Set<String>> linesByNucleus = linesByNucleus(alert.routeIds());
        if (alert.start() == null || linesByNucleus.isEmpty()) return List.of();

        String text = HASHTAG.matcher(alert.text()).replaceFirst("");
        Classification classification = classify(alert.text().toLowerCase(Locale.ROOT));
        Occurrence occurrence = occurrenceOf(alert.start(), classification.severity());
        Description description = new Description(
                shorten(firstSentence(text), NAME_MAX_LENGTH), shorten(text, SUMMARY_MAX_LENGTH));
        boolean severalNuclei = linesByNucleus.size() > 1;

        return linesByNucleus.entrySet().stream()
                .map(nucleus -> new IncidenceReported(
                        PROVIDER,
                        severalNuclei ? alert.id() + "/" + nucleus.getKey() : alert.id(),
                        new AffectedNetwork(nucleus.getKey(), List.copyOf(nucleus.getValue())),
                        occurrence,
                        description,
                        classification))
                .toList();
    }

    private static Map<String, Set<String>> linesByNucleus(List<String> routeIds) {
        Map<String, Set<String>> lines = new LinkedHashMap<>();

        for (String routeId : routeIds) {
            Matcher route = ROUTE.matcher(routeId);
            if (route.matches()) {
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
