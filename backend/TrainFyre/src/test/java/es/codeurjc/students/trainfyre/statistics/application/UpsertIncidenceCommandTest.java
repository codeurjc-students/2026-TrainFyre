package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultAffectedNetwork;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultClassification;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultDescription;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.generateDefaultOccurrence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpsertIncidenceCommandTest {

    private static final String EXTERNAL_ID = "ext-1";
    private static final AffectedNetwork NETWORK = generateDefaultAffectedNetwork();
    private static final Occurrence OCCURRENCE = generateDefaultOccurrence();
    private static final Description DESCRIPTION = generateDefaultDescription();
    private static final Classification CLASSIFICATION = generateDefaultClassification();

    @Test
    void shouldKeepTheExternalIdWhenEveryArgumentIsValid() {
        UpsertIncidenceCommand command = new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION);

        assertThat(command.externalId()).isEqualTo(EXTERNAL_ID);
        assertThat(command).isEqualTo(new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION));
    }

    static Stream<Executable> invalidNullArguments() {
        return Stream.of(
                () -> new UpsertIncidenceCommand(null, NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION),
                () -> new UpsertIncidenceCommand(EXTERNAL_ID, null, OCCURRENCE, DESCRIPTION, CLASSIFICATION),
                () -> new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, null, DESCRIPTION, CLASSIFICATION),
                () -> new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, null, CLASSIFICATION),
                () -> new UpsertIncidenceCommand(EXTERNAL_ID, NETWORK, OCCURRENCE, DESCRIPTION, null)
        );
    }

    @ParameterizedTest(name = "[{index}] an argument is null")
    @MethodSource("invalidNullArguments")
    void shouldRejectNullArguments(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] externalId=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankExternalId(String externalId) {
        assertThatThrownBy(() -> new UpsertIncidenceCommand(externalId, NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
