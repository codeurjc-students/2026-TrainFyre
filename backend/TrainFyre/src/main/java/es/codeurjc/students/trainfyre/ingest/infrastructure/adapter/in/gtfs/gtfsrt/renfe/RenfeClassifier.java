package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Deduces the severity and the cause of a Renfe alert from the words of its text, because Renfe fills neither.
 * The severity is, in this order:
 * <ul>
 *   <li>{@code MODERATE} if it is a single train that does not run, because the line still does;</li>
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
            "no prestarán servicio", "no prestan servicio", "no presta servicio", "suspendid", "interrump", "interrupci", "sin servicio",
            "servicio por autobús", "plan alternativo", "servicio alternativo por carretera", "no circula");
    /** A train by its departure or its number: "tren con salida a las 14:10h", "tren 35520". */
    private static final Pattern SINGLE_TRAIN = Pattern.compile("\\btren (?:circular )?(?:con salida|\\d{3})");
    /** Trains by their departures, but not by the hours without service: "los trenes de las 06:07/08:52h", not "de las 8:00 a las 15:00". */
    private static final Pattern SOME_TRAINS = Pattern.compile(
            "\\btrenes\\b[^.]{0,120}?(?<!partir |antes |después )de las \\d{1,2}:\\d{2}(?:/\\d{1,2}:\\d{2})*+ ?+h?+(?! ?(?:a|hasta) las)", Pattern.CANON_EQ);
    /** What is already over: "ha sido solucionada", "circulación restablecida". */
    private static final Pattern SOLVED = Pattern.compile(
            "(?<!no )han? sido (?:solucionad|subsanad|reparad|restablecid|normalizad|resuelt)"
                    + "|(?:circulación|servicio)(?: ferroviari[ao])? (?:restablecid|normalizad)", Pattern.CANON_EQ);
    /** The same at the start of a sentence: "subsanada la avería", but not "una vez subsanada la avería". */
    private static final Pattern STARTS_SOLVED = Pattern.compile(
            "(?:^|\\. )(?:línea \\S{1,6} )?(?:solucionad|subsanad|reparad|restablecid|normalizad|resuelt)[ao]s? ", Pattern.CANON_EQ);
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
        if (containsAny(text, INTERRUPTION)) return isOnlyAboutSomeTrains(text) ? Severity.MODERATE : Severity.HIGH;
        if (containsAny(text, NOTICE)) return Severity.INFORMATIONAL;
        if (containsAny(text, ACCESSIBILITY)) return Severity.LOW;
        if (containsAny(text, DELAY)) return delaySeverity(text);
        if (SOLVED.matcher(text).find() || STARTS_SOLVED.matcher(text).find()) return Severity.INFORMATIONAL;
        if (containsAny(text, MODIFIED_SERVICE)) return Severity.MODERATE;
        if (cause == Cause.MAINTENANCE) return Severity.LOW;
        return cause == Cause.OTHER ? Severity.INFORMATIONAL : Severity.MODERATE;
    }

    /** An interruption is only of some trains if the text names them before anything that does not run. */
    private static boolean isOnlyAboutSomeTrains(String text) {
        return Stream.of(SINGLE_TRAIN, SOME_TRAINS)
                .map(trains -> trains.matcher(text))
                .anyMatch(trains -> trains.find() && !containsAny(text.substring(0, trains.end()), INTERRUPTION));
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
        words.put(Cause.WEATHER, Pattern.compile("\\b(temporal(es)?|nieve|nevada|lluvias?|(?<!cuatro )vientos?|meteorol\\w*|inundaci\\w*)\\b"));
        words.put(Cause.TECHNICAL_PROBLEM, Pattern.compile("aver[ií]a|incidencia técnica|problema técnico|motivos técnicos|\\bfallo", Pattern.CANON_EQ));
        words.put(Cause.MEDICAL_EMERGENCY, Pattern.compile("asistencia sanitaria|enferm"));
        words.put(Cause.POLICE_ACTION, Pattern.compile("polic[ií]a"));
        words.put(Cause.MAINTENANCE, Pattern.compile("obras|mantenimiento|reforma|mejora de"));

        return words;
    }
}
