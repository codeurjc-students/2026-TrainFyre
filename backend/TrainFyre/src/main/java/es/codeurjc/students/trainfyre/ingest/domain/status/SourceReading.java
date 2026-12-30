package es.codeurjc.students.trainfyre.ingest.domain.status;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** How a reading of a source ended. */
@ValueObject
public sealed interface SourceReading {

    /**
     * @param validUntil the last day of the calendar that was read, or {@code null} if the source has none
     * @throws NullPointerException if {@code at} is {@code null}
     */
    record Good(Instant at, LocalDate validUntil) implements SourceReading {

        public Good {
            Objects.requireNonNull(at, "at should not be null");
        }
    }

    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    record Failed(Instant at, SourceError error) implements SourceReading {

        public Failed {
            Objects.requireNonNull(at, "at should not be null");
            Objects.requireNonNull(error, "error should not be null");
        }
    }
}
