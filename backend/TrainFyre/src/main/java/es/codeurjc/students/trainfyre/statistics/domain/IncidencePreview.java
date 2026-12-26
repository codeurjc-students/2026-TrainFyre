package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The little that is told of an incidence to whoever has not opened it yet: the lines, by the code riders know them by,
 * what happens and how serious it is.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record IncidencePreview(List<String> lineCodes, Description description, Severity severity) {

    /** What a provider adds to the name: «Afectadas 3 líneas de EMT.», «Afectada línea 105 de EMT.». */
    private static final Pattern LINE_COUNT = Pattern.compile(
            "afectad[ao]s? (?:todas las líneas|\\d+ líneas?|líneas? \\S+) de [^.]+\\.?",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.CANON_EQ);

    public IncidencePreview {
        lineCodes = List.copyOf(lineCodes);
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(severity, "severity should not be null");
    }

    /** The name of the incidence without the lines that a provider counts at the end, which {@code lineCodes} already tells. */
    public String title() {
        String name = description.name();
        int end = name.toLowerCase(Locale.ROOT).lastIndexOf("afectad");
        if (end < 0 || !LINE_COUNT.matcher(name.substring(end).strip()).matches()) return name;

        while (end > 0 && ". ".indexOf(name.charAt(end - 1)) >= 0) end--;

        return end == 0 ? name : name.substring(0, end);
    }
}
