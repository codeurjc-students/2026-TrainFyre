package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deduces the severity and the cause of a Renfe alert from the words of its text, because Renfe fills neither.
 * The severity is, in this order:
 * <ul>
 *   <li>{@code HIGH} if the trains do not run or a bus replaces them;</li>
 *   <li>{@code INFORMATIONAL} for a notice of new timetables;</li>
 *   <li>{@code LOW} for a lift, an escalator or an accessibility problem, and for a delay of less than fifteen
 *   minutes or with no minutes given;</li>
 *   <li>{@code MODERATE} for a longer delay, a modified service or a cause that disrupts it;</li>
 *   <li>otherwise works are {@code LOW} and anything with no known cause is {@code INFORMATIONAL}.</li>
 * </ul>
 */
final class RenfeClassifier {

    private static final int SIGNIFICANT_DELAY_MINUTES = 15;
    private static final Pattern DELAY_MINUTES = Pattern.compile("(?<!\\d)(\\d{1,6})\\s{0,3}min");

    private static final List<String> INTERRUPTION = List.of(
            "no prestarán servicio", "no prestan servicio", "suspendid", "interrump", "interrupci", "sin servicio",
            "servicio por autobús", "plan alternativo", "servicio alternativo por carretera", "no circula");
    private static final List<String> NOTICE = List.of("nuevos horarios", "entran en vigor");
    private static final List<String> ACCESSIBILITY = List.of(
            "ascensor", "escalera mecánica", "escaleras mecánicas", "accesib", "movilidad reducida", "pmr");
    private static final List<String> DELAY = List.of("retraso", "demora");
    private static final List<String> MODIFIED_SERVICE = List.of(
            "se modifica", "modifican su", "iniciarán y finalizarán", "se realiza mediante", "circulación ferroviaria entre");
    private static final Map<Cause, Pattern> CAUSE_WORDS = causeWords();

    private RenfeClassifier() {
    }

    /** The classification of a text, which must be in lower case. */
    static Classification classify(String lowerCaseText) {
        Cause cause = CAUSE_WORDS.entrySet().stream()
                .filter(words -> words.getValue().matcher(lowerCaseText).find())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(Cause.OTHER);

        return new Classification(severityOf(lowerCaseText, cause), cause);
    }

    private static Severity severityOf(String text, Cause cause) {
        if (containsAny(text, INTERRUPTION)) return Severity.HIGH;
        if (containsAny(text, NOTICE)) return Severity.INFORMATIONAL;
        if (containsAny(text, ACCESSIBILITY)) return Severity.LOW;
        if (containsAny(text, DELAY)) return delaySeverity(text);
        if (containsAny(text, MODIFIED_SERVICE)) return Severity.MODERATE;
        if (cause == Cause.MAINTENANCE) return Severity.LOW;
        return cause == Cause.OTHER ? Severity.INFORMATIONAL : Severity.MODERATE;
    }

    private static Severity delaySeverity(String text) {
        Matcher minutes = DELAY_MINUTES.matcher(text);

        return minutes.find() && Integer.parseInt(minutes.group(1)) >= SIGNIFICANT_DELAY_MINUTES
                ? Severity.MODERATE
                : Severity.LOW;
    }

    private static boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(text::contains);
    }

    private static Map<Cause, Pattern> causeWords() {
        Map<Cause, Pattern> words = new LinkedHashMap<>();
        words.put(Cause.STRIKE, Pattern.compile("huelga"));
        words.put(Cause.WEATHER, Pattern.compile("\\b(temporal(es)?|nieve|nevada|lluvias?|vientos?|meteorol\\w*|inundaci\\w*)\\b"));
        words.put(Cause.TECHNICAL_PROBLEM, Pattern.compile("aver[ií]a|incidencia técnica|problema técnico|motivos técnicos|\\bfallo", Pattern.CANON_EQ));
        words.put(Cause.MEDICAL_EMERGENCY, Pattern.compile("asistencia sanitaria|enferm"));
        words.put(Cause.POLICE_ACTION, Pattern.compile("polic[ií]a"));
        words.put(Cause.MAINTENANCE, Pattern.compile("obras|mantenimiento|reforma|mejora de"));

        return words;
    }
}
