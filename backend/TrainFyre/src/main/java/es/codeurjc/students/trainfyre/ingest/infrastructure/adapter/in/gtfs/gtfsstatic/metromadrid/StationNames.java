package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * How the names of Metro de Madrid are written: its file gives the ones of the stations in capitals and without accents.
 */
final class StationNames {

    private static final Locale SPANISH = Locale.of("es");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> ARTICLES_AND_PREPOSITIONS = Set.of("de", "del", "el", "la", "las", "los");

    /** The words that the file does not write well even in capitals, by what it writes. Its feed is fixed, so they are all. */
    private static final Map<String, String> SPELLINGS = Stream.of(
            "Alcorcón", "Álvaro", "América", "Ángel", "Ángeles", "Antón", "Aviación", "Bambú", "Batán", "Bernabéu",
            "Católicos", "Chamartín", "Colón", "Comunicación", "Concepción", "Cristóbal", "Darío", "Elíptica", "Estación",
            "Fermín", "García", "Guzmán", "Hernández", "Ilustración", "Jardín", "Joaquín", "Julián", "Lavapiés", "Leganés",
            "León", "Lucía", "Marañón", "María", "Marqués", "Martín", "Martínez", "Méndez", "Menéndez", "Móstoles", "Núñez",
            "O'Donnell", "Ópera", "Pacífico", "Pío", "Pirámides", "Príncipe", "República", "Ríos", "Rodríguez", "Rubén",
            "Sofía", "Tetuán", "Velázquez", "Vía", "Vicálvaro", "XII", "XIII"
    ).collect(Collectors.toUnmodifiableMap(StationNames::asInTheFile, Function.identity()));

    private StationNames() {
    }

    /**
     * {@code Gran Vía} for {@code GRAN VIA}. A name that is not all in capitals is already well written, so it stays as it is.
     */
    static String written(String name) {
        if (!name.equals(name.toUpperCase(SPANISH))) return name;

        return WORD.matcher(name).replaceAll(word -> writtenWord(word.group(), word.start() == 0));
    }

    private static String writtenWord(String word, boolean first) {
        String lowerCase = word.toLowerCase(SPANISH);
        if (!first && ARTICLES_AND_PREPOSITIONS.contains(lowerCase)) return lowerCase;

        return SPELLINGS.getOrDefault(word, word.charAt(0) + lowerCase.substring(1));
    }

    /** In capitals, without acute accents or apostrophes; the {@code Ñ} stays. */
    private static String asInTheFile(String word) {
        String withoutAccents = Normalizer.normalize(word, Normalizer.Form.NFD).replaceAll("[\u0301']", "");

        return Normalizer.normalize(withoutAccents, Normalizer.Form.NFC).toUpperCase(SPANISH);
    }
}
