package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import org.springframework.web.util.HtmlUtils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cleans the text of a Renfe alert and builds the title of the incidence from it. Renfe writes HTML entities and
 * hashtags, repeats the text in Basque and Spanish ({@code Basque // Spanish}) in some regions, and starts some
 * notices with a label ({@code ATENCIÓN}, {@code ACTUALIZACIÓN}).
 */
final class RenfeText {

    /** Everything before the Spanish half of a bilingual text: {@code Basque // Spanish} or {@code Basque. / Spanish}. */
    private static final Pattern OTHER_LANGUAGE = Pattern.compile("^.*(?: //|\\. /) ", Pattern.DOTALL);
    private static final Pattern PROVIDER_TEST = Pattern.compile("^pruebas?\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SYMBOLS = Pattern.compile("[\\p{So}\\p{Cn}\\uFE0E\\uFE0F\\u200D]");
    private static final Pattern HASHTAG = Pattern.compile("^(?:#(?:L[ií]nea\\s++)?\\S++\\s*+)++");
    private static final Pattern LABEL = Pattern.compile("^(?:(?:ATENCI[OÓ]N|ACTUALIZACI[OÓ]N|IMPORTANTE)\\b[:.\\s-]*)+");
    private static final Pattern LINE_LABEL = Pattern.compile("^L[ií]nea\\s+[A-Z]{0,2}-?\\d+[a-z]?\\.\\s+");
    /** Also the hard ones, which Renfe writes between some words. */
    private static final Pattern SPACES = Pattern.compile("[\\s\\u00A0]+");
    /** The same label without a full stop, before a sentence: {@code Línea C-1 Tren}, but not {@code Línea C-9 cortada}. */
    private static final Pattern TITLE_LINE_LABEL = Pattern.compile("^L[ií]nea [A-Z]{0,2}-?\\d{1,3}[a-z]?#? ?(?=\\p{Lu})");
    /** {@code tren con salida prevista a las 12:50h de la estación de A y con destino B}: the origin and the destination may be missing. */
    private static final Pattern TRAIN = Pattern.compile(
            "\\b([Tt]ren(?: circular)?) con salida(?: prevista)? a las (\\d{1,2}:\\d{2}) ?h?"
                    + "(?: de la estación (?:de )?([^,.]{2,50}?))?(?:(?: y)? con destino ([^,.]{2,50}?))?"
                    + "(?=[,.]| efect| circula| inici| hoy | no |$)");
    /** A full stop followed by a small letter is an abbreviation: {@code Barcelona-Est. de França}. */
    private static final Pattern SENTENCE_END = Pattern.compile("\\. (?!\\p{Ll})");
    private static final Pattern TRAILING_MARK = Pattern.compile("\\s*\\(-\\)$");
    private static final Pattern BETWEEN = Pattern.compile("\\bentre\\s++");
    private static final Pattern STATIONS_PREFIX = Pattern.compile("^(?:las\\s++estaciones\\s++(?:de\\s++)?|los\\s++apeaderos\\s++de\\s++)");
    private static final Pattern SECTION = Pattern.compile("^([^.,;]{2,40}?)\\s++y\\s++([^.,;]{2,40}?)(?=[.,;]|$)");

    private RenfeText() {
    }

    /** The Spanish text of an alert without entities, symbols, hashtags or labels; empty if nothing is left or it is a test. */
    static String clean(String raw) {
        String text = HtmlUtils.htmlUnescape(raw);
        text = OTHER_LANGUAGE.matcher(text).replaceFirst("");
        text = SYMBOLS.matcher(text).replaceAll(" ").replaceAll("\\s+", " ").strip();
        text = HASHTAG.matcher(text).replaceFirst("");
        text = LABEL.matcher(text).replaceFirst("");
        text = LINE_LABEL.matcher(text).replaceFirst("");

        text = TRAILING_MARK.matcher(text).replaceFirst("").strip();

        return PROVIDER_TEST.matcher(text).matches() ? "" : text;
    }

    /**
     * The name of the incidence: "Sin servicio entre A y B" for an interruption that names its section, and
     * otherwise the first sentence, without the line and with the departure of a train in few words, so what happens
     * to it fits.
     */
    static String title(String text, Severity severity, int maxLength) {
        if (severity.compareTo(Severity.HIGH) <= 0) {
            Matcher section = sectionIn(text);
            if (section != null) {
                return shorten("Sin servicio entre " + section.group(1) + " y " + section.group(2), maxLength);
            }
        }

        String plain = SPACES.matcher(Normalizer.normalize(text, Normalizer.Form.NFC)).replaceAll(" ");
        String sentence = firstSentence(TITLE_LINE_LABEL.matcher(plain).replaceFirst(""));

        return shorten(TRAIN.matcher(sentence).replaceAll(RenfeText::trainOf), maxLength);
    }

    /** {@code Tren de las 12:50 de A a B}. */
    private static String trainOf(MatchResult train) {
        String origin = train.group(3) == null ? "" : " de " + train.group(3);
        String destination = train.group(4) == null ? "" : " a " + train.group(4);

        return Matcher.quoteReplacement(train.group(1) + " de las " + train.group(2) + origin + destination);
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
        String[] sentences = SENTENCE_END.split(text, 2);
        String sentence = sentences[0];
        String rest = sentences.length < 2 ? "" : sentences[1];

        if (!rest.isBlank() && sentence.equals(sentence.toUpperCase(Locale.ROOT))) {
            return sentence.strip() + ". " + firstSentence(rest);
        }

        return sentence.strip().replaceAll("\\.$", "");
    }
}
