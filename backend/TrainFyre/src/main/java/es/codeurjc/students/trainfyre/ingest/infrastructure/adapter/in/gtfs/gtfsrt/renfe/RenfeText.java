package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import org.springframework.web.util.HtmlUtils;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cleans the text of a Renfe alert and builds the title of the incidence from it. Renfe writes HTML entities and
 * hashtags, repeats the text in Basque and Spanish ({@code Basque // Spanish}) in some regions, and starts some
 * notices with a label ({@code ATENCIÓN}, {@code ACTUALIZACIÓN}).
 */
final class RenfeText {

    private static final String BILINGUAL_SEPARATOR = " // ";
    private static final Pattern SYMBOLS = Pattern.compile("[\\p{So}\\p{Cn}\\uFE0E\\uFE0F\\u200D]");
    private static final Pattern HASHTAG = Pattern.compile("^(?:#(?:L[ií]nea\\s++)?\\S++\\s*+)++");
    private static final Pattern LABEL = Pattern.compile("^(?:(?:ATENCI[OÓ]N|ACTUALIZACI[OÓ]N|IMPORTANTE)\\b[:.\\s-]*)+");
    private static final Pattern LINE_LABEL = Pattern.compile("^L[ií]nea\\s+[A-Z]{0,2}-?\\d+[a-z]?\\.\\s+");
    private static final Pattern TRAILING_MARK = Pattern.compile("\\s*\\(-\\)$");
    private static final Pattern BETWEEN = Pattern.compile("\\bentre\\s++");
    private static final Pattern STATIONS_PREFIX = Pattern.compile("^(?:las\\s++estaciones\\s++(?:de\\s++)?|los\\s++apeaderos\\s++de\\s++)");
    private static final Pattern SECTION = Pattern.compile("^([^.,;]{2,40}?)\\s++y\\s++([^.,;]{2,40}?)(?=[.,;]|$)");

    private RenfeText() {
    }

    /** The Spanish text of an alert without entities, symbols, hashtags or labels; empty if nothing is left. */
    static String clean(String raw) {
        String text = HtmlUtils.htmlUnescape(raw);
        int separator = text.lastIndexOf(BILINGUAL_SEPARATOR);
        if (separator >= 0) text = text.substring(separator + BILINGUAL_SEPARATOR.length());

        text = SYMBOLS.matcher(text).replaceAll(" ").replaceAll("\\s+", " ").strip();
        text = HASHTAG.matcher(text).replaceFirst("");
        text = LABEL.matcher(text).replaceFirst("");
        text = LINE_LABEL.matcher(text).replaceFirst("");

        return TRAILING_MARK.matcher(text).replaceFirst("").strip();
    }

    /**
     * The name of the incidence: "Sin servicio entre A y B" for an interruption that names its section, and
     * otherwise the first sentence.
     */
    static String title(String text, Severity severity, int maxLength) {
        if (severity.compareTo(Severity.HIGH) <= 0) {
            Matcher section = sectionIn(text);
            if (section != null) {
                return shorten("Sin servicio entre " + section.group(1) + " y " + section.group(2), maxLength);
            }
        }

        return shorten(firstSentence(text), maxLength);
    }

    /** The first "entre A y B" of the text, after the words that introduce the stations, or null if it has none. */
    private static Matcher sectionIn(String text) {
        Matcher between = BETWEEN.matcher(text);
        while (between.find()) {
            String stations = STATIONS_PREFIX.matcher(text.substring(between.end())).replaceFirst("");
            Matcher section = SECTION.matcher(stations);
            if (section.find()) return section;
        }

        return null;
    }

    /** At most {@code maxLength} characters, cut at a word and ending in an ellipsis when it was longer. */
    static String shorten(String text, int maxLength) {
        if (text.length() <= maxLength) return text;

        String cut = text.substring(0, maxLength - 1);
        int lastSpace = cut.lastIndexOf(' ');

        return (lastSpace > maxLength / 2 ? cut.substring(0, lastSpace) : cut).stripTrailing() + "…";
    }

    /** The first sentence; if it is only a name in capitals ({@code ABAROA-SAN MIGUEL}), followed by the second. */
    private static String firstSentence(String text) {
        int end = text.indexOf(". ");
        String sentence = end < 0 ? text : text.substring(0, end);
        String rest = end < 0 ? "" : text.substring(end + 2);

        if (!rest.isBlank() && sentence.equals(sentence.toUpperCase(Locale.ROOT))) {
            return sentence.strip() + ". " + firstSentence(rest);
        }

        return sentence.strip().replaceAll("\\.$", "");
    }
}
