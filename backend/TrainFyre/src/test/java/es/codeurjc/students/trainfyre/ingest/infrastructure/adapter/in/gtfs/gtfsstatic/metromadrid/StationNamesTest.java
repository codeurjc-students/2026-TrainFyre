package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StationNamesTest {

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "SOL, Sol",
            "BEGOÑA, Begoña",
            "ARGÜELLES, Argüelles",
            "SAN FERMIN-ORCASUR, San Fermín-Orcasur",
            "AEROPUERTO T1-T2-T3, Aeropuerto T1-T2-T3",
            "HOSPITAL 12 DE OCTUBRE, Hospital 12 de Octubre"
    })
    void shouldStartEachWordWithACapitalLetter(String name, String written) {
        assertThat(StationNames.written(name)).isEqualTo(written);
    }

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "CASA DE CAMPO, Casa de Campo",
            "AVENIDA DE LA PAZ, Avenida de la Paz",
            "GUZMAN EL BUENO, Guzmán el Bueno",
            "LAS ROSAS, Las Rosas",
            "EL CASAR, El Casar"
    })
    void shouldWriteTheArticlesAndPrepositionsInLowerCaseUnlessTheyAreTheFirstWord(String name, String written) {
        assertThat(StationNames.written(name)).isEqualTo(written);
    }

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "GRAN VIA, Gran Vía",
            "NUÑEZ DE BALBOA, Núñez de Balboa",
            "OPERA, Ópera",
            "MENDEZ ALVARO, Méndez Álvaro",
            "PIO XII, Pío XII",
            "ALFONSO XIII, Alfonso XIII",
            "ODONNELL, O'Donnell"
    })
    void shouldWriteTheWordsThatTheRuleCannotKnowAsInTheList(String name, String written) {
        assertThat(StationNames.written(name)).isEqualTo(written);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Plaza de Castilla", "Opera", "Avda. de Pío XII"})
    void shouldLeaveANameThatIsNotAllInCapitalsAsItIs(String name) {
        assertThat(StationNames.written(name)).isEqualTo(name);
    }

}
