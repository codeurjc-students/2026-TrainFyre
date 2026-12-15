package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * The name of a reported line, with a short form (e.g. {@code "27"}) and a long one (e.g. {@code "Glorieta de
 * Embajadores - Plaza de Castilla"}). Both are stripped and a {@code null} or blank one counts as missing. At
 * least one is required, and when only one is given the other takes its value, so both are always present.
 *
 * @throws IllegalArgumentException if both names are missing
 */
@ValueObject
public record LineName(String shortName, String longName) {

    public LineName {
        String cleanShortName = stripOrNull(shortName);
        String cleanLongName = stripOrNull(longName);
        if (cleanShortName == null && cleanLongName == null) {
            throw new IllegalArgumentException("at least one of short name and long name is required");
        }

        shortName = cleanShortName != null ? cleanShortName : cleanLongName;
        longName = cleanLongName != null ? cleanLongName : cleanShortName;
    }

    private static String stripOrNull(String raw) {
        return raw == null || raw.isBlank() ? null : raw.strip();
    }
}
